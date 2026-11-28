package net.vampirestudios.geogenesis_dimensions;

import java.util.List;
import java.util.Locale;
import java.util.Random;
import java.util.Set;

/**
 * Seed-based naming helper for biomes and dimensions.
 *
 * - Biome names depend on BiomeKind + temperature/humidity.
 * - Dimension names depend on TerrainShape + TerrainTraits + BiomeTheme.
 *
 * Theme semantics are inferred from the theme's biome kinds rather than from
 * theme id substrings, so renaming a theme does not change naming behavior.
 */
public final class SeedNameGenerator {

    private SeedNameGenerator() {}

    // ============================================================
    //  General helpers
    // ============================================================

    private static String pick(Random r, String[] arr) {
        return arr[r.nextInt(arr.length)];
    }

    // ============================================================
    //  Biome naming
    // ============================================================

    // Forest-style bases
    private static final String[] TEMPERATE_FOREST_BASES = {
            "Forest", "Oak Forest", "Mixed Forest", "Woodland", "Old Growth Forest", "Birchwood",
            "Oakwood", "Greenwood", "Leafy Woods", "Briar Forest", "Mosswood", "Fernwood",
            "Timberland", "Coppice", "Bramble Woods", "Deepwood", "Hazelwood", "Elmwood",
            "Alder Grove", "Shady Woods", "Heartwood", "Glade Woods"
    };

    private static final String[] BOREAL_FOREST_BASES = {
            "Taiga", "Spruce Forest", "Pine Forest", "Fir Forest", "Snowy Woods", "Boreal Woods",
            "Needlewood", "Cold Taiga", "Frostpine Forest", "Tamarack Woods", "Northwood", "Larch Forest",
            "Cedar Taiga", "Hemlock Woods", "Winterpine", "Snowbound Taiga", "Rimewood", "Evergreen Wilds",
            "Subarctic Woods", "Timberline Taiga"
    };

    private static final String[] TROPICAL_FOREST_BASES = {
            "Jungle", "Rainforest", "Canopy Jungle", "Vine Jungle", "Monsoon Forest", "Palm Grove",
            "Tropical Wilds", "Green Tangle", "Rainwood", "Orchid Jungle", "Bamboo Jungle", "Steamy Forest",
            "Cloud Forest", "Emerald Canopy", "Fern Jungle", "Banyan Grove", "High Canopy", "Mist Jungle",
            "Strangler Woods", "Kapok Forest"
    };

    private static final String[] AUTUMN_FOREST_BASES = {
            "Autumn Forest", "Redleaf Forest", "Goldleaf Woods", "Copperwood", "Falling Leaves",
            "Harvest Forest", "Maple Grove", "Russet Woods", "Amberleaf Forest", "October Woods",
            "Scarlet Timber", "Cider Grove", "Saffron Woods", "Ochre Forest", "Crispwood", "Bronze Canopy"
    };

    private static final String[] BLOSSOM_FOREST_BASES = {
            "Blossom Forest", "Cherry Grove", "Flowering Woods", "Petal Grove", "Pinkwood",
            "Spring Grove", "Blooming Forest", "Orchard Woods", "Roseleaf Grove", "Blossom Thicket",
            "Magnolia Woods", "Mayblossom Grove", "Dogwood Glade", "Whitepetal Woods", "Nectar Grove", "Applewood"
    };

    private static final String[] MEDITERRANEAN_FOREST_BASES = {
            "Forest", "Dry Woodland", "Olive Grove", "Cypress Woods", "Sunwood", "Scrub Forest",
            "Chaparral", "Laurel Woodland", "Stone Pine Woods", "Warm Grove",
            "Maquis", "Corkwood", "Cedar Hills", "Myrtle Woods", "Sunlit Scrub", "Juniper Woodland"
    };

    // Plains / grassland bases
    private static final String[] PLAINS_BASES = {
            "Plains", "Grassland", "Open Fields", "Prairie", "Windgrass Plains", "Pasture",
            "Rolling Fields", "Green Steppe", "Meadowplain", "Wide Grasslands",
            "Heartland", "Sunfields", "Barley Plains", "Breezelands", "Farmlands", "Flatlands"
    };

    private static final String[] PRAIRIE_BASES = {
            "Prairie", "Tallgrass Prairie", "Open Prairie", "Flower Prairie", "Wind Prairie",
            "Big Grass", "Rolling Prairie", "Golden Prairie", "Wild Prairie", "Grass Sea",
            "Amber Prairie", "Bison Plains", "Rustling Grass", "Sunlit Prairie", "Endless Grass", "Sweeping Prairie"
    };

    private static final String[] MEADOW_BASES = {
            "Meadow", "Wildflower Meadow", "Blooming Meadow", "Cloverfield", "Flowerfield",
            "Soft Meadow", "Bee Meadow", "Sunlit Meadow", "Herbfield", "Petal Plain",
            "Buttercup Fields", "Daisy Vale", "Pollen Glade", "Sweetgrass", "Honey Meadow", "Poppy Fields"
    };

    private static final String[] SAVANNA_BASES = {
            "Savanna", "Dry Grassland", "Acacia Savanna", "Sunplain", "Golden Grassland",
            "Scrubland", "Thorn Savanna", "Dry Steppe", "Baobab Plain", "Heatgrass",
            "Red Savanna", "Umbrella Plains", "Dusty Veldt", "Veldt", "Sunbaked Veldt", "Fevertree Plain"
    };

    private static final String[] STEPPE_BASES = {
            "Steppe", "Open Steppe", "Cold Steppe", "Wind Steppe", "Shortgrass Steppe",
            "Stone Steppe", "Dry Prairie", "Endless Steppe", "Greygrass", "High Steppe",
            "Sage Steppe", "Bleak Steppe", "Tussock Plains", "Vast Steppe", "Rangeland", "Nomad Steppe"
    };

    // Wetlands
    private static final String[] SWAMP_BASES = {
            "Swamp", "Wetlands", "Mire", "Low Marsh", "Boggy Woods", "Murkwater",
            "Sinking Swamp", "Willow Swamp", "Peatlands", "Reed Swamp",
            "Bayou", "Cypress Swamp", "Tangled Mire", "Backwater", "Slough", "Mossy Bayou"
    };

    private static final String[] MANGROVE_BASES = {
            "Mangrove Swamp", "Mangrove Wetlands", "Rooted Coast", "Mangrove Tangle",
            "Tidal Mangroves", "Redroot Swamp", "Brackish Mangroves", "Rootwater",
            "Stiltwood", "Estuary Mangroves", "Mudroot Flats", "Salty Mangroves", "Drowned Roots", "Tidewater Grove"
    };

    private static final String[] MARSH_BASES = {
            "Marsh", "Reed Marsh", "Rush Marsh", "Lowwater Marsh", "Sedge Marsh",
            "Mudflat Marsh", "Misty Marsh", "Frog Marsh", "Floodmarsh", "Reedbeds",
            "Cattail Marsh", "Saltmarsh", "Marshland", "Waterlogged Flats", "Heron Marsh", "Shallow Marsh"
    };

    private static final String[] BOG_BASES = {
            "Bog", "Peat Bog", "Moss Bog", "Sour Bog", "Blackwater Bog", "Quaking Bog",
            "Bogland", "Mire Bog", "Sphagnum Bog", "Sunken Bog",
            "Blanket Bog", "Kettle Bog", "Cranberry Bog", "Heather Bog", "Tarn Bog", "Rotting Peat"
    };

    private static final String[] FEN_BASES = {
            "Fen", "Wet Fen", "Reed Fen", "Sedge Fen", "Low Fen", "Spring Fen",
            "Misty Fen", "Peat Fen", "Clearwater Fen", "Moss Fen",
            "Fenland", "Alder Fen", "Willow Fen", "Rush Fen", "Seepage Fen", "Quiet Fen"
    };

    // Deserts
    private static final String[] DESERT_SANDY_BASES = {
            "Desert", "Sand Dunes", "Erg", "Dunefield", "Sand Sea", "Mirage Desert",
            "Sun Desert", "Golden Wastes", "Dry Basin", "Sandy Expanse",
            "Shifting Dunes", "Red Erg", "Glass Sands", "Sunburnt Dunes", "Singing Sands", "Windblown Desert"
    };

    private static final String[] DESERT_ROCKY_BASES = {
            "Rocky Desert", "Stony Desert", "Badlands", "Mesa Desert", "Gravel Wastes",
            "Canyon Desert", "Scrub Desert", "Stone Flats", "Dry Uplands", "Redrock Desert",
            "Butte Country", "Ochre Badlands", "Painted Mesa", "Reg Desert", "Arroyo Wastes", "Terracotta Flats"
    };

    private static final String[] SALT_FLATS_BASES = {
            "Salt Flats", "Salt Desert", "White Flats", "Brine Flats", "Dry Lakebed",
            "Alkali Flats", "Crystal Pan", "Salt Pan", "Bleached Flats", "Mineral Flats",
            "Playa", "Mirage Flats", "Salt Crust", "Chalk Pan", "Glare Flats", "Evaporite Basin"
    };

    private static final String[] DRY_SEABED_BASES = {
            "Dry Seabed", "Fossil Basin", "Sunken Floor", "Drained Trench", "Dead Reefs",
            "Chalk Seabed", "Old Ocean Floor", "Dusty Shallows", "Shell Flats", "Bleached Basin",
            "Coral Graveyard", "Silt Flats", "Dry Atoll", "Whalebone Basin", "Cracked Seabed", "Receded Floor"
    };

    // Mountains / highlands / tundra
    private static final String[] MOUNTAIN_BASES = {
            "Mountains", "Peaks", "Highlands", "Crags", "Ridges", "Massif", "Alpine Heights",
            "Stonehorns", "Cloud Peaks", "Mountain Range", "Sky Ridges", "Uplands",
            "Sierra", "Cordillera", "Snowcaps", "Eagle Peaks", "Spires", "High Pass",
            "Summit Ridge", "Jagged Alps"
    };

    private static final String[] HIGHLANDS_BASES = {
            "Highlands", "Uplands", "Heather Highlands", "Moorland Heights", "High Moors",
            "Rolling Uplands", "Windy Highlands", "Stone Highlands", "Cloudlands", "Rough Country",
            "Fells", "Braes", "Tor Country", "Bracken Moors", "Peat Highlands", "Windswept Heath"
    };

    private static final String[] STONY_PEAKS_BASES = {
            "Stony Peaks", "Rocky Peaks", "Needle Peaks", "Bare Peaks", "Granite Peaks",
            "Shattered Peaks", "Knife Ridges", "Stone Teeth", "Grey Summits", "Crag Peaks",
            "Scree Slopes", "Razor Ridges", "Slate Crags", "Iron Peaks", "Talus Peaks", "Flint Spires"
    };

    private static final String[] TUNDRA_BASES = {
            "Tundra", "Frozen Tundra", "Snowfields", "Ice Steppe", "Polar Wastes",
            "Cold Barrens", "Rime Plains", "Frost Flats", "Bleak Tundra", "Arctic Heath",
            "Permafrost Plains", "Lichen Tundra", "White Barrens", "Sleet Plains", "Windchill Flats", "Boreal Barrens"
    };

    private static final String[] VOLCANIC_MOUNTAIN_BASES = {
            "Volcanic Peaks", "Ashen Peaks", "Cinder Peaks", "Magma Highlands",
            "Basalt Peaks", "Smoking Mountains", "Caldera Peaks", "Firecrags", "Lava Ridges",
            "Scoria Peaks", "Obsidian Crags", "Fumarole Heights", "Pyre Summits", "Tephra Ridges", "Cinder Cones"
    };

