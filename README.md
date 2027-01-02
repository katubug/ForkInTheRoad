# RoadWeaver
[![Modrinth Downloads](https://img.shields.io/modrinth/dt/6jk8Pote?style=flat-square&logo=Modrinth&label=Modrinth)](https://modrinth.com/mod/roadweaver)
[![CurseForge Downloads](https://img.shields.io/curseforge/dt/1358489?style=flat-square&logo=CurseForge&label=CurseForge&color=f16436)](https://www.curseforge.com/minecraft/mc-mods/roadweaver)
[![Discord Invite](https://img.shields.io/badge/Discord-Join-5865F2?logo=discord&logoColor=white&style=flat-square)](https://discord.gg/tUJMJkbbr2)
[![Github Stars](https://img.shields.io/github/stars/shiroha-233/RoadWeaver?logo=github&style=flat-square)](https://github.com/shiroha-233/RoadWeaver)

English | [简体中文](README_CN.md)

A Minecraft mod that automatically generates beautiful roads between villages or custom structures.

## Key Features

### 1. Smart Road Generation

- **Intelligent Pathfinding**: Multiple pathfinding algorithms that avoid steep and dangerous areas; adjusts routes based on terrain height, biomes, and ground stability
- **Bezier Curves**: Applies Bezier curve smoothing to polyline paths, creating natural smooth curves and avoiding sharp turns
- **Multiple Road Types**:
  - Artificial roads: (stone bricks, slabs), (dirt, mud bricks), etc., or add your own with a datapack
  - Natural roads: Biome-adaptive road materials
- **Obstacle Avoidance**: Cuts, fills terrain and removes trees to ensure road passability
- **Tunnel & Bridge System**: Tunnels through mountains, bridges over water
- **Slab System**: Fills slabs at elevation changes to improve passability
- **Road Foundation**: Smoothly interpolates surrounding height field based on road elevation, fills foundation only when road is above original terrain, creating natural convex slopes that blend seamlessly with the landscape

### 2. Decoration System

- **Lamp System**: Redstone lamps with automatic day/night control
- **Signpost System**: Distance markers and directional signs
- **Roadside Structure Decorations**: Randomly generates benches, campfires and other decorative structures along roads

### 3. Configuration Options

- **Performance Optimization**: Multi-threaded async generation with concurrency control; height and terrain caching to reduce redundant calculations
- **Multiple Network Planning Algorithms**: KNN (sparsest) / Delaunay (densest) / RNG (balanced)
- **Multiple Pathfinding Algorithms**: A* / Bidirectional A* / Fluid Simulation
- **Road Block Customization**: Every road block can be changed with a datapack, see [Datapacks](#datapacks)

### 4. Visualization Tools

- **Visual Debugging**: Road network map; status colors (planned/generating/completed/failed); interactions (drag, zoom, right-click teleport); statistics for road count, length and status
- **Manual Link Mode**: Plan road networks according to your preferences

## Compatibility

- New versions (2.0.0+) completely abandon the old `/locate` command search mechanism, no longer blocking the game main thread
- Structure prediction, road network planning and pathfinding all run in dedicated thread pools; main thread only handles driving and result application

### Known Compatibility & Performance Issues

- This mod (2.0.6+) is compatible with Tectonic-V2 / Epic Terrain / Terralith, but **incompatible with Tectonic-V3**
- This mod relies on vanilla mechanics, so it's incompatible with mods that overhaul vanilla mechanics like TerraFirmaCraft: The Next Generation

**Incompatibility symptoms:**
- Extremely slow road generation
- Very slow or blank map data loading
- Map shows roads as generated but nothing appears when approaching

**Performance factors:**
- World terrain complexity
- Pathfinding step size and weight configuration
- Concurrent road generation count and thread pool size

## Usage

- **Auto Generation**: Roads automatically generate between structures after entering the world
- **Road Network Map**: Press **H** to open the debug map and view the road network
- **Configuration**: Cloth Config API settings screen (built-in since 2.0.2), accessible from the world creation screen or by pressing **H** in-game and clicking the top-right corner

## Datapacks

Every block the roads use comes from data files. The defaults are in `data/roadweaver/roadweaver/`. To change one, add a file with the same path in your datapack, or add new files under `data/<namespace>/roadweaver/`. `/reload` picks up changes, and only newly generated chunks use them.

The old presets in `config/roadweaver/presets` and the in-game preset editor are gone.

### Roads: `roadweaver/roads/<name>.json`

```json
{
  "type": "natural",
  "biomes": ["#mypack:sandy_roads", "minecraft:desert"],
  "priority": 10,
  "materials": ["minecraft:sandstone", "minecraft:smooth_sandstone"],
  "slabs": ["minecraft:sandstone_slab"]
}
```

- `type`: `natural` or `built`. Each road is randomly one or the other.
- `biomes`: biome IDs and `#tags`. Leave it out to make the file a fallback.
- `priority`: the highest number wins, default 0. On a tie, a biome ID beats a tag.
- `materials`: picked at random per block, so list one twice to make it more common. Blocks from missing mods are skipped.
- `slabs`: optional, used where the road changes height.
- `weight`: how often a built road without `biomes` is picked, default 1.

Natural roads change with the biome. Built roads without `biomes` are picked at random and stay the same the whole way. A built road with `biomes` takes over any road going through those biomes, unless a natural road there has the same or a higher priority. Then only the built roads use it.

### Wood: `roadweaver/woods/<name>.json`

Used for signs, lampposts and wooden supports. Takes `biomes` and `priority` like roads, and needs all five blocks: `planks`, `fence`, `hanging_sign`, `slab`, `trapdoor`.

### Everything else: `roadweaver/blocks/<name>.json`

Takes `biomes` and `priority` too. Only list what you want to change: `bridge_deck`, `bridge_pier`, `buoy_base`, `buoy_post`, `buoy_light`, `lamppost_base`, `lamppost_wall`, `lamppost_lamp`, `lamppost_top`, `lantern`, `lantern_support`, `embankment`, `stone_deck`, `stone_deck_slab`, `support_pillar`. Block states work, like `minecraft:daylight_detector[inverted=true]`.

Add `"disabled": true` to any of these files to turn it off.

### Tags

- Block tag `roadweaver:stone_roads`: roads made mostly of these get stone supports instead of wood.
- Block tag `roadweaver:roads_avoid`: roads and decorations are never placed on these.
- Biome tags `roadweaver:category/<name>`: which biomes count as `plains`, `forest`, `desert` and so on for roadside structures and roadside villages.

## Inspiration

Based on [Countered's Settlement Roads](https://modrinth.com/mod/countereds-settlement-roads), map inspired by [RoadArchitect](https://github.com/FranckRJ/RoadArchitect).

## Future Plans

- [ ] More roadside decorations?
- [x] Link multiple structure types
- [ ] Link biomes?
- [ ] More beautiful buildings?
- [ ] Road events?
- [x] Custom linking
- [ ] Main road system?
- [x] Slab transitions
- [x] Bezier curve smoothing

## Notes

- The more structures configured to locate when loading a world, the longer world creation takes, but the more complete the road network
- Roads cannot generate on already-loaded chunks, so don't approach road segments before they finish generating
