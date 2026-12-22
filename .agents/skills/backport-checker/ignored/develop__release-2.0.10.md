# Ignored: develop → release/2.0.10

Commits the maintainers decided not to backport (or forward-port) between these two branches. Never report them as
missing again. Match on the commit hash.

## Ignored topics

Whole features that exist on one side only. The script puts every commit with one of the issues, or a subject matching
one of the keywords (regular expressions, case-insensitive), under the topic. Commits it misses are judged from the
subject, body and changed files.

| Topic | Issues | Milestone | Subject keywords | Reason |
|---|---|---|---|---|
| Grid pinning, including autocrafting status in the grid | GH-1203, GH-954 | none, none | `\bpins?\b`, `pinning`, `\bdrag\b`, `autocrafting (task )?(status\|changes)`, `currently autocrafting`, `display info only relevant to grids` | v3 only: it breaks backward compatibility, because grid resources suddenly have to be persisted. |
| Network monitor, including the wireless variant, its API and the graph listener API | GH-81 | v3.0.x | `network monitor`, `monitor network`, `network nodes?\b`, `graph listener`, `devices`, `other nodes` | v3 only: too intrusive to backport. |

## Ignored commits

| Commit | Message | Issue | Milestone | Reason |
|---|---|---|---|---|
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
| `67bf2fb4c` | fix: processing patterns not inserting interleaved ingredient types in the correct order | GH-952 | v2.0.0-beta | 26.1.2 only: the NeoForge API on 1.21.1 does not support it. |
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
