---
name: pr
description: Open a pull request for the current work. Creates a correctly named branch off develop if needed, asks for the GitHub issue number when the branch has none, adds the skip-changelog label when players won't notice the change, and writes a brief, precise PR description. Use when the user asks to open, create or make a PR / pull request, or to "ship" or "push this up for review".
---

# Open a pull request

Follow these steps in order. Stop and ask the user when a step says so; don't guess.

## 1. Check who is opening it

Only collaborators open pull requests here (see `AGENTS.md`). Check it:

```shell
gh api "repos/refinedmods/refinedstorage2/collaborators/$(gh api user -q .login)" --silent
```

If this fails, stop. Tell the user to talk to the maintainers first in `#refinedstorage-dev` on Discord, and don't
prepare a pull request.

## 2. Look at the current state

```shell
git fetch -q origin
git status --short
git branch --show-current
git log --oneline origin/develop..HEAD
```

- **Uncommitted changes**: ask the user whether to commit them as part of this PR. Commit messages follow Conventional
  Commits (see `.github/CONTRIBUTING.md#commit-messages`).
- **No commits ahead of `origin/develop`** and nothing to commit: stop, there's nothing to open a PR for.

## 3. Get the issue number

Branch names are `{type}/GH-{issue number}/{lowercase-description}` or `{type}/NO-ISSUE/{lowercase-description}`.

- If the current branch already has `GH-{n}` or `NO-ISSUE`, use that.
- Otherwise (on `develop`, or a branch without either), **always ask the user** for the issue number, and offer
  `NO-ISSUE` as an option. Don't infer it from commit messages or earlier conversation; you may mention a number you
  saw there as a suggestion.

For a number, check the issue with `gh issue view {n} --json title,state` and show the user its title, so a wrong
number is caught early.

## 4. Create the branch if needed

Skip this if the current branch is already correctly named.

- **type**: the Conventional Commit type of the work (`feat`, `fix`, `refactor`, `docs`, `chore`, …). With mixed
  commits, use the type of the main change.
- **description**: lowercase, hyphenated, a few words.
- The whole name is at most 50 characters.

Create it from the current `HEAD`, so it keeps the commits:

```shell
git switch -c {type}/GH-{n}/{description}
```

If the commits were made on a local `develop`, move `develop` back to `origin/develop` afterwards, now that the new
branch holds them: `git branch -f develop origin/develop`.

If the branch is behind `origin/develop`, rebase it (never merge): `git rebase origin/develop`. On conflicts, stop and
ask the user.

## 5. Decide on the changelog

Read the full diff (`git diff origin/develop...HEAD`) and decide: **would a player notice this change?** New blocks,
items, options, recipes, textures, translations, changed behavior and bug fixes count. Refactorings, tests, build
and CI changes, internal API changes and developer docs don't.

- **Players won't notice it**: put the `skip-changelog` label on the PR. It's a GitHub label, not a git tag: it makes
  the changelog check pass without a `CHANGELOG.md` entry.
- **Players will notice it**: check that `CHANGELOG.md` has an entry under `## [Unreleased]` and that the player docs
  in `docs/` are updated (see `AGENTS.md`). If either is missing, tell the user and offer to add it before opening
  the PR. Don't add the label.
- **Not sure** (for example a fix to something players rarely see): ask the user.

## 6. Write the title and description

**Title**: a Conventional Commit header, at most 100 characters. With one commit, use its subject.

**Description**: brief and precise. Write it for a maintainer who knows the codebase.

- Start with what changes and why, in one or two sentences. No heading, and no "This PR…".
- With several distinct changes, list them as short bullets. Name classes and methods in backticks where it helps.
- Mention testing only when it adds information, such as a manual test in game, or a test that wasn't run.
  Only state what you know: you don't know whether the user tested in game unless they said so. Don't write "Not
  tested in game" or similar because *you* didn't; leave it out, or ask the user.
- End with the issue reference: `Fixes GH-{n}` when the PR resolves an open issue, otherwise `Refs GH-{n}`. Leave
  it out for `NO-ISSUE`.

Leave out: file lists, empty template sections, summaries that repeat the bullets, marketing language, emojis and
claims you haven't checked.

Example:

```markdown
Follow-up to GH-1449.

- Remove `AbstractNetworkMonitor` and `NodeNetworkMonitor`. The block entity now implements `NetworkMonitor` itself.
- Create network statistics with `NetworkMonitorNetworkStatistics#of`, shared by both monitors.

Refs GH-81
```

## 7. Push and open the PR

```shell
git push -u origin {branch}
gh pr create --base develop --title "{title}" --body "{body}" [--label skip-changelog]
```

If the branch already has an open PR (`gh pr view --json url,labels`), don't open another: push, and add a
missing label with `gh pr edit --add-label skip-changelog`.

Check the label landed with `gh pr view --json labels`. Give the user the PR URL and say whether the
`skip-changelog` label was added and why. Don't merge the PR.

## 8. Auto-merge (only when asked)

Turn on auto-merge only when the user asks for it. Pull requests are merged into `develop` with a merge commit (see
`.github/CONTRIBUTING.md`); squash and rebase merging are disabled on the repository, so always use `--merge`:

```shell
gh pr merge {n} --auto --merge
```

Check it with `gh pr view {n} --json autoMergeRequest`.