    // Coasts / ocean / rivers
    private static final String[] COAST_BEACH_BASES = {
            "Beach", "Sandy Shore", "Shell Beach", "Tide Beach", "Warm Shore",
            "Driftwood Coast", "White Sands", "Pebble Beach", "Sunset Shore", "Foamstrand",
            "Shingle Beach", "Coral Strand", "Cove Beach", "Amber Sands", "Tidepool Shore", "Breaker Beach"
    };

    private static final String[] COAST_CLIFF_BASES = {
            "Cliffs", "Rocky Coast", "Sea Cliffs", "Wind Cliffs", "Breaker Cliffs",
            "Salt Cliffs", "Gull Cliffs", "Stone Coast", "Cliffshore", "Wavecut Coast",
            "Headlands", "Promontory", "Sea Stacks", "Crag Coast", "Chalk Cliffs", "Basalt Headland"
    };

    private static final String[] COAST_DUNES_BASES = {
            "Dunes", "Coastal Dunes", "Marram Dunes", "Salt Dunes", "Wind Dunes",
            "Shore Dunes", "Grass Dunes", "Sandspits", "Tide Dunes", "Rolling Dunes",
            "Barrier Dunes", "Seagrass Dunes", "Drift Dunes", "Blowout Dunes", "Beach Ridges", "Sandbar"
    };

    private static final String[] OCEAN_TEMPERATE_BASES = {
            "Ocean", "Open Ocean", "Cold Sea", "Grey Sea", "Deepwater", "Outer Sea",
            "Rolling Ocean", "Kelp Sea", "Wide Sea", "Storm Sea",
            "North Sea", "Swell Ocean", "Slate Sea", "Boreal Sea", "Foggy Reach", "Whitecap Sea"
    };

    private static final String[] OCEAN_TROPICAL_BASES = {
            "Warm Ocean", "Tropical Sea", "Coral Sea", "Lagoon Sea", "Reefwater",
            "Bluewater", "Clear Sea", "Pearl Sea", "Atoll Waters", "Sunlit Sea",
            "Turquoise Sea", "Azure Lagoon", "Emerald Shoals", "Tradewind Sea", "Crystal Atoll", "Barrier Reef"
    };

    private static final String[] OCEAN_FROZEN_BASES = {
            "Frozen Ocean", "Icy Sea", "Pack Ice", "Ice Floes", "Glacial Sea",
            "Frostwater", "Polar Sea", "Rime Ocean", "Coldwater", "White Sea",
            "Drift Ice", "Iceberg Sea", "Berg Waters", "Bitter Sea", "Arctic Drift", "Frozen Sound"
    };

    private static final String[] ABYSSAL_SEA_BASES = {
            "Abyssal Sea", "Midnight Trench", "Blackwater", "Hadal Deeps", "Brine Sea",
            "Sunken Gulf", "Dark Fathoms", "Lightless Sea", "Deep Trench", "Salt Abyss",
            "Benthic Basin", "Inkwater", "Crushing Deeps", "Thermal Trench", "Sunless Sea", "Abyssal Rift"
    };

    private static final String[] GLACIER_BASES = {
            "Glacier", "Ice Sheet", "Blue Glacier", "Crevasse Fields", "Glacial Shelf",
            "Frozen Valley", "Serac Fields", "Rime Glacier", "Icefield", "Glacial Basin",
            "Icefall", "Neve Plains", "Moraine Valley", "Crystalline Ice", "Glacial Tongue", "Blue Icefields"
    };

    private static final String[] LUNAR_REGOLITH_BASES = {
            "Lunar Mare", "Regolith Plains", "Crater Fields", "Dust Sea", "Ash Flats",
            "Moon Barrens", "Cinder Maria", "Quiet Craters", "Pale Regolith", "Impact Flats",
            "Rille Valley", "Basalt Maria", "Ejecta Plains", "Shadowed Craters", "Silent Mare", "Pumice Flats"
    };

    private static final String[] CLOUD_FIELDS_BASES = {
            "Cloud Sea", "Vapor Plains", "Mist Banks", "Cumulus Fields", "Stratus Flats",
            "High Clouds", "White Drift", "Sky Mist", "Cloud Shelf", "Fog Plains",
            "Billow Plains", "Anvil Clouds", "Cirrus Drift", "Silver Mist", "Updraft Sea", "Cloud Deck"
    };

    private static final String[] RIVER_BASES = {
            "River", "Slow River", "Brook", "Creek", "Stream", "Wide River",
            "Winding River", "Stony River", "Reed River", "Clearwater",
            "Fork River", "Rapids", "Meander", "Gorge River", "Glacial Stream", "Silt River"
    };

    private static final String[] LAKE_BASES = {
            "Lake", "Inland Lake", "Mirror Lake", "Reed Lake", "Deep Lake",
            "Highland Lake", "Stillwater", "Blue Lake", "Mere", "Pool",
            "Tarn", "Loch", "Basin Lake", "Kettle Lake", "Crater Lake", "Clearwater Mere"
    };

    // Caves
    private static final String[] LUSH_CAVES_BASES = {
            "Lush Caves", "Overgrown Caves", "Root Caves", "Moss Caves", "Glowroot Caves",
            "Fern Caverns", "Dripping Gardens", "Undergrove", "Verdant Caverns",
            "Vine Grottoes", "Hanging Moss Caves", "Spring Caverns", "Azalea Hollows", "Underjungle"
    };

    private static final String[] DRIPSTONE_CAVES_BASES = {
            "Dripstone Caves", "Stony Caverns", "Stalactite Caverns", "Limestone Caves",
            "Needle Caves", "Echoing Caves", "Wetstone Caverns", "Pillar Caverns",
            "Karst Caverns", "Speleothem Vaults", "Calcified Grottoes", "Travertine Caves", "Fang Caverns"
    };

    private static final String[] CRYSTAL_CAVES_BASES = {
            "Crystal Caves", "Geode Caverns", "Amethyst Caves", "Prism Caverns",
            "Glass Caverns", "Gem Caves", "Glittering Grottoes", "Facet Caves",
            "Quartz Vaults", "Refraction Caves", "Shard Grottoes", "Sparkling Hollows", "Opal Caverns"
    };

    private static final String[] DEEP_DARK_BASES = {
            "Deep Dark", "Ancient Depths", "Sculk Hollows", "Silent Depths", "Dark Hollows",
            "Buried Silence", "Echo Depths", "Blackstone Deeps",
            "Whispering Vaults", "Hushed Caverns", "Warden Depths", "Abyssal Caves", "Soundless Deeps"
    };

    private static final String[] FUNGAL_CAVES_BASES = {
            "Spore Caverns", "Mycelium Caves", "Fungal Hollows", "Toadstool Caverns",
            "Glowing Cap Grottoes", "Shroom Depths", "Cap Caverns", "Mycelial Vaults",
            "Puffball Caves", "Gill Caverns", "Moldering Grottoes", "Bioluminescent Caves", "Hyphae Tunnels"
    };

    // Fantasy-ish
    private static final String[] GLOWING_FOREST_BASES = {
            "Glowing Forest", "Luminous Grove", "Lantern Woods", "Glimmerwood",
            "Moonlit Grove", "Starleaf Forest", "Glowbloom Woods", "Radiant Thicket",
            "Firefly Woods", "Shimmering Glade", "Phosphor Forest", "Dawnleaf Woods", "Wispwood", "Aether Grove"
    };

    private static final String[] SHADOW_FOREST_BASES = {
            "Shadow Woods", "Duskwood", "Gloom Forest", "Twilight Thicket", "Nightwood",
            "Dark Timber", "Whispering Woods", "Veiled Forest", "Moonless Woods",
            "Umbral Forest", "Blackbough Woods", "Ravenwood", "Cinderbark Woods", "Hushwood", "Shade Timber"
    };

    private static final String[] FUNGAL_FOREST_BASES = {
            "Fungal Forest", "Giant Mushroom Forest", "Mushroom Woods", "Sporewood",
            "Mycelium Forest", "Cap Forest", "Toadstool Grove", "Fungus Thicket",
            "Parasol Woods", "Morel Glade", "Redcap Forest", "Bolete Woods", "Spore Canopy", "Mycelial Wilds"
    };

    private static final String[] GEODE_GARDEN_BASES = {
            "Geode Garden", "Crystal Garden", "Amethyst Garden", "Prism Garden",
            "Quartz Garden", "Facet Grove", "Gem Bloom", "Glass Garden",
            "Spire Garden", "Luster Fields", "Beryl Glade", "Crystalline Meadow", "Shard Orchard"
    };

    // Sky / void / end-ish
    private static final String[] VOID_MEADOW_BASES = {
            "Void Meadows", "Quiet Isles", "Silent Meadows", "Hollow Isles",
            "Starless Fields", "Empty Greens", "Null Meadows", "Still Isles",
            "Drift Fields", "Pale Aeries", "Astral Glades", "Unmoored Plains", "Hush Isles", "Liminal Meadows"
    };

    private static final String[] END_ISLANDS_BASES = {
            "End Islands", "Outer Islands", "Chorus Isles", "Far Islands",
            "Ender Drifts", "Remote Isles", "Outer Rim", "Chorus Barrens",
            "Purpur Isles", "Void Archipelagos", "Shattered End", "Violet Atolls", "Ender Reach", "Starless Isles"
    };

    private static final String[] OBSIDIAN_FIELDS_BASES = {
            "Obsidian Fields", "Glass Plains", "Blackstone Flats", "Volcanic Glass",
            "Shard Barrens", "Pitch Fields", "Dark Glass Flats", "Obsidian Wastes",
            "Razor Flats", "Vitreous Barrens", "Mirror Shards", "Jet Plains", "Blackglass Fields"
    };

    // Built-world zones
    private static final String[] HALLS_BASES = {
            "Halls", "Corridors", "Annex", "East Wing", "Back Offices",
            "Empty Floors", "Carpeted Halls", "Waiting Rooms",
            "Cubicle Maze", "Break Rooms", "Conference Wing", "Fluorescent Halls", "Reception Floor", "Partition Maze"
    };

    private static final String[] POOLROOMS_BASES = {
            "Poolrooms", "Tiled Baths", "Still Pools", "Bathhouse",
            "Shallow Halls", "Pool Halls", "Wading Rooms", "Tiled Basins",
            "Chlorine Halls", "Aquatics Wing", "Sunken Baths", "Drainage Pools", "Steam Baths", "Porcelain Pools"
    };

    private static final String[] LIGHTS_OUT_BASES = {
            "Unlit Halls", "Blackout Wing", "Dark Floors", "Dim Corridors",
            "Lightless Annex", "Shadowed Halls", "Dead Lights", "Night Wing",
            "Powerless Sector", "Emergency Wing", "Fusebox Halls", "Pitch Corridors", "Breaker Floor"
    };

    private static final String[] PARKING_BASES = {
            "Parking Decks", "Garage Levels", "Concrete Decks", "Lower Lots",
            "Empty Lots", "Ramp Levels", "Car Park", "Basement Decks",
            "Pillar Lots", "Spiral Ramps", "Sub-Basement Park", "Loading Bays", "Toll Decks"
    };

    private static final String[] PIPE_WORKS_BASES = {
            "Pipe Works", "Boiler Rooms", "Steam Tunnels", "Service Ducts",
            "Maintenance Level", "Pump Halls", "Plant Rooms", "Valve Halls",
            "Conduit Tunnels", "Turbine Wing", "Chiller Rooms", "Utility Corridor", "Pressure Vaults"
    };

    private static final String[] SERVER_VAULTS_BASES = {
            "Server Vaults", "Data Core", "Mainframe Wing", "Rack Halls",
            "Cold Aisles", "Relay Decks", "Terminal Annex", "Tape Vaults",
            "Switchboard Hall", "Fiber Tunnels", "Cooling Floor", "Backup Vaults", "Patchbay Wing"
    };

    private static final String[] ATRIUM_MALL_BASES = {
            "Dead Mall", "Atrium Concourse", "Silent Arcade", "Empty Plaza",
            "Promenade Level", "Glass Concourse", "Storefront Wing", "Mezzanine Halls",
            "Food Court", "Escalator Atrium", "Shutter Gallery", "Skylight Mall", "Anchor Store"
    };

