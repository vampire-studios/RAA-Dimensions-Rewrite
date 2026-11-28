# Changelog

## 0.2.0

**Start a new world with this version.** Generated blocks, biomes and dimensions have new names. Old worlds will load, but blocks from missing materials turn into similar vanilla blocks, and new chunks in old megastructure dimensions won't line up with the old ones.

### Requirements

- Minecraft 26.4-pre-1, Fabric API 0.167.1+26.4.
- Runtime Registry Extender 0.1-beta.12 or newer.

### Crash fixes

- Fixed a crash when creating a world, mostly after leaving another one.
- Fixed a crash when loading a world caused by the new `/geogenesis` command.
- Fixed "No value with id -1" disconnects after leaving a world and joining another.
- Leaving a world no longer leaves its generated dimensions behind for the next one.

### Bug fixes

- **Creative tab:** portal frames, keys and the Portal Locator no longer turn into empty slots after you leave a world.
- **Missing blocks:** blocks from materials a world no longer has turn into a similar vanilla block instead of air.
- **Seeds:** worlds created after opening the Data Packs or Experiments screen no longer all get the same dimensions.
- **Chest loot:** shrine and cartographer chests give keys with the right portal and stack size again.
- **Portal Locator:** it has its texture back.
- **Teleporting:** you no longer arrive half a block off, and each player has their own return spot in the Overworld.
- **Portal rituals:** plain grass no longer counts as a decorated border.

### Multiplayer

- Players on a dedicated server now see the generated blocks with their proper textures and names, and dimension names show up correctly.

### Portals and items

- **Portal Locator:** it has a 5-second cooldown.
- **Rituals:**
  - Pool rituals need at least half their edge decorated.
  - Extra keys stacked on a portal pop out when it lights.
- **Shrines:** breaking a shrine resets its dials.
- **Dimensional Keys:** they show a tooltip.
- **Arrival:** entering a dimension shows "Entered <dimension>" in chat, so it doesn't hide the hazard warning.
- **Less lag:** going into a dimension for the first time lags less.

### Megastructure dimensions

- **Zones:** each room is a single zone, so zones change at walls instead of mid-room. In many of these dimensions, each floor can be a different zone.
- **Rooms:** halls, atriums and ramp rooms are whole rooms, with no half-merged floors.
- **Ramps:**
  - Every third room is a ramp through all floors, so you can always get up and down.
  - Ramps line up with doorways at both ends.
  - Parking levels have extra ramps.
- **Facility rooms:** they're one floor tall.
- **Performance:** these dimensions generate faster.

### Names

- **No vanilla copies:** generated blocks never copy a vanilla name like Oak Planks or Basalt, and stone is never called Sulfur or Cinnabar.
- **Materials:** stone and wood names match the block's colour and sound more natural ("Veined Marble", "Weeping Willow"). There are many more of them.
- **Biomes:**
  - Building-style biomes read like parts of a building ("Flooded Car Park").
  - No more doubled-up names like "Sulfurous Sulfur Pits".
- **Dimensions:**
  - Fewer made-up words that are hard to read.
  - Each world type has its own vocabulary.
  - Megastructures get names like "Level 14 - Server Vaults".
  - Some dimensions are named after their lost civilization.
- **Variety:** far more names overall, for biomes, dimensions and civilizations.

### New blocks and crafting

- **Axe stripping:** generated logs and wood can be stripped.
- **Saplings:** they grow in two stages.
- **Stone crafting:**
  - Each stone has a polished → bricks → tiles crafting chain.
  - Each stone has 25 stonecutter recipes.
  - Each stone works for stone tools and furnaces.
- **Fuel:** generated wood burns in furnaces.
- **Composting:** generated leaves and saplings can be composted.

### New world generation

- **Hot springs:** steaming pools over magma.
- **Hanging vines and roots:** they drape from overhangs and cave ceilings.
- **Desert oases:** with palm trees.
- **Fossils:** giant spines and ribcages on dry seabeds, salt flats and ocean floors.
- **Ice arches:** in glacial and alpine biomes.
- **New ores:** dimensions can generate emerald, quartz and rare ancient debris in their own stones.
- **Mineral wealth:** some dimensions have one, such as Gilded Crust or Emerald Lode, noted in their lore book.

### Hazards and boons

- **New hazards:**
  - **Thin Air:** wear a helmet, have water breathing or stay sheltered.
  - **Pressure:** have water breathing or conduit power.
  - **Spore Blight:** wear a helmet, have regeneration or stay sheltered.
- **New boons:**
  - **Vitality:** regeneration when hurt, and resistance.
  - **Aetherial:** higher jumps and slow falling.
  - **Tidal Grace:** water breathing and faster swimming.
  - **Crystal Clarity:** faster mining and night vision.
- **Supply caches:** they contain items that help against the dimension's hazard.

### Commands (operators only)

- **`/geogenesis list`:** lists every generated dimension.
- **`/geogenesis info`:** shows details about the dimension you're in.
- **`/geogenesis tp <number>`:** takes you to a dimension.

### Performance

- **World loading:** loading a world is much faster, with no more stall of over a minute.
- **Server start:** servers start faster.

### Config

- **`high_gravity_enabled`:** turns high-gravity dimensions on or off, separately from low gravity.
- **`boons_enabled` and `boon_chance`:** control dimension boons.
- **Broken config file:** it's no longer overwritten, so you can fix it.
