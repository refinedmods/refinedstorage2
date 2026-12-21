# AGENTS.md

## Code style

### Javadoc

Only files in modules whose name ends in `-api` need Javadoc, as those are consumed by addons.

Don't add Javadoc to classes, methods or fields in the other modules (`refinedstorage-network`,
`refinedstorage-common`, `refinedstorage-fabric`, `refinedstorage-neoforge`, ...).

### Comments

Don't write inline code comments (`//` or `/* */`), in any module. Let the code speak for itself:
pick clear names, or extract a well-named method or variable instead of explaining with a comment.

The exception is tests: split a test into its phases with `// Arrange`, `// Act` and `// Assert`
comments, as the existing tests do.

## Checkstyle

Run Checkstyle once a piece of work is done (a feature, a fix, a refactoring), and fix what it
reports before handing the work back. Don't run it after every single edit.

Check only the modules you changed:

```shell
./gradlew :refinedstorage-common:checkstyleMain :refinedstorage-common:checkstyleTest
```

Or check every module with `./gradlew checkstyleMain checkstyleTest`. Violations are printed in
the output and written to `<module>/build/reports/checkstyle/main.xml` (or `test.xml`). The rules
are in `config/checkstyle/checkstyle.xml`.

## Documentation

The player-facing documentation is in `docs/`. When a change adds or changes behavior a player
can see (a new block or item, a new option, changed behavior), update the docs in the same
piece of work. Keep the docs non-technical and short.

Use the `docs` skill (`.claude/skills/docs/SKILL.md`): it covers the page layout, the
navigation, exporting icons with the
[IconExporter](https://www.curseforge.com/minecraft/mc-mods/iconexporter) mod, and building
the docs locally with `local-docs/build-docs.sh`.