    private static final String[] ARCHIVE_STACKS_BASES = {
            "Archive Stacks", "Endless Library", "Catalogue Halls", "Reading Wing",
            "Index Vaults", "Dusty Stacks", "Folio Annex", "Silent Stacks",
            "Microfilm Wing", "Ledger Vaults", "Reference Hall", "Binding Room", "Record Stacks"
    };

    private static final String[] LIMINAL_HOTEL_BASES = {
            "Grand Hotel", "Endless Suites", "Velvet Corridors", "Crimson Halls",
            "Lobby Wing", "Guest Floors", "Bellhop Annex", "Vintage Suites",
            "Ballroom Level", "Mezzanine Suites", "Penthouse Wing", "Banquet Halls", "Service Stairs"
    };

    // Infernal
    private static final String[] INFERNAL_WASTES_BASES = {
            "Wastes", "Ashen Wastes", "Cinder Wastes", "Burning Barrens", "Scorched Flats",
            "Smoke Wastes", "Charlands", "Infernal Barrens", "Ember Wastes",
            "Slag Fields", "Pyre Plains", "Soot Barrens", "Smoldering Flats", "Blister Wastes"
    };

    private static final String[] INFERNAL_BASALT_BASES = {
            "Basalt Fields", "Basalt Depths", "Blackstone Fields", "Column Fields",
            "Basalt Maze", "Lava Columns", "Cinder Columns", "Foundry Flats",
            "Hexstone Flats", "Obsidian Delta", "Magma Causeway", "Igneous Pillars", "Ash Columns"
    };

    private static final String[] INFERNAL_BRIMSTONE_BASES = {
            "Brimstone Flats", "Brimstone Barrens", "Sulfur Pits", "Fume Flats",
            "Caustic Wastes", "Yellow Barrens", "Smoke Flats", "Bitter Flats",
            "Acid Pools", "Fumarole Flats", "Vent Fields", "Choking Barrens", "Scald Pits"
    };

    private static final String[] LAND_VARIANTS = {
            "Hills", "Plateau", "Slopes", "Lowlands", "Highlands", "Bluffs",
            "Basin", "Ridge", "Valley", "Uplands", "Terraces", "Fields",
            "Glades", "Downs", "Hollows", "Benches", "Knolls", "Steps"
    };

    private static final String[] WATER_VARIANTS = {
            "Reach", "Shelf", "Basin", "Trench", "Shoals", "Banks", "Delta", "Deeps",
            "Sound", "Strait", "Bay", "Cove", "Bight", "Channel"
    };

    private static final String[] CAVE_VARIANTS = {
            "Depths", "Hollows", "Vaults", "Grottoes", "Chambers", "Underways",
            "Galleries", "Tunnels", "Sinks", "Catacombs"
    };

    private static final String[] EXOTIC_VARIANTS = {
            "Reach", "Expanse", "Fringe", "Heart", "Rim", "Verge",
            "Drift", "Margin", "Crown", "Threshold"
    };

    /**
     * Built-world zones are named like parts of a building ("Lower Pool Halls",
     * "Flooded Car Park"), not like landscapes: no sky/void flavor words and no
     * landform suffixes ("Silent Endless Suites Crown").
     */
    private static final String[] BUILT_ZONE_PREFIXES = {
            "Lower", "Upper", "East", "West", "North", "South", "Inner", "Outer", "Old",
            "Abandoned", "Flooded", "Flickering", "Humming", "Damp", "Yellowed", "Forgotten",
            "Auxiliary", "Sub", "Sealed", "Restricted", "Unmarked", "Vacant", "Back", "Central",
            "Emergency", "Decommissioned", "Service", "Overflow"
    };

    /**
     * Main biome name API.
     */
    public static String biomeName(
            Random random,
            BiomeKind kind,
            float temperature,
            float humidity,
            boolean variant
    ) {
        String base = biomeBase(kind, random);
        if (kind.builtZone()) {
            String prefix = random.nextFloat() < 0.6f ? pick(random, BUILT_ZONE_PREFIXES) : "";
            return dedupeAdjacentWords(combinePrefix(prefix, base));
        }
        // A landform suffix only reads well after a single, singular word: "Forest Hills",
        // "Tundra Valley", but not "Mixed Forest Plateau", "Plains Fields" or "Peaks Ridge".
        if (variant && isSingleSingularWord(base) && random.nextFloat() < 0.35f) {
            base += " " + variantSuffix(random, kind);
        }
        return dedupeAdjacentWords(combinePrefix(climatePrefix(kind, temperature, humidity, random), base));
    }

    private static boolean isSingleSingularWord(String base) {
        if (base.contains(" ") || base.contains("-")) {
            return false;
        }
        String lower = base.toLowerCase(Locale.ROOT);
        return !lower.endsWith("s") || lower.endsWith("ss");
    }

    private static String variantSuffix(Random random, BiomeKind kind) {
        String[] suffixes = switch (kind.category()) {
            case OCEAN, FRESHWATER, COAST -> WATER_VARIANTS;
            case CAVE -> CAVE_VARIANTS;
            case EXOTIC, VOLCANIC -> EXOTIC_VARIANTS;
            default -> LAND_VARIANTS;
        };
        return pick(random, suffixes);
    }

    /**
     * Semantic word families whose members sound redundant when stacked together
     * ("Frozen Cold Taiga", "Scorched Burning Barrens", "Dry Parched Desert").
     */
    private static final List<Set<String>> SEMANTIC_GROUPS = List.of(
            Set.of("frozen", "cold", "snowy", "rime", "frosted", "glacial", "winter", "icy", "polar", "arctic", "ice", "icebound", "snowblind", "hoarfrost"),
            Set.of("scorched", "burning", "blazing", "charred", "cinder", "cindered", "ashen", "ash", "ember", "emberlit", "fire", "infernal", "smoldering", "sweltering"),
            Set.of("dry", "parched", "arid", "sun-burned", "sun-scoured", "bleached", "dusty", "desert"),
            Set.of("wet", "rainy", "damp", "misty", "mist", "flooded", "boggy", "sinking"),
            Set.of("dark", "shadow", "shadowed", "dusk", "night", "gloom", "moonless", "black", "lightless", "unlit"),
            Set.of("luminous", "glowing", "glimmering", "radiant", "lucent", "bright"),
            Set.of("deep", "subterranean", "buried", "underground", "abyssal", "hadal", "bottomless"),
            Set.of("silent", "quiet", "still", "hush", "soundless")
    );

    /**
     * Puts {@code prefix} in front of {@code base}, unless the base already says it: the
     * same word, a word with the same root ("Sulfurous Sulfur Pits", "Frosted Frost Flats"),
     * or a synonym in the same semantic group ("Frozen Cold Taiga", "Scorched Burning Barrens").
     */
    private static String combinePrefix(String prefix, String base) {
        if (prefix == null || prefix.isBlank()) return base;

        String normalizedPrefix = prefix.toLowerCase(Locale.ROOT);
        for (String word : base.toLowerCase(Locale.ROOT).split("[ -]")) {
            if (word.equals(normalizedPrefix)
                    || sharesRoot(normalizedPrefix, word)
                    || sharesSemanticGroup(normalizedPrefix, word)) {
                return base;
            }
        }
        return prefix + " " + base;
    }

    private static boolean sharesSemanticGroup(String a, String b) {
        for (Set<String> group : SEMANTIC_GROUPS) {
            if (group.contains(a) && group.contains(b)) {
                return true;
            }
        }
        return false;
    }

    private static boolean sharesRoot(String a, String b) {
        int stem = Math.min(4, Math.min(a.length(), b.length()));
        return stem >= 3 && a.regionMatches(0, b, 0, stem);
    }

    private static String biomeBase(BiomeKind kind, Random r) {
        return switch (kind) {
            case TEMPERATE_FOREST -> pick(r, TEMPERATE_FOREST_BASES);
            case BOREAL_FOREST -> pick(r, BOREAL_FOREST_BASES);
            case RAINFOREST -> pick(r, TROPICAL_FOREST_BASES);
            case DRY_FOREST -> pick(r, MEDITERRANEAN_FOREST_BASES);
            case AUTUMN_FOREST -> pick(r, AUTUMN_FOREST_BASES);
            case BLOSSOM_FOREST -> pick(r, BLOSSOM_FOREST_BASES);
            case MANGROVE_FOREST, FLOODED_FOREST -> pick(r, MANGROVE_BASES);
            case SHADOW_FOREST -> pick(r, SHADOW_FOREST_BASES);
            case LUMINOUS_FOREST -> pick(r, GLOWING_FOREST_BASES);
            case FUNGAL_FOREST -> pick(r, FUNGAL_FOREST_BASES);

            case PLAINS -> pick(r, PLAINS_BASES);
            case MEADOW, ALPINE_MEADOW -> pick(r, MEADOW_BASES);
            case HEATH -> pick(r, HIGHLANDS_BASES);
            case PRAIRIE -> pick(r, PRAIRIE_BASES);
            case SAVANNA -> pick(r, SAVANNA_BASES);
            case STEPPE -> pick(r, STEPPE_BASES);
            case TUNDRA -> pick(r, TUNDRA_BASES);

            case SWAMP -> pick(r, SWAMP_BASES);
            case MARSH -> pick(r, MARSH_BASES);
            case BOG -> pick(r, BOG_BASES);
            case FEN -> pick(r, FEN_BASES);

            case SAND_DESERT -> pick(r, DESERT_SANDY_BASES);
            case DUNE_COAST -> pick(r, COAST_DUNES_BASES);
            case ROCK_DESERT, BADLANDS -> pick(r, DESERT_ROCKY_BASES);
            case SALT_FLATS -> pick(r, SALT_FLATS_BASES);
            case ASH_BARRENS -> pick(r, INFERNAL_WASTES_BASES);
            case GLASS_FIELDS -> pick(r, GEODE_GARDEN_BASES);

            case STONY_BARRENS -> pick(r, STONY_PEAKS_BASES);
            case ALPINE -> pick(r, MOUNTAIN_BASES);
            case VOLCANIC_HIGHLANDS -> pick(r, VOLCANIC_MOUNTAIN_BASES);

            case BEACH -> pick(r, COAST_BEACH_BASES);
            case ROCKY_COAST -> pick(r, COAST_CLIFF_BASES);
            case RIVER -> pick(r, RIVER_BASES);
            case LAKE -> pick(r, LAKE_BASES);

            case TEMPERATE_OCEAN, DEEP_OCEAN, KELP_SEA -> pick(r, OCEAN_TEMPERATE_BASES);
            case TROPICAL_OCEAN, REEF -> pick(r, OCEAN_TROPICAL_BASES);
            case FROZEN_OCEAN -> pick(r, OCEAN_FROZEN_BASES);
            case BRINE_SEA, ABYSSAL_SEA -> pick(r, ABYSSAL_SEA_BASES);

            case LUSH_CAVES, ROOT_CAVES -> pick(r, LUSH_CAVES_BASES);
            case DRIPSTONE_CAVES -> pick(r, DRIPSTONE_CAVES_BASES);
            case CRYSTAL_CAVES -> pick(r, CRYSTAL_CAVES_BASES);
            case GEODE_GARDEN -> pick(r, GEODE_GARDEN_BASES);
            case FUNGAL_CAVES -> pick(r, FUNGAL_CAVES_BASES);
            case SHADOW_CAVES -> pick(r, DEEP_DARK_BASES);

            case BASALT_FIELDS, LAVA_DELTAS -> pick(r, INFERNAL_BASALT_BASES);
            case BRIMSTONE_BARRENS -> pick(r, INFERNAL_BRIMSTONE_BASES);
            case EMBER_WASTES -> pick(r, INFERNAL_WASTES_BASES);

            case ASTRAL_MEADOW -> pick(r, VOID_MEADOW_BASES);
            case CHORUS_WASTES -> pick(r, END_ISLANDS_BASES);
            case VOID_WASTES -> pick(r, VOID_MEADOW_BASES);
            case OBSIDIAN_FIELDS -> pick(r, OBSIDIAN_FIELDS_BASES);
            case CRYSTAL_GARDEN -> pick(r, GEODE_GARDEN_BASES);

            case GLACIER -> pick(r, GLACIER_BASES);
            case DRY_SEABED -> pick(r, DRY_SEABED_BASES);
            case LUNAR_REGOLITH -> pick(r, LUNAR_REGOLITH_BASES);
            case CLOUD_FIELDS -> pick(r, CLOUD_FIELDS_BASES);
            case LIMINAL_HALLS -> pick(r, HALLS_BASES);
            case POOLROOMS -> pick(r, POOLROOMS_BASES);
            case LIGHTS_OUT -> pick(r, LIGHTS_OUT_BASES);
            case PARKING_LEVEL -> pick(r, PARKING_BASES);
            case PIPE_WORKS -> pick(r, PIPE_WORKS_BASES);
            case SERVER_VAULTS -> pick(r, SERVER_VAULTS_BASES);
            case ATRIUM_MALL -> pick(r, ATRIUM_MALL_BASES);
            case ARCHIVE_STACKS -> pick(r, ARCHIVE_STACKS_BASES);
            case LIMINAL_HOTEL -> pick(r, LIMINAL_HOTEL_BASES);
        };
    }

