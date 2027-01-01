# Contributing

## Talk to a human first

Only collaborators can open pull requests.

Too many pull requests are generated with an LLM and opened without much thought, which leaves the whole burden of
review on the maintainers. The maintainers can use an LLM too, and when they make a change themselves, they follow the
reasoning behind it as it happens. That is much easier than reviewing the result afterwards. If you can't bring more
to a change than a prompt, leave it to the maintainers.

This is not a stance against AI. Refined Storage is a hobby project, maintained in spare time, and that time is better
spent on the mod than on reviewing generated changes that nobody has thought through.

If you have experience with software engineering and can explain every part of your change and why it's built that
way, talk to the maintainers about it in `#refinedstorage-dev` on [Discord](https://discordapp.com/invite/VYzsydb)
before you start. They decide whether the change is wanted, and may upstream your commits themselves.

Bugs and feature requests go to [GitHub issues](https://github.com/refinedmods/refinedstorage2/issues).

Translations are done on [Crowdin](https://crowdin.com/project/refined-storage-2), not through pull requests.

### Ports to a new Minecraft version

Pull requests that port Refined Storage to a new Minecraft version are never accepted, not even after talking to the
maintainers. They are too big to review and to check for security issues, they often leave out a platform, and every
port adds another Minecraft version for the maintainers to support. The maintainers do the ports themselves. The full
reasoning is in [ADR 11](../docs/architecture/decision/011-no-community-ports.md).

If you can't wait for the official port, you are welcome to make an unofficial community port in the meantime.

## Quickstart

- Commit messages follow [Conventional Commits](https://www.conventionalcommits.org/en/v1.0.0/).
- Branch names follow `{category}/GH-{issue number}/{lowercase-description}`.
- Keep branches up to date by rebasing, not merging.
- Add a `CHANGELOG.md` entry for changes a player would notice.
- Update the player documentation in `docs/` for changes a player would notice.
- Write tests, and keep Checkstyle happy.

## Pull requests

- Keep pull requests small, so they are easy to review.
- Give every commit a clear purpose and a fitting message.
- Keep your branch up to date with `develop` by rebasing. Merging makes the history hard to follow.
- Pull requests are merged into `develop` with a merge commit.

### Commit messages

Commit messages must follow [Conventional Commits](https://www.conventionalcommits.org/en/v1.0.0/), using the
[conventional config](https://github.com/conventional-changelog/commitlint/tree/master/%40commitlint/config-conventional)
of [Commitlint](https://commitlint.js.org/).

The format is `type(optional scope): subject`, optionally followed by a body and a footer, each after a blank line.

- The type is lowercase and one of: `build`, `chore`, `ci`, `docs`, `feat`, `fix`, `perf`, `refactor`, `revert`,
  `style`, `test`.
- The subject is required, doesn't end with a `.`, and isn't in sentence case, start case, Pascal case or upper case.
- The header is at most 100 characters, with no leading or trailing whitespace.
- Lines in the body and footer are at most 100 characters. Wrap the body by hand: a paragraph on a single line
  is rejected.

For example: `fix: crash when removing a disk drive` or `feat(grid): add search history`.

### Branch names

Branch names end up in the history through merge commits, so they follow a fixed format:
`{category}/GH-{issue number}/{lowercase-description}`, at most 50 characters long.

- The category is one of the commit message types listed above.
- Use `NO-ISSUE` when there is no GitHub issue.

For example: `fix/GH-123/add-branch-linting` or `docs/NO-ISSUE/cleanup`.

### Changelog

`CHANGELOG.md` follows [Keep a Changelog](https://keepachangelog.com/en/1.0.0/). It is written for players: leave out
technical terms and changes that players don't notice. A pull request without a player-facing change can skip the
changelog check with the `skip-changelog` label.

## Code style

Checkstyle validates the code style in the build. Import
[config/checkstyle/checkstyle.xml](../config/checkstyle/checkstyle.xml) or
[config/intellij-code-style.xml](../config/intellij-code-style.xml) into your IDE, and use the
[CheckStyle-IDEA plugin](https://plugins.jetbrains.com/plugin/1065-checkstyle-idea) to spot violations early.

Public APIs are annotated with `@API` from [API Guardian](https://github.com/apiguardian-team/apiguardian).

## Testing

Add tests when adding functionality or fixing a bug. Tests are as important as the implementation: they prevent
regressions, document the code and let the project evolve. Keep them readable.

Tests validate behavior, not the internal structure of the code, so avoid mocking.

- **Unit tests** live in the API modules and don't know about Minecraft. A "unit" is a unit of behavior, not a class.
  Tests in `refinedstorage-network` use the `refinedstorage-network-test` JUnit extension to set up networks.
- **Integration tests** are Minecraft gametests in the test source set of `refinedstorage-neoforge`. They cover the
  chain from Minecraft down to the API modules.

The API modules need at least 80% line coverage (checked by
[SonarQube](https://sonarcloud.io/organizations/refinedmods/quality_gates/show/9)) and 90% mutation coverage (checked by
[Pitest](https://pitest.org/)). The platform modules are excluded, as they are mostly Minecraft-specific code.

## Documentation

- **Player documentation** is in `docs/`, written in AsciiDoc and built with
  [Refined Sites](https://github.com/refinedmods/refinedsites). Run `local-docs/build-docs.sh` to build it into
  `local-docs/output/`. It is published on [refinedmods.com](https://refinedmods.com) through
  [refinedmods.github.io](https://github.com/refinedmods/refinedmods.github.io).
- **Architecture Decision Records** are in [docs/architecture/decision](../docs/architecture/decision).

## Modules

Only `refinedstorage-common`, `refinedstorage-fabric` and `refinedstorage-neoforge` (and their `-api` modules) depend on
Minecraft.

| Name                              | Use in addons | Description                                                                 |
|-----------------------------------|---------------|-----------------------------------------------------------------------------|
| `refinedstorage-core-api`         | ✔️            | Utility classes and enums.                                                  |
| `refinedstorage-autocrafting-api` | ✔️            | Autocrafting.                                                               |
| `refinedstorage-network-api`      | ✔️            | Storage networks.                                                           |
| `refinedstorage-network`          | ❌             | Implementation of `refinedstorage-network-api`.                             |
| `refinedstorage-network-test`     | ✔️            | JUnit extension to set up networks and network nodes in tests.              |
| `refinedstorage-query-parser`     | ✔️            | Lexer and parser for Grid search queries.                                   |
| `refinedstorage-resource-api`     | ✔️            | Resource handling.                                                          |
| `refinedstorage-storage-api`      | ✔️            | Storage.                                                                    |
| `refinedstorage-common-api`       | ✔️            | The Refined Storage API for use in Minecraft.                               |
| `refinedstorage-common`           | ❌             | Common mod code. Most gameplay code lives here.                             |
| `refinedstorage-fabric-api`       | ✔️            | Additional API for Fabric.                                                  |
| `refinedstorage-fabric`           | ❌             | Fabric platform code.                                                       |
| `refinedstorage-neoforge-api`     | ✔️            | Additional API for NeoForge.                                                |
| `refinedstorage-neoforge`         | ❌             | NeoForge platform code and the gametests.                                   |

## Releasing

The project uses [Gitflow](https://www.atlassian.com/git/tutorials/comparing-workflows/gitflow-workflow) and
[Semantic Versioning](https://semver.org/spec/v2.0.0.html). The GitHub workflows come from
[Refined Architect](https://github.com/refinedmods/refinedarchitect).

### Release

1. Make sure `CHANGELOG.md` contains all unreleased changes.
2. Run the "Draft release" workflow and pick the release type (major, minor or patch). It bumps the latest version in
   `CHANGELOG.md`, creates a release branch, updates the changelog and opens a pull request into `main`.
3. Review and merge that pull request. The "Publish release" workflow then builds and publishes the release (GitHub
   releases, Maven, CurseForge, Modrinth), announces it, and opens a pull request that merges `main` back
   into `develop`.

### Hotfix

1. Create a hotfix branch off `main` and commit the fix.
2. Update `CHANGELOG.md` with the version number and release date.
3. Open a pull request into `main`. Merging it triggers the "Publish release" workflow.

### Support release

A support branch keeps releasing an older major version, for example `support/2.x` for 2.x releases.

1. Create the support branch, for example `support/2.x`, off the last release of that major version. On that branch,
   change `.github/workflows/publish-release.yml` so it triggers on pull requests into the support branch instead of
   `main`:

   ```yaml
   name: Publish release
   on:
     pull_request:
       branches:
         - support/2.x
       types:
         - closed
   ```

2. Create a release branch off the support branch, for example `release/2.0.10`.
3. Push the commits for the release to that branch, for example by cherry-picking them from `develop`.
4. In `CHANGELOG.md`, move the entries from `## [Unreleased]` to a new version heading with the release date, for
   example `## [2.0.10] - 2026-12-30`. The "Publish release" workflow reads the release notes from that heading.
5. Open a pull request into the support branch. Merging it triggers the "Publish release" workflow.

## Workflows

- **Build** (pull requests, pushes to `develop` and `main`): builds, runs the tests and gametests, Checkstyle, Pitest
  and SonarQube analysis. Pull requests from forks aren't analyzed by SonarQube.
- **Draft release** (manual): starts a release.
- **Publish release** (pull request merged into `main`, or into a support branch): publishes a release, hotfix or
  support release.
- **Validate changelog** (pull requests): checks that `CHANGELOG.md` is valid and updated.
- **Validate commit messages** (pull requests): checks commits against Conventional Commits.
- **Validate branch names** (pull requests): checks the branch name format.
- **Issue for unsupported version** (issues): comments on issues about unsupported versions.
- **Lock resolved issues and PRs** (nightly): locks resolved issues and pull requests.
