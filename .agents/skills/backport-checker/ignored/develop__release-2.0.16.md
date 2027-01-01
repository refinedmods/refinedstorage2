# Ignored: develop → release/2.0.16

Commits the maintainers decided not to backport (or forward-port) between these two branches. Never report them as
missing again. Match on the commit hash.

## Ignored commits

| Commit | Message | Issue | Milestone | Reason |
|---|---|---|---|---|
| `b298b37fb` | fix: reject non-positive amounts when creating item stacks | – | – | Not needed on v2: it makes an invariant stricter, which could break things on a stable branch for no real gain. |
| `8b463c03d` | fix: crash when opening the pattern grid alternatives screen | – | – | Not needed on v2. |
| `36d849a37` | fix: autocrafting preview error messages not being shown | – | – | Bug specific to 26.1.2. |
| `096861eb6` | fix: detector and wireless transmitter torches not matching the redstone torch | GH-1287 | v3.0.x | Only needed on newer Minecraft versions. |
| `4ad1cc62f` | fix: network monitor widgets receiving input meant for other widgets | – | – | Not needed on v2. |
| `83e5963fe` | fix: network monitor crash on device add or removal | – | – | Not needed on v2. |
| `f5078a934` | fix: milestone in backport tracker | – | – | Not needed on v2. |
| `c2d6e9edf` | fix: correct the torch model for detectors | – | – | Not needed on v2. |
| `b0e432ad8` | fix: fuzzy crafting recipes in patterns having a wrong expansian | – | – | Bug specific to 26.1.2. |
| `b4d23f9a5` | fix: locking mode always (un)locking the first autocrafter when load balancing | GH-1296 | v3.0.x | Too intrusive to backport: breaks data compatibility. |
| `1ee8c427f` | fix: ignore old processing tasks | – | – | Part of `b4d23f9a5`, which is not backported. |
| `e9a721b1c` | refactor: decouple details from id in sink key | – | – | 26.1.2 only; part of `b4d23f9a5`, which is not backported. |
| `7de33aca8` | fix: security manager not initializing correctly | GH-1354 | v3.0.x | Bug specific to 26.1.2. |
| `d5ca1b452` | fix: dropping and clearing contents when recoloring | GH-1309 | v2.0.x and v3.0.x | Fixes a separate 26.1.2-only bug. GH-1309 itself is fixed on v2 by `74ae88b22`. |
| `454f73336` | fix: crash when another mod tries to extract zero | GH-1317 | v3.0.x | Only on NeoForge 26.1.2, with the new transfer API. Fabric is fixed in `7ebcaf22b` (26.1.2) and `1f3443a4b` (1.21.1). |
| `2fe9d0419` | fix: protect against mods that provide a zero resource | – | – | Bug specific to 26.1.2. |
| `10aa35984` | fix: not passing level information for tooltips | – | – | v2 already uses the `ClientPlatformUtil` tooltip context; it got lost while porting. |
| `ea8dae460` | fix: wrong autocrafter rotation for up/down direction | – | – | Specific to 26.1.2, due to rendering changes. |
| `5c0d3dd10` | fix: make logging less verbose | – | – | Not backported. The log lines only exist on v3. |
| `fc59547d6` | fix: search bar not being able to lose focus | – | – | Bug specific to 26.1.2. |
| `67bf2fb4c` | fix: processing patterns not inserting interleaved ingredient types in the correct order | GH-952 | v2.0.x and v3.0.x | 26.1.2 only: the NeoForge API on 1.21.1 does not support it. |
| `c5b510183` | fix: not being able to extract resources from external storage in grid | – | – | Bug specific to 26.1.2. |
| `872f90f99` | fix: not being able to charge energy items | – | – | Bug specific to 26.1.2. |
| `71195b4ad` | fix: losing disk in portable grid after reopening | – | – | Bug specific to 26.1.2, caused by `872f90f99`. |
| `72854fcc4` | fix: we need to validate its placed | – | – | Bug specific to 26.1.2. |
| `5fd035bef` | fix: server crash from client-only expand/collapse sprites | – | – | Network monitor related. |
| `3af72398f` | fix: inconsistent tostring | – | – | Specific to 26.1.2. |
| `a1bfd4072` | feat: port to 26.1 | GH-1247, GH-1267 | none, none | The port itself. |
| `d8bcb1514` | fix: improve dependencies on fabric | – | – | Porting work. |
| `b8d865171` | fix: missing translation key for controls category | – | – | Porting work. |
| `0c315db97` | fix: missing background sprite on bulk autocrafting request buttons | – | – | Porting work. |
| `f8c6db77e` | fix: warning on startup about missing particle texture on item models | – | – | Porting work. |
| `86d21b0a4` | fix: use java clamp instead of own clamp | – | – | Code cleanup. |
| `4bb73e304` | fix: inspection issues | – | – | Code cleanup. |
| `18cd9dff6` | fix: sonar issues | – | – | Code cleanup. |
| `5b4dfbdcb` | fix: importing too many fluids at once with stack upgrade | – | – | Forward-port direction: the fix is for 1.21.1. `develop` got it during the port to 26.1.2. |
| `617260f86` | refactor: fix sonar violations | – | – | Code cleanup. |
| `b50d8504d` | refactor: remove unecessary optional boxing | – | – | Code cleanup. |
| `7f370370f` | feat: add quartz enriched ingot subtags | #1392 | v3.0.x | Relies heavily on data generators, which 1.21.1 does not use. |
| `b572d5997` | refactor: close network monitor sessions through the monitor | GH-81 | v3.0.x | Part of the network monitor (GH-81), which is v3 only: too intrusive to backport. |
| `c3e016c13` | refactor: remove abstract network monitor | GH-81 | v3.0.x | Part of the network monitor (GH-81), which is v3 only: too intrusive to backport. |
| `8774b5b9e` | refactor: move network monitor selection logic into a session | GH-81 | v3.0.x | Part of the network monitor (GH-81), which is v3 only: too intrusive to backport. |
| `400c92fe8` | fix: code review for relay in network monitor | – | – | Part of the network monitor (GH-81), which is v3 only: too intrusive to backport. |
| `00ad7c210` | feat: network monitor advancement | – | – | Part of the network monitor (GH-81), which is v3 only: too intrusive to backport. |
| `9b69ac7f9` | feat: relay information in the network monitor | – | – | Part of the network monitor (GH-81), which is v3 only: too intrusive to backport. |
| `d0dd5ef1a` | feat: api for network monitor pages | – | – | Part of the network monitor (GH-81), which is v3 only: too intrusive to backport. |
| `a27acc7d9` | feat: wireless network monitor | – | – | Part of the network monitor (GH-81), which is v3 only: too intrusive to backport. |
| `9f3b6764b` | fix: code review for network monitor | – | – | Part of the network monitor (GH-81), which is v3 only: too intrusive to backport. |
| `332b25b52` | refactor: extract details provider base for network nodes | – | – | Part of the network monitor (GH-81), which is v3 only: too intrusive to backport. |
| `e43997de1` | feat: details for the other nodes | – | – | Part of the network monitor (GH-81), which is v3 only: too intrusive to backport. |
| `a0b84c857` | feat: textures, models, recipe, loot table for network monitor | – | – | Part of the network monitor (GH-81), which is v3 only: too intrusive to backport. |
| `f43589b0b` | feat: network monitor device group and category selection | – | – | Part of the network monitor (GH-81), which is v3 only: too intrusive to backport. |
| `a31a4391a` | feat: live activeness and energy usage in the network monitor | – | – | Part of the network monitor (GH-81), which is v3 only: too intrusive to backport. |
| `dd8a3787d` | feat: storage information in the network monitor | – | – | Part of the network monitor (GH-81), which is v3 only: too intrusive to backport. |
| `271667513` | feat: network monitor device selection | – | – | Part of the network monitor (GH-81), which is v3 only: too intrusive to backport. |
| `135b68c6e` | feat: network monitor device grouping, filtering and sorting | – | – | Part of the network monitor (GH-81), which is v3 only: too intrusive to backport. |
| `a4a5ad5bb` | feat: network monitor network statistics | – | – | Part of the network monitor (GH-81), which is v3 only: too intrusive to backport. |
| `1b9a31e3a` | feat: network monitor search | – | – | Part of the network monitor (GH-81), which is v3 only: too intrusive to backport. |
| `d20623fc3` | feat: network node icon supports multiple variants | – | – | Part of the network monitor (GH-81), which is v3 only: too intrusive to backport. |
| `0ee9d8fa5` | feat: sync added and removed devices | – | – | Part of the network monitor (GH-81), which is v3 only: too intrusive to backport. |
| `2abbec9ab` | feat: network monitor screen | – | – | Part of the network monitor (GH-81), which is v3 only: too intrusive to backport. |
| `f791473e0` | feat: network monitor block | – | – | Part of the network monitor (GH-81), which is v3 only: too intrusive to backport. |
| `0ec2c292b` | feat: monitor network node | – | – | Part of the network monitor (GH-81), which is v3 only: too intrusive to backport. |
| `4cf9f5e55` | feat: graph listener api | GH-81 | v3.0.x | Part of the network monitor (GH-81), which is v3 only: too intrusive to backport. |
| `8b3641f86` | fix: showing pins even if the grid is inactive | – | – | Part of grid pinning (GH-1203, GH-954), which is v3 only: it breaks backward compatibility, because grid resources suddenly have to be persisted. |
| `76be86fc9` | fix: render pin slot background for the entire row | – | – | Part of grid pinning (GH-1203, GH-954), which is v3 only: it breaks backward compatibility, because grid resources suddenly have to be persisted. |
| `682881f1d` | feat: show autocrafting task status from the grid | – | – | Part of grid pinning (GH-1203, GH-954), which is v3 only: it breaks backward compatibility, because grid resources suddenly have to be persisted. |
| `73459c590` | feat: subscribe to grid autocrafting status from the client | – | – | Part of grid pinning (GH-1203, GH-954), which is v3 only: it breaks backward compatibility, because grid resources suddenly have to be persisted. |
| `413492fe4` | feat: add autocrafting pins and track task finishing while grid is open | – | – | Part of grid pinning (GH-1203, GH-954), which is v3 only: it breaks backward compatibility, because grid resources suddenly have to be persisted. |
| `ddf5fee48` | feat: add and purge autocrafting pins on grid open | – | – | Part of grid pinning (GH-1203, GH-954), which is v3 only: it breaks backward compatibility, because grid resources suddenly have to be persisted. |
| `971fa2cb9` | feat: sync currently autocrafting on grid open | – | – | Part of grid pinning (GH-1203, GH-954), which is v3 only: it breaks backward compatibility, because grid resources suddenly have to be persisted. |
| `abd7347eb` | refactor: pin storage | – | – | Part of grid pinning (GH-1203, GH-954), which is v3 only: it breaks backward compatibility, because grid resources suddenly have to be persisted. |
| `c5ee39ffe` | feat: grid listens to autocrafting changes now | GH-954 | v3.0.x | Part of grid pinning (GH-1203, GH-954), which is v3 only: it breaks backward compatibility, because grid resources suddenly have to be persisted. |
| `754b302df` | refactor: move display info only relevant to grids to grid resource type | – | – | Part of grid pinning (GH-1203, GH-954), which is v3 only: it breaks backward compatibility, because grid resources suddenly have to be persisted. |
| `02a621e11` | feat: don't show empty pin rows | – | – | Part of grid pinning (GH-1203, GH-954), which is v3 only: it breaks backward compatibility, because grid resources suddenly have to be persisted. |
| `a5d2376cd` | feat: dragged pin hint has a translucent overlay now | – | – | Part of grid pinning (GH-1203, GH-954), which is v3 only: it breaks backward compatibility, because grid resources suddenly have to be persisted. |
| `b77ba3327` | fix: pins overflowing on small grid size | – | – | Part of grid pinning (GH-1203, GH-954), which is v3 only: it breaks backward compatibility, because grid resources suddenly have to be persisted. |
| `2567e21b7` | fix: reduce treshold so we move the right existing pin instead of the wrong one | – | – | Part of grid pinning (GH-1203, GH-954), which is v3 only: it breaks backward compatibility, because grid resources suddenly have to be persisted. |
| `1e111d8a0` | fix: no ability to drag when scrolled | – | – | Part of grid pinning (GH-1203, GH-954), which is v3 only: it breaks backward compatibility, because grid resources suddenly have to be persisted. |
| `7bf9fe572` | fix: ability to drag when already holding an item | – | – | Part of grid pinning (GH-1203, GH-954), which is v3 only: it breaks backward compatibility, because grid resources suddenly have to be persisted. |
| `26d942d2a` | feat: store grid pins | GH-1203 | v3.0.x | Part of grid pinning (GH-1203, GH-954), which is v3 only: it breaks backward compatibility, because grid resources suddenly have to be persisted. |
| `e2ea76bb1` | feat: grid pinning | GH-1203 | v3.0.x | Part of grid pinning (GH-1203, GH-954), which is v3 only: it breaks backward compatibility, because grid resources suddenly have to be persisted. |
| `86205d29a` | feat: config option to turn grid pins off | GH-1395 | v3.0.x | Part of grid pinning (GH-1203, GH-954), which is v3 only: it breaks backward compatibility, because grid resources suddenly have to be persisted. |
| `f33a0cb3e` | feat: split grid pins config option into manual and autocrafting pins | – | – | Part of grid pinning (GH-1203, GH-954), which is v3 only: it breaks backward compatibility, because grid resources suddenly have to be persisted. |
| `38192b53f` | fix: restore grid screen methods for Step Crafter compatibility | – | – | Forward-port direction: v3 doesn't keep compatibility with addons that rely on internal code. |
| `9b1b9963d` | fix: multiple search fields focused in the network monitor | – | – | Part of the network monitor (GH-81), which is v3 only: too intrusive to backport. |
| `03e55c187` | feat: network monitor page input, tick and widgets api | – | – | Part of the network monitor (GH-81), which is v3 only: too intrusive to backport. |
| `d41eb9a2c` | feat: network monitor menu api to get the network | – | – | Part of the network monitor (GH-81), which is v3 only: too intrusive to backport. |
| `8ded25543` | feat: add api for custom network monitor details elements | – | – | Part of the network monitor (GH-81), which is v3 only: too intrusive to backport. |
| `d6cfe64b7` | fix: external storage skipping slots after an empty slot | GH-1428 | v3.0.x | Bug specific to 26.1.2: it is in the NeoForge transfer API code. |
| `1b5dd2297` | fix: grid taking items when opened with right-click | GH-1421 | v3.0.x | Bug specific to 26.1.2: v2 extracts on click, not on release. |
| `0f3428879` | fix: enchanted book upgrade recipes showing any enchanted book as ingredient | GH-1419 | v3.0.x | Bug specific to 26.1.2. |
| `2bbec8cb0` | fix: enchanted book upgrade recipes not showing in jei on fabric | GH-1419 | v3.0.x | Bug specific to 26.1.2. |
| `15f5e89c4` | fix: silk touch upgrade not being craftable | GH-1419 | v3.0.x | Bug specific to 26.1.2. |
| `45405b379` | fix: restore SimpleNetworkNode for addon compatibility | – | – | Not needed on v2: `SimpleNetworkNode` was never renamed there. |
| `1629cac8a` | fix: restore compat with recipe mod integrations | – | – | Forward-port direction: on 26.1.2 the recipe mod integrations are fixed upstream, so no change in Refined Storage is needed. |
| `97ccb3e19` | feat: show why a network monitor is inactive | GH-1298 | none | Part of the network monitor (GH-81), which is v3 only. |
| `c66c89f54` | feat: disk drive progress bar per storage type | GH-370 | none | Implemented only for Minecraft 26.1.2, as it relies on quite a bit of GUI code that is only present on that version. |
| `eda3b3024` | fix: scaling and y offset issues on pin and autocraftable tooltip | – | – | Backported as `7426b78ee`, without the pin part, because pins are v3 only. |
| `7426b78ee` | fix: scaling issues on autocraftable tooltip | – | – | Forward-ported as `eda3b3024`. |
| `8ba90e793` | fix: show the stored amount of a dismantled storage block | – | – | Too complicated for minimal gain: the bug is only visual and a real edge case. |
| `584c37c6c` | feat: api for addons to attach something to cables | – | – | 26.1.2 only, as it is an extensive API addition. |
| `d6834d12e` | fix: keep the custom name of a dismantled device | – | – | The bug does not exist on 1.21.1. |
| `d8ac81c93` | feat: show the configuration of a dismantled importer in its tooltip | GH-866 | v3.0.x | Part of the configuration tooltip for dismantled devices (GH-866): mainly rendering changes, which do not merge cleanly. |
| `338ec9610` | feat: show the configuration of a dismantled exporter in its tooltip | GH-866 | v3.0.x | Part of the configuration tooltip for dismantled devices (GH-866): mainly rendering changes, which do not merge cleanly. |
| `22ebb2fa8` | feat: show the configuration of a dismantled constructor in its tooltip | GH-866 | v3.0.x | Part of the configuration tooltip for dismantled devices (GH-866): mainly rendering changes, which do not merge cleanly. |
| `1df0df085` | feat: show the configuration of a dismantled destructor in its tooltip | GH-866 | v3.0.x | Part of the configuration tooltip for dismantled devices (GH-866): mainly rendering changes, which do not merge cleanly. |
| `ad15f1016` | feat: show the configuration of a dismantled wireless transmitter in its tooltip | GH-866 | v3.0.x | Part of the configuration tooltip for dismantled devices (GH-866): mainly rendering changes, which do not merge cleanly. |
| `c72676c06` | feat: show the configuration of a dismantled interface in its tooltip | GH-866 | v3.0.x | Part of the configuration tooltip for dismantled devices (GH-866): mainly rendering changes, which do not merge cleanly. |
| `58a272726` | feat: show the configuration of a dismantled detector in its tooltip | GH-866 | v3.0.x | Part of the configuration tooltip for dismantled devices (GH-866): mainly rendering changes, which do not merge cleanly. |
| `b5e1f4db5` | feat: show the configuration of a dismantled disk interface in its tooltip | GH-866 | v3.0.x | Part of the configuration tooltip for dismantled devices (GH-866): mainly rendering changes, which do not merge cleanly. |
| `912141754` | feat: show the configuration of a dismantled disk drive in its tooltip | GH-866 | v3.0.x | Part of the configuration tooltip for dismantled devices (GH-866): mainly rendering changes, which do not merge cleanly. |
| `a322b0436` | feat: show the configuration of a dismantled external storage in its tooltip | GH-866 | v3.0.x | Part of the configuration tooltip for dismantled devices (GH-866): mainly rendering changes, which do not merge cleanly. |
| `37b86a3fa` | feat: show the configuration of a dismantled relay in its tooltip | GH-866 | v3.0.x | Part of the configuration tooltip for dismantled devices (GH-866): mainly rendering changes, which do not merge cleanly. |
| `d4a8b22e0` | feat: show the configuration of a dismantled autocrafter in its tooltip | GH-866 | v3.0.x | Part of the configuration tooltip for dismantled devices (GH-866): mainly rendering changes, which do not merge cleanly. |
| `30e68fe11` | feat: show the configuration of a dismantled network transmitter in its tooltip | GH-866 | v3.0.x | Part of the configuration tooltip for dismantled devices (GH-866): mainly rendering changes, which do not merge cleanly. |
| `d9d7cc294` | feat: show the configuration of a dismantled security manager in its tooltip | GH-866 | v3.0.x | Part of the configuration tooltip for dismantled devices (GH-866): mainly rendering changes, which do not merge cleanly. |
| `56c74ac0c` | feat: show the configuration of a dismantled storage monitor in its tooltip | GH-866 | v3.0.x | Part of the configuration tooltip for dismantled devices (GH-866): mainly rendering changes, which do not merge cleanly. |
| `4cc48e3e1` | feat: show the configuration of a dismantled storage block in its tooltip | GH-866 | v3.0.x | Part of the configuration tooltip for dismantled devices (GH-866): mainly rendering changes, which do not merge cleanly. |
| `7e501930b` | fix: only start dragging a grid resource after moving a few pixels | – | – | Part of grid pinning (GH-1203, GH-954), which is v3 only: dragging a resource is how it gets pinned, and v2 has no drag code in the grid. |
| `c56bfc6cb` | refactor: deprecate storage transfer between item and block entity | – | – | Code cleanup: it only deprecates API methods as a note for the next port. |
| `06523c150` | feat: add saved grid filters | GH-85 | none | Saved grid filters (GH-85) are not backported: they are a quality of life feature with too many rendering changes. |
| `25262f80e` | feat: add grid searches for enchanted and damaged items | GH-85 | none | Only for 26.1.2: these searches are only useful together with saved grid filters (GH-85), which are not backported. |
| `bcf3487ad` | feat: let autocrafting tasks return outputs into the network as a task actor | GH-1137 | v3.x | Part of letting the autocrafting upgrade manage its own tasks (GH-1137), which is not backported because it is very breaking for the API. |
| `1ae0d6004` | feat: let the exporter manage its own autocrafting tasks | GH-1137 | v3.x | Part of letting the autocrafting upgrade manage its own tasks (GH-1137), which is not backported because it is very breaking for the API. |
| `53e910756` | feat: let the interface manage its own autocrafting tasks | GH-1137 | v3.x | Part of letting the autocrafting upgrade manage its own tasks (GH-1137), which is not backported because it is very breaking for the API. |
| `ddc71a468` | refactor: share autocrafting task ownership between exporter and interface | GH-1137 | v3.x | Part of letting the autocrafting upgrade manage its own tasks (GH-1137), which is not backported because it is very breaking for the API. |
| `cb6e54eda` | feat: export config defaults for the documentation | – | – | Not needed on v2: the documentation is only built and published from develop. |
| `0cb1b0926` | feat: export recipes for the documentation | – | – | Not needed on v2: the documentation is only built and published from develop. |
| `162257e1e` | fix: home page and images on mobile | – | – | Not needed on v2: the documentation is only built and published from develop. |
| `377f996a1` | fix: table of contents floating on mobile in local docs | – | – | Not needed on v2: the local docs only exist on develop. |
| `24442f616` | revert: no crowdin after all | – | – | Not needed on v2: crowdin.yml was never removed there, so there is nothing to revert. |
| `4f0a5e223` | fix: add translations for silicon and quartz enriched ingot tags | – | – | Already covered on v2 by `98ae51b4d`, which adds the silicon tag translation. The quartz enriched ingot tags do not exist on v2. |
| `98ae51b4d` | fix: add translation for silicon tag | – | – | Already covered on develop by `4f0a5e223`, which adds the same silicon tag translation. |