    private static String climatePrefix(BiomeKind kind,
                                        float temp,
                                        float humidity,
                                        Random r) {

        if (kind.category() == BiomeKind.Category.EXOTIC) {
            String[] exotic = {"Starward", "Hollow", "Prismatic", "Silent", "Far", "Outer", "Drifting", "Lucent",
                    "Astral", "Liminal", "Pale", "Veiled", "Shattered", "Ethereal"};
            return r.nextFloat() < 0.75f ? pick(r, exotic) : "";
        }

        if (kind.category() == BiomeKind.Category.VOLCANIC) {
            String[] volcanic = {"Scorched", "Ashen", "Basalt", "Cindered", "Blazing", "Charred", "Sulfurous", "Emberlit",
                    "Smoldering", "Volcanic", "Molten", "Slag", "Pyroclastic", "Searing"};
            return pick(r, volcanic);
        }

        if (kind.category() == BiomeKind.Category.CAVE) {
            String[] cave = {"Deep", "Hollow", "Echoing", "Buried", "Rooted", "Subterranean", "Shadowed", "Glittering",
                    "Sunken", "Dripping", "Vaulted", "Crystalline", "Fathomless", "Ancient"};
            return r.nextFloat() < 0.65f ? pick(r, cave) : "";
        }

        if (kind.category() == BiomeKind.Category.OCEAN || kind.category() == BiomeKind.Category.FRESHWATER || kind.category() == BiomeKind.Category.COAST) {
            String[] water = {"Tidal", "Misty", "Salt", "Windwashed", "Blue", "Reedy", "Foaming", "Stormy",
                    "Brackish", "Clear", "Calm", "Sunlit", "Swell", "Drift"};
            return r.nextFloat() < 0.45f ? pick(r, water) : "";
        }

        if (kind.visualResponse() == BiomeKind.VisualResponse.EXOTIC || kind.visualResponse() == BiomeKind.VisualResponse.DARK) {
            String[] magic = {"Luminous", "Moonlit", "Dusk", "Strange", "Pale", "Whispering", "Glimmering", "Veiled",
                    "Twilit", "Dreaming", "Fae", "Starlit", "Misty", "Umbral"};
            return r.nextFloat() < 0.55f ? pick(r, magic) : "";
        }

        if (temp <= 0.15f || kind.temperature() == BiomeKind.Temperature.FROZEN) {
            String[] cold = {"Frozen", "Snowy", "Cold", "Rime", "Frosted", "Glacial", "Pale", "Winter",
                    "Bitter", "Hoarfrost", "Icebound", "Bleak", "Polar", "Frostbitten"};
            return r.nextFloat() < 0.55f ? pick(r, cold) : "";
        }
        if (temp >= 1.25f || kind.moisture() == BiomeKind.Moisture.PARCHED) {
            String[] hot = {"Sun-Burned", "Dry", "Parched", "Scorched", "Golden", "Dusty", "Bleached", "Red",
                    "Arid", "Ochre", "Sunbaked", "Crackling", "Blistered", "Wind-Scoured"};
            return r.nextFloat() < 0.55f ? pick(r, hot) : "";
        }
        if (humidity >= 0.85f) {
            String[] wet = {"Rainy", "Misty", "Wet", "Verdant", "Lush", "Mossy", "Damp", "Green",
                    "Dewy", "Sodden", "Steaming", "Overgrown", "Fernlit", "Cloud-Drenched"};
            return r.nextFloat() < 0.45f ? pick(r, wet) : "";
        }
        return "";
    }

    // ============================================================
    //  Dimension naming
    // ============================================================

    private record DimensionLexicon(
            String[] properFragments,
            String[] epithets,
            String[] places,
            String[] relics,
            String[] titleNouns
    ) {}

    /*
     * Coined place names are always one of these prefixes plus one of the suffixes below
     * ("Vaeldor", "Calmere", "Thamgard"), joined by joinName. The old Latin-prefix coiner
     * ("Circumex", "Sodokary") made too many unpronounceable names.
     */
    private static final String[] DIM_ANCIENT_PREFIXES = {
            "Ael", "Ar", "Ash", "Cal", "Cor", "Dun", "Eld", "Fay", "Hal", "Ith",
            "Kar", "Lor", "Mor", "Nim", "Or", "Qir", "Ral", "Sol", "Tham", "Vael",
            "Aer", "Aun", "Bel", "Caer", "Dal", "Eir", "El", "Fen", "Gor", "Ior",
            "Kael", "Lun", "Maer", "Nael", "Oryn", "Pyr", "Quen", "Ryn", "Sael", "Tor",
            "Ul", "Vyr", "Wyn", "Yl", "Zan",
            "Al", "Bran", "Cael", "Dor", "Ess", "Gal", "Har", "Isen", "Kel", "Lyr",
            "Mal", "Nor", "Rhov", "Sil", "Tal", "Val", "Wen", "Zer",
            "Aen", "Arv", "Bael", "Bryn", "Cairn", "Ceth", "Dael", "Drak", "Eldr", "Eryn",
            "Fael", "Forn", "Gael", "Grom", "Hael", "Ilm", "Isk", "Jor", "Kald", "Keth",
            "Khor", "Laer", "Lom", "Marn", "Myr", "Neth", "Nyr", "Olm", "Orv", "Pael",
            "Rhaen", "Rhon", "Sarn", "Syr", "Tael", "Tarn", "Thal", "Thorn", "Ulv", "Uryn",
            "Varn", "Vel", "Vorn", "Wyr", "Yrn", "Zael", "Zor"
    };

    private static final String[] DIM_ANCIENT_SUFFIXES = {
            "ador", "ara", "ath", "avar", "drim", "dros", "ea", "eth", "heim", "ion",
            "mere", "mor", "ora", "os", "ovar", "ryn", "thar", "um", "uun", "vale",
            "ael", "anor", "aris", "dell", "dor", "dun", "fall", "gard", "hollow",
            "isle", "lyn", "mar", "mir", "neth", "orim", "reach", "seth", "thorn",
            "tir", "vane", "ward", "wyn",
            "alor", "amar", "and", "aril", "as", "bar", "bel", "bor", "brook", "crest",
            "dain", "dal", "dorn", "en", "eron", "far", "fell", "firth", "ford", "gale",
            "glen", "haven", "hold", "holm", "il", "inor", "ir", "is", "keth", "land",
            "lor", "mark", "mont", "nor", "on", "or", "oria", "ost", "rel", "ridge",
            "ril", "shade", "shire", "spire", "stead", "thal", "tor", "ul", "var", "watch", "well"
    };

    private static final String[] DIM_NUMBER_WORDS = {
            "Seven", "Nine", "Thirteen", "Forty", "Hundred", "First", "Last", "Twin", "Broken", "Hidden",
            "Three", "Five", "Eleven", "Seventeen", "Thirty", "Seventy", "Elder", "Final", "Forgotten",
            "Lost", "Middle", "Second", "Secret", "Sleeping", "Third",
            "Two", "Four", "Six", "Eight", "Twelve", "Twenty", "Thousand", "Fourth", "Fifth",
            "Ninth", "Shattered", "Sunken", "Silent", "Waking"
    };

    private static final String[] DIM_COMMON_PROPER_FRAGMENTS = {
            "Amber", "Ash", "Bell", "Briar", "Cairn", "Dawn", "Deep", "Elder", "Fallow", "Glass",
            "Hearth", "Lantern", "Moss", "Moon", "Pale", "Rain", "Root", "Silver", "Star", "Stone",
            "Thorn", "Veil", "Wind", "Winter",
            "Barrow", "Bramble", "Cedar", "Cloud", "Copper", "Crow", "Dusk", "Ember", "Frost",
            "Gale", "Gold", "Iron", "Mist", "Night", "Ochre", "Opal", "Raven", "Salt",
            "Shade", "Slate", "Snow", "Storm", "Sun", "Tide", "Willow"
    };

    private static final String[] DIM_COMMON_EPITHETS = {
            "Ancient", "Bright", "Broken", "Dreaming", "Echoing", "Elder", "Far", "Forgotten",
            "Hidden", "Hollow", "Last", "Lost", "Moonlit", "Old", "Rainworn", "Rootbound",
            "Secret", "Silent", "Sleeping", "Stormbound", "Twilit", "Veiled", "Wild", "Windworn",
            "Ashen", "Drifting", "Distant", "Drowned", "Fading", "Forsaken", "Gilded", "Looming",
            "Mistbound", "Nameless", "Shattered", "Starlit", "Sunken", "Uncharted", "Wandering", "Weathered"
    };

    private static final String[] DIM_COMMON_PLACES = {
            "Basin", "Border", "Crown", "Dales", "Dominion", "Edge", "Fold", "Frontier", "Gate",
            "Hearth", "Hollows", "Marches", "Reach", "Ridges", "Rise", "Road", "Shelf", "Spine",
            "Terrace", "Vale", "Vault", "Ward", "Wilds", "Wold",
            "Arch", "Barrens", "Causeway", "Citadel", "Cradle", "Crossing", "Expanse", "Fens",
            "Glades", "Haven", "Heights", "Hold", "Keep", "Moor", "Pass", "Sanctuary", "Shire", "Verge"
    };

    private static final String[] DIM_COMMON_RELICS = {
            "Anchor", "Bell", "Bridge", "Cairn", "Compass", "Crown", "Door", "Flame", "Gate",
            "Heart", "Horn", "Key", "Lantern", "Mask", "Mirror", "Needle", "Pillar", "Reliquary",
            "Road", "Root", "Seal", "Spire", "Stone", "Throne",
            "Altar", "Arch", "Beacon", "Blade", "Chalice", "Clock", "Dial", "Harp",
            "Idol", "Loom", "Monolith", "Oar", "Pendulum", "Ring", "Scepter", "Sigil", "Tower", "Wheel"
    };

    private static final String[] DIM_COMMON_TITLE_NOUNS = {
            "Beyond", "Country", "Domain", "Dream", "Expanse", "Frontier", "Gardens", "Kingdom",
            "Lands", "Lowlands", "Marches", "Province", "Realm", "Reach", "Refuge", "Rise",
            "Territory", "Threshold", "Vale", "Wilds", "World", "Wreath",
            "Barony", "Commonwealth", "Cradle", "Dominion", "Empire", "Exile", "Fief", "Haven",
            "Hinterland", "Horizon", "Marchlands", "Outlands", "Protectorate", "Sanctum", "Vistas", "Wastes"
    };

