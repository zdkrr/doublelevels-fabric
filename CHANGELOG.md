# Double Levels 2.0.0 — release notes

## Release build for Minecraft 26.3

- Java/Fabric rewrite with server-authoritative progression for singleplayer and dedicated multiplayer
- Progress saved by the mod in `config/doublelevels/progress.json`
- Eleven independent upgrade branches with six ranks each
- Upgrade currency earned from blocks, hostile mobs and selected advancements
- Pause-menu entry point with a fully interactive custom screen
- Responsive layout recalculated from the current GUI size and window dimensions
- Nine-slice and fixed-emblem rendering keeps button, card and title ornaments at pixel scale instead of stretching them with the widget
- Generated pixel-art medieval atlas set with stone, dark oak, brass and emerald materials, cropped into nearest-neighbor Minecraft textures
- Separate textured assets for the title plate, balance badge, section heading, branch cards, buttons, cost plate and progress cells
- Five custom UI sounds for hover, click, purchase, success and error states
- Custom animated HUD toast for earned development points
- Custom emerald-gold world particle for progression events
- Animated GUI motes, selection aura, level-up burst and progress-bar shimmer
- Server-side purchase validation and GUI notices for insufficient points or maximum rank
- No scoreboard storage for the progression currency
- No join activation message in chat

## Verification

The release JAR passes `clean build` with Java 25, Fabric Loom 1.17.21 and the Minecraft 26.3 mappings cached for this project. The JAR contains the client screen, HUD toast, custom particle classes, particle JSON, generated GUI textures and five UI sound files. A live Minecraft client screenshot was not used for this verification because the shared desktop is the user's active PC.
