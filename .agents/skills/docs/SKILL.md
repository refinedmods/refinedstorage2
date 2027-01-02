---
name: docs
description: Write or update the player-facing documentation in docs/ (AsciiDoc pages, nav.json, icons), and build it locally with local-docs to preview it. Use when the user asks to add or change docs, document a new block/item/feature, add icons to the docs, or build/preview/test the docs site.
---

# Docs

The player-facing documentation lives in `docs/` and is published on refinedmods.com by
[Refined Sites](https://github.com/refinedmods/refinedsites). `local-docs/` builds it locally.

## Layout

- `docs/pages/<section>/<page>.adoc`: one page per block or item, grouped by section
  (`networking`, `storage`, `wireless-networking`, `autocrafting`, ...).
- `docs/pages/<section>/index.adoc`: lists the section's pages with `xref:`.
- `docs/nav.json`: the sidebar. Every new page goes here too, in the matching section.
- `docs/partials/`: shared snippets, such as `connections-all.adoc`, `recoloring.adoc`,
  `redstone-mode.adoc`. Include them with `include::../../partials/<name>.adoc[]`.
- `docs/assets/<name>.png`: icons, 64x64, referenced by the page's `:icon:` attribute.

## Writing a page

Copy the structure of a similar existing page (for example, a wireless item follows
`wireless-networking/wireless-autocrafting-monitor.adoc`, a creative variant follows
`creative-wireless-autocrafting-monitor.adoc`):

```asciidoc
= Network Monitor
:icon: network-monitor.png
:from: v3.3.0

The {doctitle} ...
```

- `:from:` is the version that introduces the feature: the next release after the latest
  tag (`git describe --tags --abbrev=0`), see `CHANGELOG.md`.
- Keep it non-technical and short: what it is for and what a player can do with it. Don't
  describe every setting, every integration with other blocks, or implementation details.
- Don't put admonitions (`NOTE:`, `TIP:`, `IMPORTANT:`, ...) in the page's introduction, right under
  the title. Put each one in the section it's about, and add a section for it if there is none (for
  example, `== Obtaining` for "only in creative mode" notes on creative items).
- Use the in-game names from `en_us.json` for blocks, items and options.
- Only include partials for behavior the block really has (for example, no redstone mode
  section if the block has no redstone mode).
- Update the section's `index.adoc` and `nav.json`. Check `nav.json` still parses:
  `python3 -m json.tool docs/nav.json > /dev/null`.

## Recipes

Pages show recipes with the `recipes::<item id>[]` block macro, under a `== Recipe` (or
`== Recipes`) section after the page's introduction:

```asciidoc
== Recipe

recipes::refinedstorage:controller[]
```

It renders every recipe that produces that item. Two files in `docs/` feed it:

- `docs/recipes.json` is generated: don't edit it. `./gradlew :refinedstorage-neoforge:runData`
  writes it (`RecipeDocsProvider`) with every recipe from `MainRecipeProvider`, tags expanded to
  the Minecraft and Refined Storage items in them, and the English name of each item.
- `docs/items.json` is maintained by hand. It maps every item ID in `recipes.json` to an `icon`
  (relative to `docs/assets/`) and either a `page` (relative to `docs/pages/`) or a `url` (Minecraft
  items link to `https://minecraft.wiki/w/<Name>`). An item without an icon shows a question mark.

Every item uses a 32x32 IconExporter export (`/iconexporter export 32`, in
`run/icon-exports-x32-<namespace>/`) copied to `docs/assets/recipe-icons/<namespace>/<path>.png`, also
when the item has a 64x64 page icon. Only copy the icons `items.json` refers to, never
the whole export: every file ends up in the published site.

When a recipe changes, run datagen, then add any new item IDs to `items.json` with their icons.

## Default values

Pages show the default config values of their block or item in a `== Default values` table at the end
of the page, with the `var:<path>[]` inline macro:

```asciidoc
== Default values

These are the default values. They can be changed in the Refined Storage config.

|===
| Setting | Default

| Energy usage per tick
| var:config.diskDrive.energyUsage[]
|===
```

`docs/variables.json` is generated: don't edit it. Datagen (`VariablesDocsProvider`) writes the
defaults of the NeoForge config under `config`, nested like the config file, so the path is the
config key with dots. True and false show as Yes and No. The build fails on a path that doesn't
exist or that points to an object.

Energy has no unit in Refined Storage: write "Energy usage per tick", "Energy capacity" or "Energy
used to <action>", like the in-game texts. When a config value is added, add it to the table of
its page.

## Icons

Icons are exported in-game with the
[IconExporter](https://www.curseforge.com/minecraft/mc-mods/iconexporter) mod. It's not a
Gradle dependency: the user drops the IconExporter and Cyclops Core jars in
`refinedstorage-neoforge/run/mods`, starts the NeoForge client and runs
`/iconexporter export` (size 64 by default). The icons end up in
`refinedstorage-neoforge/run/icon-exports-x64/`, named `refinedstorage__<item_id>.png`, with
variants having their components appended
(`refinedstorage__wireless_grid__{'refinedstorage__energy'__1000L}.png`).

You can't run the export yourself: tell the user which icons you need and ask them to run
it. Then copy the files to `docs/assets/` with kebab-case names
(`refinedstorage__network_monitor.png` -> `network-monitor.png`).

- Use the active look, like the existing icons. Block items export as active. Wireless
  items only look active when bound to a network, and the export only has unbound ones,
  so they come out inactive (charging doesn't help).
- To export the active look, temporarily point `on_false` to the active model in the
  item's definition in
  `refinedstorage-common/src/generated/resources/assets/refinedstorage/items/<item>.json`,
  have the user export again, copy the icon, and revert the JSON with `git checkout`.
- Creative variants reuse the normal variant's icon.
- Look at the icon (Read the PNG) before using it.

## Building and previewing

```shell
cd local-docs && ./build-docs.sh
```

This downloads Refined Sites if needed and builds the docs from this checkout
(`playbook.json` points at `../`) into `local-docs/output/`.

Check the build log ends with `Done!`, and that the new pages and icons are in
`local-docs/output/`. Give the user the full path of the pages you changed
(`local-docs/output/refined-storage/<section>/<page>.html`) so they can open them
themselves. `output/` and the jar are gitignored.