    private static final DimensionLexicon OVERWORLD_LEXICON = new DimensionLexicon(
            new String[] {"Green", "Moss", "Briar", "Oak", "River", "Hearth", "Amber", "Fern", "Clover", "Meadow", "Rowan", "Willow"},
            new String[] {"Mild", "Old", "Verdant", "Hollow", "Rainlit", "Rootbound", "Far", "Sunwarmed", "Breezy", "Rolling", "Quiet", "Tilled"},
            new String[] {"Marches", "Reach", "Weald", "Fold", "Vale", "Country", "Wilds", "Dominion", "Shire", "Glades", "Downs", "Heartland"},
            new String[] {"Crown", "Lantern", "Root", "Gate", "Stone", "Road", "Well", "Throne", "Mill", "Bridge", "Hearth", "Bell"},
            new String[] {"Gardens", "Frontier", "Provinces", "Lowlands", "Green", "Fields", "Heartlands", "Pastures", "Wealds", "Valleys"}
    );

    private static final DimensionLexicon TROPICAL_LEXICON = new DimensionLexicon(
            new String[] {"Jade", "Orchid", "Monsoon", "Emerald", "Canopy", "Parrot", "Vine", "Rain", "Bamboo", "Lotus", "Fern", "Mango"},
            new String[] {"Humid", "Blooming", "Canopied", "Thunderous", "Fevergreen", "Flower-Choked", "Drowned", "Lush", "Steaming", "Monsoon-Fed", "Moss-Hung", "Sun-Drenched"},
            new String[] {"Canopy", "Basin", "Greenhouse", "Tangle", "Maw", "Grove", "Delta", "Jungle", "Estuary", "Lagoon", "Overgrowth", "Thicket"},
            new String[] {"Idol", "Bloom", "Mask", "Seed", "Drum", "Obelisk", "Temple", "Crown", "Shrine", "Totem", "Censer", "Chalice"},
            new String[] {"Tropics", "Rainwild", "Jungles", "Verdure", "Bloomlands", "Canopies", "Monsoon Wilds", "Emerald Basin", "Cloud Forests", "Vine Lands"}
    );

    private static final DimensionLexicon ARID_LEXICON = new DimensionLexicon(
            new String[] {"Glass", "Ochre", "Salt", "Cinder", "Sun", "Mirage", "Dust", "Copper", "Sand", "Mesa", "Dune", "Alkali"},
            new String[] {"Sun-Scoured", "Dry", "Bleached", "Thirsting", "Wind-Carved", "Brittle", "Gold-Burned", "Empty", "Sunbaked", "Red-Dusted", "Cracked", "Salt-Caked"},
            new String[] {"Erg", "Basin", "Flats", "Exile", "March", "Waste", "Dunes", "Badlands", "Canyons", "Arroyo", "Mesa", "Playa"},
            new String[] {"Spire", "Well", "Sundial", "Caravan", "Crown", "Vault", "Obelisk", "Road", "Cistern", "Waystone", "Cairn", "Arch"},
            new String[] {"Desert", "Droughtlands", "Saltlands", "Dunes", "Barrens", "Mesa", "Red Wastes", "Sunlands", "Dust Sea", "Canyonlands"}
    );

    private static final DimensionLexicon FROZEN_LEXICON = new DimensionLexicon(
            new String[] {"Frost", "Rime", "Aurora", "Glacier", "Pale", "Snow", "Hoar", "Winter", "Sleet", "Berg", "Pine", "Boreal"},
            new String[] {"Frozen", "Rimebound", "White", "Silent", "Northmost", "Star-Cold", "Ice-Sealed", "Pale", "Bitter", "Snow-Veiled", "Subzero", "Frost-Carved"},
            new String[] {"Shelf", "Tundra", "Waste", "Boreal", "Drift", "March", "Icefield", "Exile", "Glacier", "Fjord", "Flats", "Taiga"},
            new String[] {"Beacon", "Crown", "Horn", "Gate", "Needle", "Lantern", "Mirror", "Reliquary", "Cairn", "Sledge", "Bell", "Hearth"},
            new String[] {"Snowfields", "Glaciers", "Frostlands", "White", "Tundra", "Icebound", "Winter Reach", "Polar Wastes", "Rime Lands", "Boreal Expanse"}
    );

    private static final DimensionLexicon MOUNTAIN_LEXICON = new DimensionLexicon(
            new String[] {"Granite", "Anvil", "Thunder", "Eagle", "Iron", "Storm", "Crag", "Cairn", "Slate", "Flint", "Summit", "Gale"},
            new String[] {"Jagged", "High", "Stormcut", "Stone-Crowned", "Thin-Aired", "Echoing", "Ironbound", "Sky-Bruised", "Wind-Carved", "Sheer", "Cloud-Piercing", "Craggy"},
            new String[] {"Peaks", "Teeth", "Heights", "Crown", "Spine", "Ridge", "Cliffs", "Massif", "Pass", "Crags", "Spires", "Sierra"},
            new String[] {"Anvil", "Horn", "Cairn", "Bridge", "Crown", "Forge", "Bell", "Summit", "Watchtower", "Gate", "Banner", "Hearth"},
            new String[] {"Highlands", "Peaks", "Spine", "Mountains", "Clifflands", "Summits", "Alps", "Sky Ridges", "Iron Peaks", "Craglands"}
    );

    private static final DimensionLexicon SWAMP_LEXICON = new DimensionLexicon(
            new String[] {"Murk", "Willow", "Reed", "Bog", "Mire", "Lantern", "Fen", "Peat", "Sedge", "Mist", "Cypress", "Slough"},
            new String[] {"Misty", "Sinking", "Damp", "Mothlit", "Stagnant", "Whispering", "Green-Black", "Half-Drowned", "Boggy", "Moss-Choked", "Brackish", "Fog-Bound"},
            new String[] {"Mire", "Fen", "Marsh", "Sink", "Reeds", "Lowwater", "Bog", "Wetlands", "Bayou", "Slough", "Quagmire", "Peatlands"},
            new String[] {"Lantern", "Root", "Mask", "Causeway", "Bell", "Hut", "Moon", "Totem", "Skiff", "Bridge", "Cauldron", "Shrine"},
            new String[] {"Mires", "Fens", "Swamplands", "Boglands", "Wetlands", "Lowwater", "Bayous", "Reedlands", "Drowned Woods", "Peat Wastes"}
    );

    private static final DimensionLexicon ARCHIPELAGO_LEXICON = new DimensionLexicon(
            new String[] {"Tide", "Pearl", "Coral", "Gull", "Azure", "Current", "Shell", "Kelp", "Foam", "Cove", "Atoll", "Drift"},
            new String[] {"Tidal", "Windlashed", "Saltbright", "Islanded", "Foam-Crowned", "Stormwashed", "Blue", "Far", "Sun-Dappled", "Tradewind", "Reef-Ringed", "Briny"},
            new String[] {"Isles", "Keys", "Shoals", "Skerries", "Chain", "Atoll", "Reef", "Archipelago", "Coves", "Sound", "Strait", "Stacks"},
            new String[] {"Lighthouse", "Anchor", "Crown", "Compass", "Harbor", "Conch", "Beacon", "Shipbell", "Astrolabe", "Chart", "Oar", "Lantern"},
            new String[] {"Archipelago", "Isles", "Shoals", "Sea-Reach", "Keys", "Reeflands", "Outer Isles", "Coral Chain", "Tidewaters", "Emerald Atolls"}
    );

    private static final DimensionLexicon CAVERN_LEXICON = new DimensionLexicon(
            new String[] {"Under", "Root", "Mica", "Drip", "Deep", "Stone", "Glow", "Hollow", "Echo", "Karst", "Quartz", "Vein"},
            new String[] {"Subterranean", "Hollow", "Deep", "Root-Tangled", "Glowlit", "Buried", "Echoing", "Below", "Vaulted", "Sunless", "Stone-Locked", "Fathomless"},
            new String[] {"Caverns", "Underways", "Hollows", "Vaults", "Chasms", "Deeps", "Grottoes", "Underdark", "Galleries", "Catacombs", "Tunnels", "Sinks"},
            new String[] {"Pillar", "Bell", "Root", "Forge", "Well", "Vault", "Lantern", "Gate", "Chisel", "Shaft", "Rail", "Bridge"},
            new String[] {"Depths", "Caverns", "Underways", "Hollows", "Deep", "Vaults", "Underworld", "Grottoes", "Deep Halls", "Stone Deeps"}
    );

    private static final DimensionLexicon SKY_LEXICON = new DimensionLexicon(
            new String[] {"Cloud", "Zephyr", "Halo", "Aerie", "Gale", "Sunspire", "Wind", "Dawn", "Cirrus", "Stratus", "Sky", "Soar"},
            new String[] {"Floating", "Windborne", "High", "Cloudbitten", "Open", "Sunlit", "Drifting", "Blue", "Airborne", "Sky-Bound", "Breezy", "Suspended"},
            new String[] {"Aeries", "Skyfields", "Isles", "Heights", "Cloudlands", "Spindrift", "Updraft", "Skyreach", "Spires", "Arches", "Terraces", "Drifts"},
            new String[] {"Halo", "Bridge", "Bell", "Spire", "Feather", "Beacon", "Crown", "Wing", "Vane", "Sail", "Anchor", "Chime"},
            new String[] {"Skylands", "High Isles", "Cloudlands", "Aeries", "Upper Wilds", "Floating Peaks", "Wind Isles", "Cloud Sea", "Sky Archipelagos", "High Drifts"}
    );

    private static final DimensionLexicon CRYSTAL_SKY_LEXICON = new DimensionLexicon(
            new String[] {"Prism", "Quartz", "Opal", "Amethyst", "Glass", "Lumen", "Facet", "Gleam", "Beryl", "Shard", "Geode", "Luster"},
            new String[] {"Prismatic", "Glittering", "Glass-Bright", "Ringing", "Lucent", "Faceted", "Star-Cut", "Clear", "Refracted", "Crystalline", "Iridescent", "Chime-Lit"},
            new String[] {"Spires", "Isles", "Needles", "Aeries", "Shards", "Refractions", "Haloes", "Vault", "Prisms", "Gardens", "Caverns", "Bridges"},
            new String[] {"Prism", "Lens", "Crown", "Chime", "Mirror", "Shard", "Obelisk", "Halo", "Pendulum", "Lantern", "Bell", "Scepter"},
            new String[] {"Crystal Skylands", "Prism Isles", "Glass Heights", "Shardfields", "Lucent Aeries", "Opal Reach", "Amethyst Spires", "Refraction Isles", "Diamond Heights", "Quartz Reach"}
    );

    private static final DimensionLexicon ABYSS_LEXICON = new DimensionLexicon(
            new String[] {"Abyss", "Blackwater", "Hadal", "Grief", "Midnight", "Silt", "Trench", "Drown", "Brine", "Ink", "Fathom", "Kelp"},
            new String[] {"Abyssal", "Lightless", "Pressure-Crushed", "Midnight", "Silt-Choked", "Sunken", "Cold", "Bottomless", "Benthic", "Sunless", "Crushing", "Hadal"},
            new String[] {"Trenches", "Deeps", "Blacksea", "Abyss", "Fathoms", "Gulfs", "Rifts", "Descent", "Basin", "Trough", "Chasms", "Floor"},
            new String[] {"Bell", "Anchor", "Eye", "Reliquary", "Maw", "Chain", "Lantern", "Gate", "Hulk", "Helm", "Diving-Bell", "Compass"},
            new String[] {"Abyss", "Trenches", "Blackwater", "Fathoms", "Deep", "Sunken Reach", "Hadal Deeps", "Midnight Sea", "Dark Gulfs", "Inkwater"}
    );

