# 11. No pull requests for Minecraft ports

Date: 2026-12-21

## Status

Accepted

## Context

When a new Minecraft version comes out, people regularly open pull requests that port Refined Storage to it. These
are often generated with an LLM.

This is not a stance against AI. Refined Storage is a hobby project, maintained in spare time, and that time is better
spent on the mod than on reviewing generated changes that nobody has carefully thought through.

We must decide whether we accept those pull requests.

## Decision

We don't accept pull requests that port Refined Storage to a new Minecraft version. The maintainers do the ports
themselves, step by step.

We don't accept them because:

- A port touches most of the code base, so the pull request is too big to review properly. Reviewing it takes as long
  as doing the port ourselves, step by step.
- A change this big can't be checked thoroughly for security issues. Accepting it means shipping code that nobody has
  really assessed.
- These pull requests are often incomplete. They usually only port NeoForge or Fabric.
- The authors often can't take ownership of their changes. An LLM lowers the bar so far that anyone can open a port,
  including people who couldn't have written it themselves. They can't explain the changes or maintain them afterwards.
- A port rarely fits the roadmap of the project. Which Minecraft versions we support, and when, is a decision for the
  maintainers.
- Every port adds another Minecraft version to support. Players don't simply give up an older version, so each new
  version adds to the version matrix the maintainers have to keep up. Every supported version gets its own support
  branch, and every fix and feature has to be backported to each of them, which is a lot of work.

Players who don't want to wait can make an unofficial community port in the meantime, outside this repository.

## Consequences

- Pull requests that port Refined Storage to a new Minecraft version are closed without review.
- A new Minecraft version is supported when the maintainers have ported to it, which may take a while.
- Unofficial community ports may exist in the meantime. They aren't supported by the maintainers.

## References

- [Versioning scheme](008-versioning.md), for how a port to a new Minecraft version affects the version number.
