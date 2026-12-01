# Skin Changer — Fabric 26.2

Unofficial port of [Skin Changer](https://github.com/edoren/SkinChanger) by **Edoren** (MIT) to **Minecraft 26.2 / Fabric**.

Change your skin and cape on a server on the fly, even in offline mode.

- Requires: Fabric Loader ≥ 0.19.3, Fabric API (26.2), Java 25
- **Architectury is no longer required** (pure Fabric API)
- Install on the **server and on every client**

## Commands
| Command | Description |
|---|---|
| `/skin set <player name or URL>` | Set your skin |
| `/skin clear` | Remove your custom skin |
| `/skin player <target> set\|clear ...` | Same, for another player (OP) |
| `/cape set <player name or URL>` / `/cape clear` | Same for capes |

## Build
`gradle build` (Gradle 9.5.1, Loom 1.17). Output in `build/libs/`.
The CI publishes the built jar and build log to the `ci-output` branch.

## License
MIT — original work © Edoren. See `LICENSE.txt`.