    private static final DimensionLexicon GEOTHERMAL_LEXICON = new DimensionLexicon(
            new String[] {"Sulfur", "Steam", "Magma", "Geyser", "Copper", "Ember", "Basalt", "Fumarole", "Sinter", "Caldera", "Vent", "Boiling"},
            new String[] {"Geothermal", "Steam-Veiled", "Sulfurous", "Warm", "Pressure-Cooked", "Copper-Stained", "Smoldering", "Mineral", "Scalding", "Hissing", "Boiling", "Vapor-Shrouded"},
            new String[] {"Vents", "Forges", "Faults", "Caldera", "Furnaces", "Springs", "Sinks", "Chambers", "Geysers", "Basins", "Terraces", "Flats"},
            new String[] {"Forge", "Vent", "Valve", "Crucible", "Anvil", "Pipe", "Crown", "Engine", "Boiler", "Gauge", "Turbine", "Kettle"},
            new String[] {"Vents", "Steamworks", "Furnaces", "Geothermal Deeps", "Sulfur Vaults", "Hot Hollows", "Geyser Basins", "Caldera Springs", "Scalding Flats", "Steam Lands"}
    );

    private static final DimensionLexicon INFERNAL_LEXICON = new DimensionLexicon(
            new String[] {"Ash", "Ember", "Cinder", "Brim", "Pyre", "Char", "Scorch", "Hell", "Slag", "Soot", "Flame", "Hearth"},
            new String[] {"Scorched", "Infernal", "Ashen", "Fire-Eaten", "Red", "Blistered", "Smoke-Drowned", "Wrathful", "Charred", "Smoldering", "Searing", "Cinder-Blind"},
            new String[] {"Barrens", "Wastes", "Kilns", "Furnace", "Crucible", "Pyres", "Scars", "Depths", "Caldera", "Rifts", "Ashfields", "Slaglands"},
            new String[] {"Forge", "Crown", "Gate", "Brand", "Chain", "Furnace", "Anvil", "Throne", "Brazier", "Censer", "Blade", "Hearth"},
            new String[] {"Wastes", "Inferno", "Cinderlands", "Ashlands", "Burning Deep", "Barrens", "Pyre Wastes", "Ember Reach", "Scorched Deeps", "Slag Fields"}
    );

    private static final DimensionLexicon BASALT_LEXICON = new DimensionLexicon(
            new String[] {"Basalt", "Blackstone", "Obsidian", "Cinder", "Magma", "Char", "Pitch", "Ruin", "Hex", "Scoria", "Soot", "Iron"},
            new String[] {"Black", "Basaltic", "Columned", "Smoke-Sealed", "Cracked", "Magma-Lit", "Hard", "Iron-Dark", "Hexagonal", "Igneous", "Jagged", "Ash-Capped"},
            new String[] {"Columns", "Maze", "Causeway", "Steps", "Labyrinth", "Delta", "Ridges", "Foundry", "Pillars", "Crags", "Flats", "Quarry"},
            new String[] {"Pillar", "Gate", "Forge", "Crown", "Chain", "Kiln", "Hammer", "Bridge", "Monolith", "Anvil", "Obelisk", "Brazier"},
            new String[] {"Basalt Maze", "Blackstone Reach", "Columnlands", "Foundry", "Basalt Delta", "Dark Ridges", "Obsidian Steps", "Igneous Wastes", "Hexstone Flats", "Pitch Columns"}
    );

    private static final DimensionLexicon BRIMSTONE_LEXICON = new DimensionLexicon(
            new String[] {"Brimstone", "Sulfur", "Yellow", "Smoke", "Pyre", "Venom", "Acid", "Cinder", "Fume", "Bitter", "Scald", "Ash"},
            new String[] {"Brimstone", "Sulfuric", "Choking", "Yellow", "Smoke-Bitten", "Caustic", "Bitter", "Fire-Soured", "Fuming", "Acrid", "Blistering", "Pungent"},
            new String[] {"Pits", "Barrens", "Flats", "Vents", "Fumes", "Scald", "Waste", "Badlands", "Pools", "Caldera", "Sinks", "Basins"},
            new String[] {"Vent", "Mask", "Censer", "Gate", "Brand", "Crucible", "Crown", "Pit", "Alembic", "Vessel", "Brazier", "Lantern"},
            new String[] {"Brimstone Flats", "Sulfur Pits", "Fume Barrens", "Yellow Wastes", "Scaldlands", "Smoke Flats", "Caustic Basins", "Acid Wastes", "Fumarole Plains", "Bitter Flats"}
    );

    private static final DimensionLexicon END_LEXICON = new DimensionLexicon(
            new String[] {"End", "Obsidian", "Chorus", "Null", "Outer", "Far", "Violet", "Starless", "Ender", "Purpur", "Void", "Drift"},
            new String[] {"Outer", "Starless", "Chorus-Haunted", "Remote", "Obsidian", "Quiet", "Strange", "Far", "Violet-Lit", "Drifting", "Shattered", "Unbound"},
            new String[] {"Isles", "Rim", "Reach", "Voidsea", "Farlands", "Arch", "Drift", "Exile", "Atolls", "Spires", "Shards", "Verge"},
            new String[] {"Gate", "Eye", "Spire", "Crown", "Pylon", "Bridge", "Anchor", "Throne", "Pearl", "Ship", "Beacon", "Obelisk"},
            new String[] {"End Isles", "Outer Rim", "Void Isles", "Far Reach", "Chorus Drift", "Obsidian Exile", "Violet Atolls", "Ender Wastes", "Shattered Rim", "Far Islands"}
    );

    private static final DimensionLexicon OCEAN_LEXICON = new DimensionLexicon(
            new String[] {"Coral", "Sapphire", "Tide", "Pearl", "Warm", "Reef", "Blue", "Lagoon", "Azure", "Atoll", "Kelp", "Wave"},
            new String[] {"Coral-Crowned", "Tropical", "Warm", "Turquoise", "Saltbright", "Living", "Clear", "Tidal", "Sun-Drenched", "Azure", "Breezy", "Crystalline"},
            new String[] {"Sea", "Reef", "Lagoon", "Shoals", "Atoll", "Bluewater", "Current", "Bloom", "Sound", "Strait", "Bay", "Tidewaters"},
            new String[] {"Conch", "Crown", "Beacon", "Shell", "Anchor", "Garden", "Temple", "Compass", "Trident", "Pearl", "Helm", "Lighthouse"},
            new String[] {"Coral Sea", "Reeflands", "Warm Sea", "Lagoon Reach", "Bluewater", "Pearl Shoals", "Azure Ocean", "Living Reef", "Turquoise Waters", "Atoll Sea"}
    );

    private static final DimensionLexicon VOID_LEXICON = new DimensionLexicon(
            new String[] {"Null", "Hush", "Echo", "Black", "Last", "Hollow", "Absent", "Still", "Pale", "Mute", "Zero", "Drift"},
            new String[] {"Endless", "Silent", "Empty", "Unmoored", "Starless", "Hollow", "Falling", "Unlit", "Weightless", "Soundless", "Timeless", "Fading"},
            // place nouns only - words like "Between"/"Nothing" break "<place> of the ..." patterns
            new String[] {"Void", "Horizon", "Verge", "Expanse", "Silence", "Drift", "Hush", "Edge", "Threshold", "Chasm", "Abyss", "Margin"},
            new String[] {"Eye", "Door", "Crown", "Bell", "Mirror", "Key", "Mouth", "Throne", "Pendulum", "Lantern", "Window", "Clock"},
            new String[] {"Void", "Empty Horizon", "Far Void", "Silent Drift", "Null Expanse", "Hollow Sky", "Starless Reach", "Quiet Verge", "Pale Abyss", "Unlit Expanse"}
    );

    private static final DimensionLexicon LUNAR_LEXICON = new DimensionLexicon(
            new String[] {"Selene", "Crater", "Mare", "Cinder", "Ash", "Dust", "Pale", "Orbit", "Luna", "Rille", "Ejecta", "Apogee"},
            new String[] {"Airless", "Cratered", "Silent", "Dust-Veiled", "Tidal", "Pale", "Barren", "Star-Lit", "Pockmarked", "Low-Gravity", "Silvered", "Lunar"},
            new String[] {"Mare", "Craters", "Basin", "Highlands", "Regolith", "Orbit", "Rim", "Flats", "Rilles", "Sea", "Plains", "Scarps"},
            new String[] {"Monolith", "Beacon", "Astrolabe", "Cairn", "Dish", "Reliquary", "Crown", "Spire", "Orrery", "Lander", "Marker", "Sundial"},
            new String[] {"Quiet Moon", "Crater Sea", "Dust Mare", "Pale Satellite", "Cinder Orbit", "Lunar Basin", "Silver Moon", "Silent Maria", "Regolith Flats", "Outer Satellite"}
    );

    private static final DimensionLexicon RINGWORLD_LEXICON = new DimensionLexicon(
            new String[] {"Halo", "Arc", "Solar", "Band", "Gilded", "Horizon", "Arch", "Crown", "Orbit", "Zenith", "Meridian", "Spoke"},
            new String[] {"Ringed", "Arching", "Sun-Crowned", "Orbital", "Endless", "Spanned", "Gilded", "High", "Curved", "Spinning", "Radiant", "Horizonless"},
            new String[] {"Ring", "Halo", "Band", "Arc", "Rim", "Span", "Belt", "Crown", "Archway", "Ribbon", "Loop", "Meridian"},
            new String[] {"Spoke", "Anchor", "Compass", "Sun-Gate", "Astrolabe", "Crown", "Beacon", "Mirror", "Orrery", "Sundial", "Pylon", "Keystone"},
            new String[] {"Great Ring", "Sun-Band", "Horizon Halo", "Gilded Arc", "Sky-Ring", "Arching World", "Solar Halo", "Orbital Band", "Endless Rim", "Crown World"}
    );

    private static final DimensionLexicon MEGAFLORA_LEXICON = new DimensionLexicon(
            new String[] {"Canopy", "Bough", "Elder", "Heartwood", "Root", "Crown", "Sap", "Amber", "Bark", "Fern", "Spore", "Moss"},
            new String[] {"Towering", "Rootbound", "Canopied", "Ancient", "Verdant", "Bough-Shaded", "Moss-Draped", "Sky-Rooted", "Colossal", "Sun-Filtered", "Overgrown", "Sap-Lit"},
            new String[] {"Canopy", "Crownwood", "Boughs", "Heartwood", "Roots", "Groves", "Treetops", "Weald", "Branches", "Trunks", "Arches", "Undergrowth"},
            new String[] {"Seed", "Heart", "Lantern", "Crown", "Hollow", "Sap-Well", "Bell", "Gate", "Bough", "Acorn", "Nest", "Shrine"},
            new String[] {"Elder Canopy", "Great Boughs", "Crownwood", "Root-Sea", "World-Tree", "Sky-Canopy", "Giant Timber", "Boughlands", "Heartwood Wilds", "Treetop Realm"}
    );

    private static final DimensionLexicon DRAINED_OCEAN_LEXICON = new DimensionLexicon(
            new String[] {"Salt", "Fossil", "Hulk", "Trench", "Brine", "Chalk", "Kelp", "Dry", "Coral", "Shell", "Silt", "Bone"},
            new String[] {"Drained", "Sun-Bleached", "Sunken", "Salt-Crusted", "Dead-Sea", "Fossilized", "Arid", "Dry", "Receded", "Cracked", "Dust-Filled", "Chalky"},
            new String[] {"Seabed", "Trench", "Basin", "Flats", "Reef-Scar", "Floor", "Shelf", "Saltbed", "Atoll", "Canyon", "Shoals", "Graveyard"},
            new String[] {"Anchor", "Hulk", "Bell", "Compass", "Conch", "Reliquary", "Lighthouse", "Chain", "Keel", "Mast", "Helm", "Figurehead"},
            new String[] {"Dry Sea", "Drained Abyss", "Fossil Basin", "Saltbed", "Dead Ocean", "Sunken Floor", "Bone Reefs", "Chalk Trench", "Receded Sea", "Hulk Flats"}
    );

