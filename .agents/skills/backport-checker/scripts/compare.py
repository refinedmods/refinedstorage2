#!/usr/bin/env python3
"""Compare two branches that are kept in sync by cherry-picking, and report what is missing on each side.

Commits are matched by message, not by contents, because a cherry-pick across Minecraft versions rarely keeps the
same patch. In order: same patch id, same subject, a shared issue number (GH-123 or #123 in the message), then a
similar subject. Only the first two count as matched without review.
"""
import argparse
import json
import re
import subprocess
import sys

REPO = "refinedmods/refinedstorage2"
REPORTED_TYPES = {"fix", "feat", "perf", "refactor", "revert"}
ISSUE_PATTERN = re.compile(r"(?:GH-|#)(\d+)")
TYPE_PATTERN = re.compile(r"^(\w+)(?:\([^)]*\))?!?:\s*")
GAMETEST_PATH = "refinedstorage-neoforge/src/test/"
CLEANUP_PATTERN = re.compile(r"\b(sonar\w*|inspections?|checkstyle|unused|clean ?up|typo|todo)\b", re.IGNORECASE)
SIMILARITY_THRESHOLD = 0.5
STOPWORDS = {"a", "an", "the", "to", "of", "in", "on", "for", "and", "or", "is", "be", "it", "its", "with", "when"}


def git(*args):
    return subprocess.run(["git", *args], capture_output=True, text=True, check=True).stdout


def read_commits(base, tip):
    raw = git("log", "--no-merges", "--format=%H%x1f%ad%x1f%s%x1f%b%x1e", "--date=short", f"{base}..{tip}")
    commits = []
    for record in raw.split("\x1e"):
        record = record.strip("\n")
        if not record:
            continue
        sha, date, subject, body = (record.split("\x1f") + ["", "", ""])[:4]
        commits.append({
            "sha": sha,
            "date": date,
            "short": sha[:9],
            "subject": subject.strip(),
            "body": body.strip(),
            "type": commit_type(subject),
            "issues": sorted(set(ISSUE_PATTERN.findall(subject + "\n" + body)), key=int),
            "key": normalize(subject),
            "tokens": tokens(subject),
        })
    return commits


def commit_type(subject):
    match = TYPE_PATTERN.match(subject.strip())
    return match.group(1).lower() if match else ""


def normalize(subject):
    text = subject.strip().lower()
    text = re.sub(r"\s*\(#\d+\)\s*$", "", text)
    text = re.sub(r"\s+", " ", text)
    return text.rstrip(".")


def tokens(subject):
    text = TYPE_PATTERN.sub("", normalize(subject))
    return {word for word in re.findall(r"[a-z0-9]+", text) if word not in STOPWORDS}


def patch_equivalent(upstream, head):
    equivalent = set()
    for line in git("cherry", upstream, head).splitlines():
        if line.startswith("- "):
            equivalent.add(line[2:].strip())
    return equivalent


def read_ignored(path):
    ignored = {}
    if not path:
        return ignored
    try:
        with open(path, encoding="utf-8") as file:
            for line in file:
                match = re.match(r"^\|\s*`([0-9a-f]{7,40})`\s*\|(.*)$", line.strip())
                if match:
                    cells = [cell.strip() for cell in match.group(2).split("|")]
                    reason = cells[-2] if len(cells) >= 2 else ""
                    ignored[match.group(1)] = reason
    except FileNotFoundError:
        pass
    return ignored


def read_topics(path):
    topics = []
    if not path:
        return topics
    try:
        lines = open(path, encoding="utf-8").read().split("\n## Ignored topics", 1)[1].split("\n## ", 1)[0].splitlines()
    except (FileNotFoundError, IndexError):
        return topics
    for line in lines:
        cells = [cell.strip().replace("\\|", "|") for cell in re.split(r"(?<!\\)\|", line.strip().strip("|"))]
        if len(cells) < 4 or cells[0] in ("Topic", "") or set(cells[0]) <= {"-"}:
            continue
        issues = set(re.findall(r"\d+", cells[1]))
        keywords = [re.compile(k, re.IGNORECASE) for k in re.findall(r"`([^`]+)`", cells[-2])]
        topics.append({"name": cells[0], "issues": issues, "keywords": keywords})
    return topics


