---
name: backport-checker
description: Check whether two branches kept in sync by cherry-picking (e.g. develop and release/2.0.10) are complete, by matching commits on message and issue number rather than contents. Reports what is not backported or forward-ported, with the issue and its milestone, and keeps a per-branch-pair ignore list. Use when the user asks to check backports, compare a release branch with develop, or find fixes missing on a branch.
---

# Backport checker

The user gives two branches: the **source** the fixes come from (usually `develop`) and the **target** they are
backported to (e.g. `release/2.0.10`). If only one is given, the other is `develop`; if neither, ask.

Fixes are cherry-picked between major versions, and the contents often differ because the Minecraft versions differ.
So commits are matched by **message**, never by contents: don't diff two commits to decide whether they match.

## 1. Fetch, without checking out

```shell
git fetch origin <source> <target>
```

Compare `origin/<source>` and `origin/<target>`. Never check out either branch. If the user's local `<source>` is
ahead of `origin/<source>`, say so in one line.

## 2. Pick the ignore list

Each branch pair has its own list in [ignored/](ignored/), named `<source>__<target>.md` with `/` replaced by `-`, e.g.
`ignored/develop__release-2.0.10.md`. The script reads it; read it yourself for the reasons behind the topics and
commits, which help you triage.

If the pair has no list yet, but another list for the same source exists (e.g. an older release branch), ask whether
to start from the most recent one. The ignored commits on the source side keep their hashes, so most entries carry
over. Copy it under the new name when the user agrees.

## 3. Run the comparison

```shell
SKILL="$(git rev-parse --show-toplevel)/.agents/skills/backport-checker"
python3 -I "$SKILL/scripts/compare.py" origin/<source> origin/<target> \
  --ignored "$SKILL/ignored/<source>__<target>.md"
```

It reports both directions: commits not backported to the target, and commits on the target not forward-ported to the
source. For each commit only on one side it tries, in order:

1. **Same patch** (`git cherry`): matched.
2. **Same subject**: matched.
3. **Ignore list**: skipped.
4. **Other commit types** (chore, docs, build, style, ci, test): not reported, only counted. Release prep,
   translations and changelog updates live here.
5. **Gametests** (the commit touches `refinedstorage-neoforge/src/test/`): never backported, only counted.
6. **Shared issue number** (`GH-123` or `#123` in the message): listed for review. The same issue does not always mean
   the same fix: one commit can fix the issue and another fix a different bug found while working on it.
7. **Similar subject** (word overlap): listed for review, e.g. a subject reworded on one side.
8. **Ignored topic**: a commit with one of the topic's issues, or a subject matching one of its keywords, is listed
   under that topic, one line each.
9. **Probably code cleanup** (a `refactor`, or a subject mentioning sonar, inspections, checkstyle, unused code and the
   like): listed apart. Code cleanup is never backported.
10. Otherwise **missing**, newest first, with the issue numbers from the message and the milestone of each issue
    (looked up with `gh`; `PR #` marks a number that is a pull request, not an issue).

A pair matched by issue number or similar subject shows up in both directions; resolve it once.

## Always ignored

These never need a backport, so don't report them. When the user confirms one, add it to the ignore list anyway, so the next run is shorter:

- **Gametests.** The script filters them. Other test-only fixes (e.g. a flaky unit test) are not always ignored: they
  go in the report's table, and the user decides.
- **Code cleanup**: refactors, sonar and inspection fixes, style. Confirm each "probably code cleanup" commit from its
  diff: a refactor that is part of a fix (it says so in its body, or a fix depends on it) is not cleanup and goes with
  that fix. Code cleanup the script missed is ignored too.
- **Porting work**: the port itself and its fallout, such as missing translation keys, sprites, textures and
  dependencies after the port.

## 4. Triage what is left

Glance over each ignored topic's list: a commit the keywords caught by accident (it mentions a keyword, but is not part
of the feature) goes back to missing. A missing commit that does belong to a topic but slipped past the keywords is
skipped too, judged from the subject, the body and the changed files (`git show --stat <commit>`). Don't list topic
commits in the report; say how many you skipped per topic in one line. When the keywords missed some, propose a keyword
to add to the topic.

For each remaining commit, read its body (`git log -1 --format=%B <commit>`): it often says the bug is specific to one
Minecraft version, or that it follows up on another commit. Resolve the review sections: say for each whether it is a
real match.

Where it is cheap, check whether the code a fix touches exists on the target at all (`git grep <pattern>
origin/<target>`). A fix for code that only exists on the source does not need a backport. Say what you checked; don't
present a guess as certain.

## 5. Report

Lead with the answer: is everything backported, and how many commits are left to decide on. "Left to decide on" is
every commit that is neither matched nor ignored. A review pair you resolved as a real match is not left, and neither
is code cleanup you confirmed: code cleanup is always ignored.

Then one table for each direction, holding the commits you think need a backport (or forward-port), or where you
can't tell:

| Commit | Message | Issue | Milestone | Finding |
|---|---|---|---|---|

The commits you think need nothing (specific to one version, already covered another way, cleanup) go in a separate
short list instead, with the reason, so the user can confirm them in one go. Each commit appears in one place only.

A feature (`feat:`) outside the ignored topics is reported like a fix. Mention its milestone as a hint (a milestone for
the source version only suggests it was not meant for the target), but let the user decide.

## 6. Record what the user ignores

When the user says a commit can be ignored (during the check or after it), add it to the pair's ignore list, in the
**Ignored commits** table, with the short hash, the subject, the issue, the issue's milestone and the user's reason, in
the user's words but complete sentences. No reason given: write "Not needed on <target major version>."

Take the milestone from the report's Missing table. When the commit was not in it (e.g. it came from a review section),
look it up:

```shell
gh api repos/refinedmods/refinedstorage2/issues/<number> --jq '.milestone.title // "none"'
```

Write `none` when the issue has no milestone, and `–` when the commit names no issue.

If the milestone includes the target's major version (e.g. "v2.0.x and v3.0.x" for `release/2.0.10`) while the commit
is not backported, point it out: the milestone promises a fix on the target that will not come, so the user may want
to change it. After the user changes a milestone on GitHub, update it in the list too.

A whole feature or area goes in **Ignored topics** instead, with its issues and their milestones, subject keywords that
catch its commits (escape `|` in a regex as `\|`), and the reason. Run the script again afterwards to check the
keywords catch the topic and nothing else.

Create the file from an existing list's shape when the pair has none. Don't commit the change unless the user asks.