    private static final DimensionLexicon SINKHOLE_LEXICON = new DimensionLexicon(
            new String[] {"Cenote", "Karst", "Maw", "Chasm", "Well", "Drop", "Limestone", "Echo", "Sink", "Pit", "Plunge", "Gorge"},
            new String[] {"Sunken", "Collapsed", "Hollowed", "Bottomless", "Karstic", "Sheer", "Deep", "Moss-Rimmed", "Vertical", "Echoing", "Water-Carved", "Steep"},
            new String[] {"Sink", "Cenote", "Chasm", "Maw", "Well", "Pit", "Collapse", "Caldera", "Shaft", "Gorge", "Basin", "Abyss"},
            new String[] {"Chain", "Bridge", "Lantern", "Well", "Bell", "Gate", "Cairn", "Ladder", "Winch", "Rope", "Bucket", "Pillar"},
            new String[] {"Great Sink", "Karst Depths", "Cenote Basin", "Sunken Maw", "Deep Wells", "Chasm Rim", "Collapsed Lands", "Limestone Pits", "Plunge Country", "Hollowed Basin"}
    );

    private static final DimensionLexicon MIRROR_LEXICON = new DimensionLexicon(
            new String[] {"Mirror", "Echo", "Silver", "Glass", "Twin", "Still", "Other", "Veil", "Parallax", "Prism", "Shade", "Loom"},
            new String[] {"Mirrored", "Reversed", "Echoed", "Silvered", "Twin", "Reflected", "Glass-Still", "Strange", "Inverted", "Split", "Doubled", "Uncanny"},
            new String[] {"Reflection", "Mirror", "Echo", "Double", "Looking-Glass", "Twin-World", "Reach", "Veil", "Pane", "Horizon", "Image", "Counterpart"},
            new String[] {"Mirror", "Glass", "Lens", "Key", "Door", "Bell", "Crown", "Compass", "Frame", "Window", "Pendulum", "Mask"},
            new String[] {"Mirror World", "Silver Reflection", "Twin Overworld", "Looking-Glass", "Echoed Lands", "Other Side", "Inverted Realm", "Glass Horizon", "Still Reflection", "Parallax World"}
    );

    private static final String[] MEGASTRUCTURE_DESIGNATIONS = {
            "Level", "Sector", "Wing", "Sublevel", "Floor", "Block", "Zone", "Annex",
            "Deck", "Unit", "Ward", "Concourse", "Section", "Tier", "Hall", "Vault"
    };
    private static final String[] MEGASTRUCTURE_CODES = {
            "0", "1", "4", "7", "9", "14", "19", "27", "37", "42", "64", "88", "104", "217", "404", "999",
            "II", "IV", "VII", "IX", "XII", "XVI", "4B", "7C", "9A", "12E", "3F", "8D", "00-A", "B2", "G4"
    };
    private static final String[] MEGASTRUCTURE_ADJECTIVES = {
            "Fluorescent", "Endless", "Empty", "Humming", "Yellowed", "Silent",
            "Windowless", "Damp", "Auxiliary", "Abandoned", "Unlisted", "Liminal",
            "Decommissioned", "Restricted", "Unmarked", "Sterile", "Echoing", "Flickering"
    };
    private static final String[] MEGASTRUCTURE_ZONES = {
            "Halls", "Corridors", "Annex", "Concourse", "Backrooms", "Lobby",
            "Poolrooms", "Maintenance Wing", "Archive", "Server Vaults", "Arcade", "Office Complex",
            "Service Floor", "Basement", "Atrium", "Switchboard", "Storage Decks", "Waiting Rooms"
    };

    /**
     * Main dimension name API.
     */
    public static String dimensionName(
            Random random,
            TerrainShape shape,
            Set<TerrainTrait> traits,
            BiomeTheme theme,
            float averageTemperature
    ) {
        return dimensionName(random, shape, traits, theme, averageTemperature, null);
    }

    /**
     * Dimension name API with optional civilization history so worlds with an established
     * home civilization occasionally echo its name and fate.
     */
    public static String dimensionName(
            Random random,
            TerrainShape shape,
            Set<TerrainTrait> traits,
            BiomeTheme theme,
            float averageTemperature,
            CivilizationSystem.History history
    ) {
        if (shape == TerrainShape.MEGASTRUCTURE) {
            return dedupeAdjacentWords(megastructureDimensionName(random, theme));
        }

        DimensionLexicon lexicon = lexiconFor(shape, traits, theme);
        if (history != null && !history.homeCivilization().isBlank() && random.nextFloat() < 0.28f) {
            return dedupeAdjacentWords(civilizationDimensionName(random, lexicon, history));
        }

        // No extra climate prefix on top: case 11 of buildDimensionName already covers climate,
        // and stacking one onto "The Silent Snowfields" gave "The Frozen Silent Snowfields".
        String name = buildDimensionName(random, lexicon, averageTemperature);
        return dedupeAdjacentWords(name);
    }

    private static String megastructureDimensionName(Random r, BiomeTheme theme) {
        String themeZone = megastructureThemeZone(theme, r);
        return switch (r.nextInt(5)) {
            case 0 -> pick(r, MEGASTRUCTURE_DESIGNATIONS) + " " + pick(r, MEGASTRUCTURE_CODES) + " - " + themeZone;
            case 1 -> "The " + pick(r, MEGASTRUCTURE_ADJECTIVES) + " " + themeZone;
            case 2 -> pick(r, MEGASTRUCTURE_DESIGNATIONS) + " " + pick(r, MEGASTRUCTURE_CODES);
            case 3 -> themeZone + " " + pick(r, MEGASTRUCTURE_DESIGNATIONS) + " " + pick(r, MEGASTRUCTURE_CODES);
            default -> "The " + themeZone;
        };
    }

    private static String megastructureThemeZone(BiomeTheme theme, Random r) {
        var biomes = theme.allBiomes();
        if (biomes.contains(BiomeKind.POOLROOMS)) return pick(r, new String[] {"Poolrooms", "Tiled Baths", "Bathhouse Annex", "Shallow Halls"});
        if (biomes.contains(BiomeKind.ATRIUM_MALL)) return pick(r, new String[] {"Dead Mall", "Atrium Concourse", "Silent Arcade", "Promenade"});
        if (biomes.contains(BiomeKind.LIMINAL_HOTEL)) return pick(r, new String[] {"Grand Hotel", "Endless Suites", "Velvet Wing", "Lobby Complex"});
        if (biomes.contains(BiomeKind.SERVER_VAULTS)) return pick(r, new String[] {"Server Vaults", "Data Core", "Mainframe Wing", "Cold Aisles"});
        if (biomes.contains(BiomeKind.ARCHIVE_STACKS)) return pick(r, new String[] {"Archive Stacks", "Endless Library", "Catalogue Wing", "Index Vaults"});
        if (biomes.contains(BiomeKind.PARKING_LEVEL)) return pick(r, new String[] {"Parking Complex", "Lower Decks", "Concrete Lots", "Basement Levels"});
        if (biomes.contains(BiomeKind.PIPE_WORKS)) return pick(r, new String[] {"Pipe Works", "Boiler Wing", "Service Tunnels", "Maintenance Deck"});
        return pick(r, MEGASTRUCTURE_ZONES);
    }

    private static String civilizationDimensionName(Random r, DimensionLexicon lexicon, CivilizationSystem.History history) {
        String civ = history.homeCivilization();
        String possessive = civ.endsWith("s") ? civ + "'" : civ + "'s";
        if (history.isDead()) {
            return switch (r.nextInt(4)) {
                case 0 -> "Ruins of " + civ;
                case 1 -> "Fallen " + civ;
                case 2 -> possessive + " Remnant";
                default -> "The " + place(r, lexicon) + " of " + civ;
            };
        }
        if (history.isCorrupted()) {
            return switch (r.nextInt(3)) {
                case 0 -> "Blighted " + civ;
                case 1 -> "Shattered " + civ;
                default -> possessive + " Blight";
            };
        }
        if (history.isAbandoned()) {
            return switch (r.nextInt(3)) {
                case 0 -> "Old " + civ;
                case 1 -> "Silent " + civ;
                default -> "The " + place(r, lexicon) + " of " + civ;
            };
        }
        return switch (r.nextInt(4)) {
            case 0 -> possessive + " " + place(r, lexicon);
            case 1 -> "The " + titleNoun(r, lexicon) + " of " + civ;
            case 2 -> civ + " " + place(r, lexicon);
            default -> possessive + " " + relic(r, lexicon);
        };
    }

    /**
     * Independently rolled parts can collide into "Hollow Hollows" or
     * "The Hollow Hollow Sky"; keep only the later, usually more specific word.
     */
    private static String dedupeAdjacentWords(String name) {
        String[] words = name.split(" ");
        StringBuilder out = new StringBuilder();
        String previous = null;
        for (String word : words) {
            if (previous != null) {
                String a = previous.toLowerCase(Locale.ROOT);
                String b = word.toLowerCase(Locale.ROOT);
                if (b.equals(a) || (a.length() >= 4 && b.startsWith(a))) {
                    // replace the previous word with this one ("Hollow Hollows" -> "Hollows")
                    out.setLength(out.length() - previous.length());
                    out.append(word);
                    previous = word;
                    continue;
                }
            }
            if (!out.isEmpty()) out.append(' ');
            out.append(word);
            previous = word;
        }
        return out.toString();
    }

    private static DimensionLexicon lexiconFor(
            TerrainShape shape,
            Set<TerrainTrait> traits,
            BiomeTheme theme
    ) {
        // Distinctive structural shapes keep their own identity before generic theme fallbacks
        switch (shape) {
            case LUNAR, PLANETOIDS -> { return LUNAR_LEXICON; }
            case RINGWORLD -> { return RINGWORLD_LEXICON; }
            case MEGAFLORA -> { return MEGAFLORA_LEXICON; }
            case DRAINED_OCEAN -> { return DRAINED_OCEAN_LEXICON; }
            case SINKHOLE -> { return SINKHOLE_LEXICON; }
            case MIRROR -> { return MIRROR_LEXICON; }
            default -> { }
        }

        ThemeSignals signals = ThemeSignals.from(theme);

        if (signals.infernal()) return INFERNAL_LEXICON;
        if (signals.brimstone()) return BRIMSTONE_LEXICON;
        if (signals.basaltic()) return BASALT_LEXICON;
        if (signals.abyssal()) return ABYSS_LEXICON;
        if (signals.voidLike()) return VOID_LEXICON;
        if (signals.endLike()) return END_LEXICON;
        if (signals.crystalline()) return CRYSTAL_SKY_LEXICON;
        if (signals.geothermal()) return GEOTHERMAL_LEXICON;
        if (signals.frozen()) return FROZEN_LEXICON;
        if (signals.tropical()) return TROPICAL_LEXICON;
        if (signals.wetland()) return SWAMP_LEXICON;
        if (signals.aquatic()) return OCEAN_LEXICON;
        if (signals.arid()) return ARID_LEXICON;
        if (signals.fungal() || signals.cavernBiased()) return CAVERN_LEXICON;

        if (traits.contains(TerrainTrait.ARCHIPELAGIC)) return ARCHIPELAGO_LEXICON;
        if (traits.contains(TerrainTrait.OCEANIC)) return OCEAN_LEXICON;
        if (traits.contains(TerrainTrait.DUNED) || traits.contains(TerrainTrait.CANYONED)) return ARID_LEXICON;
        if (traits.contains(TerrainTrait.MOUNTAINOUS)
                || traits.contains(TerrainTrait.HIGHLAND)
                || traits.contains(TerrainTrait.SPIRED)
                || traits.contains(TerrainTrait.CLIFFED)) {
            return MOUNTAIN_LEXICON;
        }

        return switch (shape) {
            case FLOATING_ISLANDS, FRAGMENTED, COLUMNAR, CEILING, CLOUD_SEA -> SKY_LEXICON;
            case CAVERNOUS, POCKETED, TUBULAR, CELLULAR, INTERIOR -> CAVERN_LEXICON;
            case VOID -> VOID_LEXICON;
            case GLACIAL -> FROZEN_LEXICON;
            case SUBMERGED -> OCEAN_LEXICON;
            default -> OVERWORLD_LEXICON;
        };
    }