def topic_of(commit, topics):
    for topic in topics:
        if topic["issues"] & set(commit["issues"]) or any(k.search(commit["subject"]) for k in topic["keywords"]):
            return topic["name"]
    return None


def ignore_reason(commit, ignored):
    for prefix, reason in ignored.items():
        if commit["sha"].startswith(prefix):
            return reason
    return None


def is_gametest(commit):
    files = git("show", "--name-only", "--format=", commit["sha"]).splitlines()
    return any(file.startswith(GAMETEST_PATH) for file in files)


def is_cleanup(commit):
    return commit["type"] == "refactor" or bool(CLEANUP_PATTERN.search(commit["subject"]))


def similarity(a, b):
    if not a or not b:
        return 0.0
    return len(a & b) / len(a | b)


def lookup_issue(number, cache):
    if number in cache:
        return cache[number]
    try:
        out = subprocess.run(
            ["gh", "api", f"repos/{REPO}/issues/{number}",
             "--jq", "{title: .title, state: .state, milestone: .milestone.title, pr: (.pull_request != null)}"],
            capture_output=True, text=True, check=True).stdout
        cache[number] = json.loads(out)
    except (subprocess.CalledProcessError, FileNotFoundError, json.JSONDecodeError):
        cache[number] = None
    return cache[number]


def classify(side, other, equivalent, ignored, topics):
    other_by_key = {}
    other_by_issue = {}
    for commit in other:
        other_by_key.setdefault(commit["key"], []).append(commit)
        for issue in commit["issues"]:
            other_by_issue.setdefault(issue, []).append(commit)

    result = {"patch": [], "subject": [], "issue": [], "similar": [], "missing": [], "ignored": [], "other_types": [],
              "gametests": [], "cleanup": [], "topics": {}}
    for commit in side:
        if commit["sha"] in equivalent:
            result["patch"].append((commit, None))
        elif commit["key"] in other_by_key:
            result["subject"].append((commit, other_by_key[commit["key"]][0]))
        elif (reason := ignore_reason(commit, ignored)) is not None:
            result["ignored"].append((commit, reason))
        elif commit["type"] not in REPORTED_TYPES:
            result["other_types"].append((commit, None))
        elif is_gametest(commit):
            result["gametests"].append((commit, None))
        elif linked := [c for issue in commit["issues"] for c in other_by_issue.get(issue, [])]:
            result["issue"].append((commit, linked[0]))
        else:
            best = max(other, key=lambda c: similarity(commit["tokens"], c["tokens"]), default=None)
            if best and similarity(commit["tokens"], best["tokens"]) >= SIMILARITY_THRESHOLD:
                result["similar"].append((commit, best))
            elif topic := topic_of(commit, topics):
                result["topics"].setdefault(topic, []).append((commit, None))
            elif is_cleanup(commit):
                result["cleanup"].append((commit, None))
            else:
                result["missing"].append((commit, None))
    result["missing"].sort(key=lambda entry: entry[0]["date"], reverse=True)
    return result


def issue_cell(commit, cache, with_milestone):
    if not commit["issues"]:
        return "–", "–"
    refs, milestones = [], []
    for number in commit["issues"]:
        info = lookup_issue(number, cache) if with_milestone else None
        if info and info.get("pr"):
            refs.append(f"PR #{number}")
        else:
            refs.append(f"#{number}")
        if info:
            milestones.append(info.get("milestone") or "none")
        elif with_milestone:
            milestones.append("?")
    return ", ".join(refs), (", ".join(milestones) if milestones else "–")


