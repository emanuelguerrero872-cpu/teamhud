# Team HUD (Fabric, client-side)

A client-only Fabric mod that adds a movable HUD showing your teammates' **coordinates and health**.

Built for **Minecraft 1.21.1** (Fabric Loader 0.16+, Fabric API, Java 21).

## Install
Drop `teamhud-1.0.0.jar` into your `mods` folder together with Fabric API. It is client-only, so servers don't need it.

## Use
- Press **H** (rebindable under Controls > Team HUD) or run `/teamhud edit` to open the editor.
- **Drag** the HUD to move it. **Scroll** to resize it. **Esc** or **Done** saves.
- Buttons toggle coords, health, distance, your own line, the background, and scoreboard-team tracking.

### Who counts as "your team"?
1. Everyone on your **vanilla scoreboard team** (the `/team` system many minigame and SMP servers use).
2. Anyone you add by hand: `/teamhud add <name>`, `/teamhud remove <name>`, `/teamhud list`.
3. `/teamhud toggle` shows or hides the whole HUD.

## Limitation (important)
The client only knows another player's position and health while that player is **loaded in your render distance**. Teammates farther away show as "out of range". A client-side mod can't get around that; a server-side plugin or mod is needed to send you far-away positions.

## Build
```
./gradlew build
```
The jar lands in `build/libs/` (use the one without `-sources`). Config is saved to `config/teamhud.json`.