    private record ThemeSignals(
            boolean infernal,
            boolean brimstone,
            boolean basaltic,
            boolean abyssal,
            boolean voidLike,
            boolean endLike,
            boolean crystalline,
            boolean geothermal,
            boolean frozen,
            boolean tropical,
            boolean wetland,
            boolean aquatic,
            boolean arid,
            boolean fungal,
            boolean cavernBiased
    ) {
        static ThemeSignals from(BiomeTheme theme) {
            var biomes = theme.allBiomes();
            int total = Math.max(1, biomes.size());
            int volcanic = 0;
            int cave = 0;
            int wetland = 0;
            int aquatic = 0;
            int arid = 0;
            int frozen = 0;
            boolean brimstone = false;
            boolean basaltic = false;
            boolean abyssal = false;
            boolean voidLike = false;
            boolean endLike = false;
            boolean crystalline = false;
            boolean geothermal = false;
            boolean tropical = false;
            boolean fungal = false;

            for (BiomeKind kind : biomes) {
                switch (kind.category()) {
                    case VOLCANIC -> volcanic++;
                    case CAVE -> cave++;
                    case WETLAND -> wetland++;
                    case OCEAN, FRESHWATER, COAST -> aquatic++;
                    case ARID -> arid++;
                    default -> { }
                }
                if (kind.temperature() == BiomeKind.Temperature.FROZEN
                        || kind.temperature() == BiomeKind.Temperature.COLD) frozen++;

                brimstone |= kind == BiomeKind.BRIMSTONE_BARRENS;
                basaltic |= kind == BiomeKind.BASALT_FIELDS || kind == BiomeKind.LAVA_DELTAS;
                abyssal |= kind == BiomeKind.ABYSSAL_SEA || kind == BiomeKind.BRINE_SEA;
                voidLike |= kind == BiomeKind.VOID_WASTES || kind == BiomeKind.OBSIDIAN_FIELDS;
                endLike |= kind == BiomeKind.CHORUS_WASTES;
                crystalline |= kind == BiomeKind.CRYSTAL_CAVES
                        || kind == BiomeKind.GEODE_GARDEN
                        || kind == BiomeKind.CRYSTAL_GARDEN
                        || kind == BiomeKind.GLASS_FIELDS;
                geothermal |= kind == BiomeKind.VOLCANIC_HIGHLANDS
                        || kind == BiomeKind.BRIMSTONE_BARRENS
                        || kind == BiomeKind.LAVA_DELTAS;
                tropical |= kind == BiomeKind.RAINFOREST
                        || kind == BiomeKind.MANGROVE_FOREST
                        || kind == BiomeKind.TROPICAL_OCEAN
                        || kind == BiomeKind.REEF;
                fungal |= kind == BiomeKind.FUNGAL_FOREST || kind == BiomeKind.FUNGAL_CAVES;
            }

            return new ThemeSignals(
                    volcanic * 2 >= total || biomes.contains(BiomeKind.EMBER_WASTES),
                    brimstone,
                    basaltic,
                    abyssal,
                    voidLike,
                    endLike,
                    crystalline,
                    geothermal,
                    frozen * 2 >= total,
                    tropical,
                    wetland * 2 >= total,
                    aquatic * 2 >= total,
                    arid * 2 >= total,
                    fungal,
                    cave * 2 >= total
            );
        }
    }

    /** Counting words that need a plural relic: "Nine Lanterns", not "Nine Lantern". */
    private static final Set<String> PLURAL_NUMBER_WORDS = Set.of(
            "Two", "Three", "Four", "Five", "Six", "Seven", "Eight", "Nine", "Eleven", "Twelve",
            "Thirteen", "Seventeen", "Twenty", "Thirty", "Forty", "Seventy", "Hundred", "Thousand", "Twin"
    );

    private static String buildDimensionName(Random r, DimensionLexicon lexicon, float avgTemp) {
        return switch (r.nextInt(15)) {
            case 0 -> "The " + combinePrefix(epithet(r, lexicon), titleNoun(r, lexicon));
            case 1 -> placeName(r, lexicon) + " " + place(r, lexicon);
            case 2 -> numberedRelic(r, lexicon);
            case 3 -> "The " + titleNoun(r, lexicon) + " of " + placeName(r, lexicon);
            case 4 -> compoundPlace(r, lexicon);
            case 5 -> placeName(r, lexicon);
            case 6 -> combinePrefix(epithet(r, lexicon), place(r, lexicon));
            case 7 -> relic(r, lexicon) + " of " + placeName(r, lexicon);
            case 8 -> "The " + titleNoun(r, lexicon) + " Beyond the " + relic(r, lexicon);
            case 9 -> possessiveName(r, lexicon);
            case 10 -> combinePrefix(epithet(r, lexicon), placeName(r, lexicon));
            case 11 -> "The " + numberedRelic(r, lexicon);
            case 12 -> placeName(r, lexicon) + " of the " + relic(r, lexicon);
            case 13 -> combinePrefix(epithet(r, lexicon), titleNoun(r, lexicon));
            default -> combinePrefix(climateDescriptor(avgTemp, r), titleNoun(r, lexicon));
        };
    }

    /** "Vaeldor's Reach", "Morthaneth's Lantern" - a coined name owning a place or relic. */
    private static String possessiveName(Random r, DimensionLexicon lexicon) {
        String owner = placeName(r, lexicon);
        String possessive = owner.endsWith("s") ? owner + "'" : owner + "'s";
        String owned = r.nextBoolean() ? place(r, lexicon) : relic(r, lexicon);
        return possessive + " " + owned;
    }

    private static String numberedRelic(Random r, DimensionLexicon lexicon) {
        String number = pick(r, DIM_NUMBER_WORDS);
        String relic = relic(r, lexicon);
        return number + " " + (PLURAL_NUMBER_WORDS.contains(number) ? pluralize(relic) : relic);
    }

    private static String pluralize(String noun) {
        if (noun.endsWith("y") && noun.length() > 1 && isConsonant(noun.charAt(noun.length() - 2))) {
            return noun.substring(0, noun.length() - 1) + "ies";
        }
        if (noun.endsWith("s") || noun.endsWith("x") || noun.endsWith("ch") || noun.endsWith("sh")) {
            return noun + "es";
        }
        return noun + "s";
    }

    /** "Moss" + "Marches" -> "Mossmarches", falling back to two words when too long or hyphenated. */
    private static String compoundPlace(Random r, DimensionLexicon lexicon) {
        String rawFragment = properFragment(r, lexicon);
        String rawPlace = place(r, lexicon);
        String fragment = rawFragment.toLowerCase(Locale.ROOT);
        String place = rawPlace.toLowerCase(Locale.ROOT);
        if (place.startsWith(fragment) || fragment.equals(place)) {
            return rawPlace;
        }
        if (place.contains(" ") || place.contains("-") || fragment.contains("-")
                || fragment.length() + place.length() > 14) {
            return combinePrefix(rawFragment, rawPlace);
        }
        if (place.charAt(0) == fragment.charAt(fragment.length() - 1)) {
            place = place.substring(1);
        }
        return titleCase(fragment + place);
    }

    private static String properFragment(Random r, DimensionLexicon lexicon) {
        return lexiconPick(r, lexicon.properFragments(), DIM_COMMON_PROPER_FRAGMENTS);
    }

    private static String epithet(Random r, DimensionLexicon lexicon) {
        return lexiconPick(r, lexicon.epithets(), DIM_COMMON_EPITHETS);
    }

    private static String place(Random r, DimensionLexicon lexicon) {
        return lexiconPick(r, lexicon.places(), DIM_COMMON_PLACES);
    }

    private static String relic(Random r, DimensionLexicon lexicon) {
        return lexiconPick(r, lexicon.relics(), DIM_COMMON_RELICS);
    }

    private static String titleNoun(Random r, DimensionLexicon lexicon) {
        return lexiconPick(r, lexicon.titleNouns(), DIM_COMMON_TITLE_NOUNS);
    }

    private static String lexiconPick(Random r, String[] specific, String[] common) {
        return r.nextFloat() < 0.8f ? pick(r, specific) : pick(r, common);
    }

    private static String placeName(Random r, DimensionLexicon lexicon) {
        return ancientName(r, lexicon);
    }

    private static boolean isConsonant(char ch) {
        return switch (ch) {
            case 'a', 'e', 'i', 'o', 'u', 'y' -> false;
            default -> true;
        };
    }

    private static String titleCase(String text) {
        if (text.isEmpty()) return text;
        return Character.toUpperCase(text.charAt(0)) + text.substring(1);
    }

    private static String ancientName(Random r, DimensionLexicon lexicon) {
        String head = r.nextFloat() < 0.35f ? properFragment(r, lexicon) : pick(r, DIM_ANCIENT_PREFIXES);
        return joinName(head, pick(r, DIM_ANCIENT_SUFFIXES));
    }

    /**
     * Joins a name head and suffix so the seam reads cleanly: overlapping letters merge
     * ("Ith" + "thar" -> "Ithar", "Ash" + "heim" -> "Asheim"), a suffix repeating the head
     * is dropped ("Ael" + "ael" -> "Ael"), and three vowels in a row lose one ("Aea").
     */
    private static String joinName(String head, String suffix) {
        String lowerHead = head.toLowerCase(Locale.ROOT);
        if (lowerHead.endsWith(suffix) || suffix.startsWith(lowerHead)) {
            return titleCase(lowerHead.length() >= suffix.length() ? lowerHead : suffix);
        }
        for (int overlap = Math.min(3, Math.min(lowerHead.length(), suffix.length()) - 1); overlap > 0; overlap--) {
            if (lowerHead.endsWith(suffix.substring(0, overlap))) {
                suffix = suffix.substring(overlap);
                break;
            }
        }
        String joined = lowerHead + suffix;
        StringBuilder out = new StringBuilder(joined.length());
        int vowelRun = 0;
        for (int i = 0; i < joined.length(); i++) {
            char ch = joined.charAt(i);
            vowelRun = isConsonant(ch) ? 0 : vowelRun + 1;
            if (vowelRun < 3) {
                out.append(ch);
            }
        }
        return titleCase(out.toString());
    }

    private static String climateDescriptor(float avgTemp, Random r) {
        if (avgTemp <= 0.15f) {
            return pick(r, new String[] {"Frozen", "Rimebound", "Snowblind", "White", "Icebound", "Glacial", "Hoarfrost", "Winter"});
        }
        if (avgTemp <= 0.35f) {
            return pick(r, new String[] {"Cold", "Pale", "Mist-Cooled", "Northern", "Grey", "Frosted", "Still", "Chill"});
        }
        if (avgTemp >= 1.1f) {
            return pick(r, new String[] {"Sun-Burned", "Fevered", "Red", "Sweltering", "Parched", "Scorched", "Blazing", "Dusty"});
        }
        if (avgTemp >= 0.85f) {
            return pick(r, new String[] {"Warm", "Golden", "Hazy", "Stormfed", "Sunlit", "Balmy", "Thunderous", "Rainwarm"});
        }
        return pick(r, new String[] {"Mild", "Twilit", "Far", "Ancient", "Green", "Quiet", "Old", "Dreaming"});
    }
}