def report(title, source, target, result, cache, lookup):
    print(f"## {title}: on `{source}`, checked against `{target}`\n")
    print(f"Matched: {len(result['patch'])} by patch, {len(result['subject'])} by subject. "
          f"Ignored by list: {len(result['ignored'])}. "
          f"Not reported: {len(result['other_types'])} chore, docs, build, style, ci or test; "
          f"{len(result['gametests'])} gametests.\n")
    print("Issue `–`: the message names no issue. Milestone `none`: the issue has no milestone.\n")

    if result["missing"]:
        print("### Missing\n")
        print("| Commit | Date | Message | Issue | Milestone |")
        print("|---|---|---|---|---|")
        for commit, _ in result["missing"]:
            issue, milestone = issue_cell(commit, cache, lookup)
            print(f"| `{commit['short']}` | {commit['date']} | {commit['subject']} | {issue} | {milestone} |")
        print()

    if result["issue"]:
        print("### Matched by issue number only (review: same issue does not always mean same fix)\n")
        print("| Commit | Message | Issue | Linked commit on the other side |")
        print("|---|---|---|---|")
        for commit, linked in result["issue"]:
            issue, _ = issue_cell(commit, cache, False)
            print(f"| `{commit['short']}` | {commit['subject']} | {issue} | `{linked['short']}` {linked['subject']} |")
        print()

    if result["similar"]:
        print("### Similar subject only (review)\n")
        print("| Commit | Message | Closest on the other side |")
        print("|---|---|---|")
        for commit, linked in result["similar"]:
            print(f"| `{commit['short']}` | {commit['subject']} | `{linked['short']}` {linked['subject']} |")
        print()

    for topic, entries in result["topics"].items():
        print(f"### Ignored topic: {topic} ({len(entries)}, check that each belongs to it)\n")
        for commit, _ in entries:
            print(f"- `{commit['short']}` {commit['subject']}")
        print()

    if result["cleanup"]:
        print("### Probably code cleanup (ignored, unless it is part of a fix)\n")
        for commit, _ in result["cleanup"]:
            print(f"- `{commit['short']}` {commit['subject']}")
        print()

    if result["ignored"]:
        print("### Ignored by list\n")
        print(", ".join(f"`{commit['short']}`" for commit, _ in result["ignored"]))
        print()

    if result["other_types"]:
        print("<details><summary>Not reported (other commit types and gametests)</summary>\n")
        for commit, _ in result["other_types"]:
            print(f"- `{commit['short']}` {commit['subject']}")
        for commit, _ in result["gametests"]:
            print(f"- `{commit['short']}` {commit['subject']} (gametest)")
        print("\n</details>\n")


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("source", help="the branch fixes are backported from, e.g. origin/develop")
    parser.add_argument("target", help="the branch fixes are backported to, e.g. origin/release/2.0.10")
    parser.add_argument("--ignored", help="the ignore list for this pair (markdown)")
    parser.add_argument("--no-lookup", action="store_true", help="skip the GitHub issue and milestone lookup")
    args = parser.parse_args()

    try:
        base = git("merge-base", args.source, args.target).strip()
    except subprocess.CalledProcessError as error:
        sys.exit(error.stderr.strip())

    source_commits = read_commits(args.target, args.source)
    target_commits = read_commits(args.source, args.target)
    ignored = read_ignored(args.ignored)
    topics = read_topics(args.ignored)
    cache = {}

    print(f"# Backport check: `{args.source}` → `{args.target}`\n")
    print(f"Merge base `{base[:9]}`. Only on `{args.source}`: {len(source_commits)} commits. "
          f"Only on `{args.target}`: {len(target_commits)} commits.\n")

    backports = classify(source_commits, target_commits, patch_equivalent(args.target, args.source), ignored, topics)
    report("Not backported", args.source, args.target, backports, cache, not args.no_lookup)

    forward = classify(target_commits, source_commits, patch_equivalent(args.source, args.target), ignored, topics)
    report("Not forward-ported", args.target, args.source, forward, cache, not args.no_lookup)


if __name__ == "__main__":
    main()
