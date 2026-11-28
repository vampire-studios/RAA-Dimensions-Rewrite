package net.vampirestudios.geogenesis_dimensions.structure;

import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.PackType;
import net.vampirestudios.geogenesis_dimensions.CivilizationSystem;
import net.vampirestudios.geogenesis_dimensions.TerrainSelection;
import net.vampirestudios.geogenesis_dimensions.WorldArchetype;
import net.vampirestudios.geogenesis_dimensions.environment.DimensionEnvironment;
import net.vampirestudios.packwright.api.RuntimeResourcePack;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import static net.vampirestudios.geogenesis_dimensions.GeogenesisDimensions.MOD_ID;
import static net.vampirestudios.geogenesis_dimensions.GeogenesisDimensions.modId;

/**
 * Generates per-dimension runtime chest loot tables:
 * <ul>
 *   <li>{@code lore_archive}: procedurally authored {@code written_book} chronicles built from
 *       {@link CivilizationSystem.History} and {@link DimensionEnvironment.Effects}.</li>
 *   <li>{@code explorer_map}: {@code exploration_map} items pointing to the dimension's major
 *       jigsaw dungeons via {@code #geogenesis_dimensions:explorer_targets/<dimensionPath>}.</li>
 *   <li>{@code survival_cache}: hazard- and gravity-matched survival gear (leather/fire/warmth
 *       in freezing worlds, fire resistance in scorching, helmets/milk in toxic, soul wards in
 *       miasma, pearls/slow-falling in low-gravity/void).</li>
 *   <li>{@code relay_gate}: attuned {@code portal_key}s pointing to neighboring dimensions in
 *       this world so players can chain from dimension to dimension.</li>
 * </ul>
 */
public final class DimensionLootTables {

	public record TableSet(
			String loreArchive,
			String explorerMap,
			String survivalCache,
			String relayGate
	) {
		public static final TableSet VANILLA_DEFAULT = new TableSet(
				"minecraft:chests/stronghold_library",
				"minecraft:chests/shipwreck_map",
				"minecraft:chests/simple_dungeon",
				"minecraft:chests/end_city_treasure"
		);
	}

	private DimensionLootTables() {}

	public static Identifier explorerTargetsTag(String dimensionPath) {
		return modId("explorer_targets/" + dimensionPath);
	}

	public static TableSet registerForDimension(
			RuntimeResourcePack rrp,
			String dimensionPath,
			String displayName,
			WorldArchetype archetype,
			TerrainSelection terrain,
			DimensionEnvironment.Effects effects,
			CivilizationSystem.History history,
			int portalIndex,
			int totalDimensions
	) {
		return registerForDimension(
				rrp, dimensionPath, displayName, archetype, terrain, effects, history, portalIndex, totalDimensions, null
		);
	}

	public static TableSet registerForDimension(
			RuntimeResourcePack rrp,
			String dimensionPath,
			String displayName,
			WorldArchetype archetype,
			TerrainSelection terrain,
			DimensionEnvironment.Effects effects,
			CivilizationSystem.History history,
			int portalIndex,
			int totalDimensions,
			String mineralSignature
	) {
		String loreId = MOD_ID + ":chests/" + dimensionPath + "/lore_archive";
		String mapId = MOD_ID + ":chests/" + dimensionPath + "/explorer_map";
		String survivalId = MOD_ID + ":chests/" + dimensionPath + "/survival_cache";
		String relayId = MOD_ID + ":chests/" + dimensionPath + "/relay_gate";

		writeJson(rrp, "loot_table/chests/" + dimensionPath + "/lore_archive",
				loreArchiveJson(displayName, archetype, terrain, effects, history, mineralSignature));
		writeJson(rrp, "loot_table/chests/" + dimensionPath + "/explorer_map",
				explorerMapJson(dimensionPath, displayName));
		writeJson(rrp, "loot_table/chests/" + dimensionPath + "/survival_cache",
				survivalCacheJson(terrain, effects));
		writeJson(rrp, "loot_table/chests/" + dimensionPath + "/relay_gate",
				relayGateJson(portalIndex, totalDimensions));

		return new TableSet(loreId, mapId, survivalId, relayId);
	}

	private static String loreArchiveJson(
			String displayName,
			WorldArchetype archetype,
			TerrainSelection terrain,
			DimensionEnvironment.Effects effects,
			CivilizationSystem.History history,
			String mineralSignature
	) {
		String title = truncate("Chronicle: " + displayName, 32);
		String author = (history != null && !history.homeCivilization().isBlank())
				? truncate("Archivist of " + history.homeCivilization(), 32)
				: "Planar Cartographer";

		List<String> pages = buildLorePages(displayName, archetype, terrain, effects, history, mineralSignature);
		StringBuilder pagesJson = new StringBuilder();
		for (int i = 0; i < pages.size(); i++) {
			if (i > 0) pagesJson.append(",\n");
			pagesJson.append("                  ").append(jsonString(pages.get(i)));
		}

		return """
				{
				  "type": "minecraft:chest",
				  "pools": [
				    {
				      "rolls": 1,
				      "entries": [
				        {
				          "type": "minecraft:item",
				          "name": "minecraft:written_book",
				          "modifier": [
				            {
				              "type": "minecraft:set_components",
				              "components": {
				                "minecraft:written_book_content": {
				                  "title": %s,
				                  "author": %s,
				                  "generation": 1,
				                  "resolved": true,
				                  "pages": [
				%s
				                  ]
				                }
				              }
				            }
				          ]
				        }
				      ]
				    },
				    {
				      "rolls": { "type": "minecraft:uniform", "min": 2, "max": 4 },
				      "entries": [
				        { "type": "minecraft:item", "name": "minecraft:book", "weight": 6, "modifier": { "type": "minecraft:set_count", "count": { "type": "minecraft:uniform", "min": 1, "max": 3 } } },
				        { "type": "minecraft:item", "name": "minecraft:paper", "weight": 5, "modifier": { "type": "minecraft:set_count", "count": { "type": "minecraft:uniform", "min": 3, "max": 7 } } },
				        { "type": "minecraft:item", "name": "minecraft:amethyst_shard", "weight": 3, "modifier": { "type": "minecraft:set_count", "count": { "type": "minecraft:uniform", "min": 1, "max": 4 } } },
				        { "type": "minecraft:item", "name": "minecraft:book", "weight": 2, "modifier": { "type": "minecraft:enchant_randomly", "options": "#minecraft:on_random_loot" } },
				        { "type": "minecraft:item", "name": "%s:portal_key", "weight": 2 }
				      ]
				    }
				  ]
				}
				""".formatted(jsonString(title), jsonString(author), pagesJson, MOD_ID);
	}

	private static List<String> buildLorePages(
			String displayName,
			WorldArchetype archetype,
			TerrainSelection terrain,
			DimensionEnvironment.Effects effects,
			CivilizationSystem.History history,
			String mineralSignature
	) {
		List<String> pages = new ArrayList<>();

		// Page 1: Geography & Atmospheric survey
		String shapeName = humanize(terrain.shape().name());
		StringBuilder page1 = new StringBuilder();
		page1.append("FIELD SURVEY: ").append(displayName).append("\n\n");
		page1.append("Class: ").append(archetype.displayName()).append("\n");
		page1.append("Topology: ").append(shapeName).append("\n");
		if (effects.lowGravity()) {
			page1.append("Gravity: Light (").append(String.format(Locale.ROOT, "%.2fx", effects.gravityScale())).append(")\n");
		} else if (effects.highGravity()) {
			page1.append("Gravity: Heavy (").append(String.format(Locale.ROOT, "%.2fx", effects.gravityScale())).append(")\n");
		} else {
			page1.append("Gravity: Standard\n");
		}
		if (effects.hazard() != DimensionEnvironment.Hazard.NONE) {
			page1.append("Hazard: ").append(humanize(effects.hazard().name())).append("\n");
		}
		if (effects.boon() != DimensionEnvironment.Boon.NONE) {
			page1.append("Phenomenon: ").append(humanize(effects.boon().name())).append("\n");
		}
		if (mineralSignature != null && !mineralSignature.isBlank()) {
			page1.append("Minerals: ").append(mineralSignature).append("\n");
		}
		pages.add(page1.toString());

		// Page 2: Civilization record
		StringBuilder page2 = new StringBuilder();
		if (history == null || !history.hasCivilizationInfluence()) {
			page2.append("HISTORICAL RECORD\n\n");
			page2.append("No major empire ever settled this realm. Only scattered cairns, ");
			page2.append("ancient waystones, and forgotten ruins endure beneath its skies.");
		} else {
			page2.append("CIVILIZATION RECORD\n\n");
			if (!history.homeCivilization().isBlank()) {
				page2.append("Founders: ").append(history.homeCivilization()).append("\n");
				page2.append("Era Tier: ").append(history.effectiveTechLevel()).append(" / 5\n");
			} else {
				page2.append("Status: Outer Frontier Colony\n");
				page2.append("Era Tier: ").append(history.effectiveTechLevel()).append(" / 5\n");
			}
			if (history.isDead()) {
				page2.append("Fate: Extinct. Only shattered walls and silent vaults remain.");
			} else if (history.isAbandoned()) {
				page2.append("Fate: Abandoned. Settlements stand weathered and empty.");
			} else if (history.isCorrupted()) {
				page2.append("Fate: Blighted by planar corruption. Quarantine wards raised.");
			} else if (history.isCivilized()) {
				page2.append("Fate: Thriving. Active settlements and watchtowers persist.");
			}
		}
		pages.add(page2.toString());

		// Page 3: Planar network / neighboring influences
		if (history != null && !history.influences().isEmpty()) {
			StringBuilder page3 = new StringBuilder();
			page3.append("PLANAR CONTACTS\n\n");
			page3.append("Known realms reaching ").append(displayName).append(":\n");
			int shown = 0;
			for (Map.Entry<String, Double> entry : history.influences().entrySet()) {
				if (shown++ >= 5) break;
				int pct = (int) Math.round(entry.getValue() * 100.0);
				page3.append("- ").append(entry.getKey()).append(" (").append(pct).append("%)\n");
			}
			page3.append("\nSeek Relay Gates to cross directly to neighboring realms.");
			pages.add(page3.toString());
		}

		return pages;
	}

	private static String explorerMapJson(String dimensionPath, String displayName) {
		String mapTitle = truncate("Expedition Map: " + displayName, 48);
		return """
				{
				  "type": "minecraft:chest",
				  "pools": [
				    {
				      "rolls": 1,
				      "entries": [
				        {
				          "type": "minecraft:item",
				          "name": "minecraft:map",
				          "modifier": [
				            {
				              "type": "minecraft:exploration_map",
				              "destination": "#%s",
				              "decoration": "minecraft:red_x",
				              "zoom": 2,
				              "search_radius": 75,
				              "skip_existing_chunks": false
				            },
				            {
				              "type": "minecraft:set_name",
				              "target": "item_name",
				              "name": %s
				            }
				          ]
				        }
				      ]
				    },
				    {
				      "rolls": { "type": "minecraft:uniform", "min": 2, "max": 4 },
				      "entries": [
				        { "type": "minecraft:item", "name": "minecraft:compass", "weight": 3 },
				        { "type": "minecraft:item", "name": "minecraft:spyglass", "weight": 2 },
				        { "type": "minecraft:item", "name": "minecraft:paper", "weight": 6, "modifier": { "type": "minecraft:set_count", "count": { "type": "minecraft:uniform", "min": 2, "max": 6 } } },
				        { "type": "minecraft:item", "name": "minecraft:gold_ingot", "weight": 3, "modifier": { "type": "minecraft:set_count", "count": { "type": "minecraft:uniform", "min": 1, "max": 4 } } },
				        { "type": "minecraft:item", "name": "%s:portal_key", "weight": 2 }
				      ]
				    }
				  ]
				}
				""".formatted(explorerTargetsTag(dimensionPath), jsonString(mapTitle), MOD_ID);
	}

	private static String survivalCacheJson(TerrainSelection terrain, DimensionEnvironment.Effects effects) {
		List<String> specialEntries = new ArrayList<>();
		switch (effects.hazard()) {
			case FREEZING -> {
				specialEntries.add("""
						        { "type": "minecraft:item", "name": "minecraft:leather_chestplate", "weight": 4 }""");
				specialEntries.add("""
						        { "type": "minecraft:item", "name": "minecraft:leather_boots", "weight": 4 }""");
				specialEntries.add("""
						        { "type": "minecraft:item", "name": "minecraft:campfire", "weight": 4, "modifier": { "type": "minecraft:set_count", "count": { "type": "minecraft:uniform", "min": 1, "max": 2 } } }""");
				specialEntries.add("""
						        { "type": "minecraft:item", "name": "minecraft:coal", "weight": 5, "modifier": { "type": "minecraft:set_count", "count": { "type": "minecraft:uniform", "min": 4, "max": 10 } } }""");
			}
			case SCORCHING -> {
				specialEntries.add(potionEntry("minecraft:fire_resistance", 5));
				specialEntries.add("""
						        { "type": "minecraft:item", "name": "minecraft:water_bucket", "weight": 4 }""");
				specialEntries.add("""
						        { "type": "minecraft:item", "name": "minecraft:obsidian", "weight": 3, "modifier": { "type": "minecraft:set_count", "count": { "type": "minecraft:uniform", "min": 2, "max": 5 } } }""");
			}
			case TOXIC -> {
				specialEntries.add("""
						        { "type": "minecraft:item", "name": "minecraft:iron_helmet", "weight": 4 }""");
				specialEntries.add(potionEntry("minecraft:water_breathing", 4));
				specialEntries.add("""
						        { "type": "minecraft:item", "name": "minecraft:milk_bucket", "weight": 4 }""");
				specialEntries.add("""
						        { "type": "minecraft:item", "name": "minecraft:honey_bottle", "weight": 4, "modifier": { "type": "minecraft:set_count", "count": { "type": "minecraft:uniform", "min": 1, "max": 3 } } }""");
			}
			case MIASMA -> {
				specialEntries.add("""
						        { "type": "minecraft:item", "name": "minecraft:soul_lantern", "weight": 5, "modifier": { "type": "minecraft:set_count", "count": { "type": "minecraft:uniform", "min": 2, "max": 4 } } }""");
				specialEntries.add("""
						        { "type": "minecraft:item", "name": "minecraft:soul_campfire", "weight": 4 }""");
				specialEntries.add("""
						        { "type": "minecraft:item", "name": "minecraft:golden_apple", "weight": 3 }""");
				specialEntries.add("""
						        { "type": "minecraft:item", "name": "minecraft:milk_bucket", "weight": 3 }""");
			}
			case THIN_AIR -> {
				specialEntries.add("""
						        { "type": "minecraft:item", "name": "minecraft:iron_helmet", "weight": 4 }""");
				specialEntries.add(potionEntry("minecraft:water_breathing", 5));
				specialEntries.add("""
						        { "type": "minecraft:item", "name": "minecraft:golden_carrot", "weight": 4, "modifier": { "type": "minecraft:set_count", "count": { "type": "minecraft:uniform", "min": 2, "max": 5 } } }""");
			}
			case PRESSURE -> {
				specialEntries.add(potionEntry("minecraft:water_breathing", 5));
				specialEntries.add(potionEntry("minecraft:night_vision", 4));
				specialEntries.add("""
						        { "type": "minecraft:item", "name": "minecraft:turtle_helmet", "weight": 2 }""");
				specialEntries.add("""
						        { "type": "minecraft:item", "name": "minecraft:magma_block", "weight": 4, "modifier": { "type": "minecraft:set_count", "count": { "type": "minecraft:uniform", "min": 2, "max": 5 } } }""");
			}
			case SPORE_BLIGHT -> {
				specialEntries.add("""
						        { "type": "minecraft:item", "name": "minecraft:iron_helmet", "weight": 4 }""");
				specialEntries.add("""
						        { "type": "minecraft:item", "name": "minecraft:honey_bottle", "weight": 5, "modifier": { "type": "minecraft:set_count", "count": { "type": "minecraft:uniform", "min": 2, "max": 4 } } }""");
				specialEntries.add("""
						        { "type": "minecraft:item", "name": "minecraft:milk_bucket", "weight": 4 }""");
				specialEntries.add("""
						        { "type": "minecraft:item", "name": "minecraft:mushroom_stew", "weight": 3 }""");
			}
			case NONE -> {
				specialEntries.add("""
						        { "type": "minecraft:item", "name": "minecraft:iron_ingot", "weight": 4, "modifier": { "type": "minecraft:set_count", "count": { "type": "minecraft:uniform", "min": 2, "max": 5 } } }""");
				specialEntries.add("""
						        { "type": "minecraft:item", "name": "minecraft:lantern", "weight": 4, "modifier": { "type": "minecraft:set_count", "count": { "type": "minecraft:uniform", "min": 1, "max": 3 } } }""");
			}
		}

		if (effects.lowGravity() || switch (terrain.shape()) {
			case VOID, FLOATING_ISLANDS, FRAGMENTED, PLANETOIDS, CLOUD_SEA -> true;
			default -> false;
		}) {
			specialEntries.add(potionEntry("minecraft:slow_falling", 4));
			specialEntries.add("""
					        { "type": "minecraft:item", "name": "minecraft:ender_pearl", "weight": 4, "modifier": { "type": "minecraft:set_count", "count": { "type": "minecraft:uniform", "min": 1, "max": 3 } } }""");
		} else if (effects.highGravity()) {
			specialEntries.add(potionEntry("minecraft:leaping", 4));
			specialEntries.add("""
					        { "type": "minecraft:item", "name": "minecraft:golden_carrot", "weight": 4, "modifier": { "type": "minecraft:set_count", "count": { "type": "minecraft:uniform", "min": 2, "max": 5 } } }""");
		}

		switch (effects.boon()) {
			case LUCID -> {
				specialEntries.add("""
						        { "type": "minecraft:item", "name": "minecraft:amethyst_shard", "weight": 4, "modifier": { "type": "minecraft:set_count", "count": { "type": "minecraft:uniform", "min": 2, "max": 6 } } }""");
				specialEntries.add("""
						        { "type": "minecraft:item", "name": "minecraft:experience_bottle", "weight": 3, "modifier": { "type": "minecraft:set_count", "count": { "type": "minecraft:uniform", "min": 2, "max": 5 } } }""");
			}
			case VITALITY -> {
				specialEntries.add("""
						        { "type": "minecraft:item", "name": "minecraft:glistering_melon_slice", "weight": 4, "modifier": { "type": "minecraft:set_count", "count": { "type": "minecraft:uniform", "min": 2, "max": 5 } } }""");
				specialEntries.add("""
						        { "type": "minecraft:item", "name": "minecraft:golden_apple", "weight": 2 }""");
			}
			case AETHERIAL -> {
				specialEntries.add("""
						        { "type": "minecraft:item", "name": "minecraft:wind_charge", "weight": 4, "modifier": { "type": "minecraft:set_count", "count": { "type": "minecraft:uniform", "min": 3, "max": 8 } } }""");
				specialEntries.add("""
						        { "type": "minecraft:item", "name": "minecraft:feather", "weight": 4, "modifier": { "type": "minecraft:set_count", "count": { "type": "minecraft:uniform", "min": 3, "max": 8 } } }""");
			}
			case TIDAL_GRACE -> {
				specialEntries.add("""
						        { "type": "minecraft:item", "name": "minecraft:prismarine_crystals", "weight": 4, "modifier": { "type": "minecraft:set_count", "count": { "type": "minecraft:uniform", "min": 2, "max": 6 } } }""");
				specialEntries.add("""
						        { "type": "minecraft:item", "name": "minecraft:nautilus_shell", "weight": 2 }""");
			}
			case CRYSTAL_CLARITY -> {
				specialEntries.add("""
						        { "type": "minecraft:item", "name": "minecraft:amethyst_shard", "weight": 5, "modifier": { "type": "minecraft:set_count", "count": { "type": "minecraft:uniform", "min": 3, "max": 7 } } }""");
				specialEntries.add("""
						        { "type": "minecraft:item", "name": "minecraft:glowstone_dust", "weight": 4, "modifier": { "type": "minecraft:set_count", "count": { "type": "minecraft:uniform", "min": 3, "max": 7 } } }""");
			}
			case NONE -> {
			}
		}

		return """
				{
				  "type": "minecraft:chest",
				  "pools": [
				    {
				      "rolls": { "type": "minecraft:uniform", "min": 2, "max": 3 },
				      "entries": [
				%s
				      ]
				    },
				    {
				      "rolls": { "type": "minecraft:uniform", "min": 2, "max": 4 },
				      "entries": [
				        { "type": "minecraft:item", "name": "minecraft:bread", "weight": 6, "modifier": { "type": "minecraft:set_count", "count": { "type": "minecraft:uniform", "min": 2, "max": 5 } } },
				        { "type": "minecraft:item", "name": "minecraft:cooked_beef", "weight": 4, "modifier": { "type": "minecraft:set_count", "count": { "type": "minecraft:uniform", "min": 1, "max": 4 } } },
				        { "type": "minecraft:item", "name": "minecraft:torch", "weight": 6, "modifier": { "type": "minecraft:set_count", "count": { "type": "minecraft:uniform", "min": 4, "max": 12 } } },
				        { "type": "minecraft:item", "name": "minecraft:iron_pickaxe", "weight": 2 },
				        { "type": "minecraft:item", "name": "minecraft:spyglass", "weight": 2 }
				      ]
				    }
				  ]
				}
				""".formatted(String.join(",\n", specialEntries));
	}

	private static String relayGateJson(int portalIndex, int totalDimensions) {
		List<Integer> targets = new ArrayList<>();
		if (totalDimensions <= 1) {
			targets.add(0);
		} else {
			targets.add((portalIndex + 1) % totalDimensions);
			if (totalDimensions >= 3) {
				targets.add((portalIndex + 2) % totalDimensions);
			}
		}

		StringBuilder keyEntries = new StringBuilder();
		for (int i = 0; i < targets.size(); i++) {
			if (i > 0) keyEntries.append(",\n");
			keyEntries.append("""
					        {
					          "type": "minecraft:item",
					          "name": "%s:portal_key",
					          "weight": 1,
					          "modifier": {
					            "type": "minecraft:set_components",
					            "components": {
					              "%s:portal_index": %d
					            }
					          }
					        }""".formatted(MOD_ID, MOD_ID, targets.get(i)));
		}

		return """
				{
				  "type": "minecraft:chest",
				  "pools": [
				    {
				      "rolls": 1,
				      "entries": [
				%s
				      ]
				    },
				    {
				      "rolls": { "type": "minecraft:uniform", "min": 2, "max": 4 },
				      "entries": [
				        { "type": "minecraft:item", "name": "%s:portal_key", "weight": 4 },
				        { "type": "minecraft:item", "name": "%s:ring_socket", "weight": 3, "modifier": { "type": "minecraft:set_count", "count": { "type": "minecraft:uniform", "min": 2, "max": 4 } } },
				        { "type": "minecraft:item", "name": "minecraft:amethyst_shard", "weight": 5, "modifier": { "type": "minecraft:set_count", "count": { "type": "minecraft:uniform", "min": 2, "max": 6 } } },
				        { "type": "minecraft:item", "name": "minecraft:ender_pearl", "weight": 4, "modifier": { "type": "minecraft:set_count", "count": { "type": "minecraft:uniform", "min": 1, "max": 3 } } },
				        { "type": "minecraft:item", "name": "minecraft:crying_obsidian", "weight": 3, "modifier": { "type": "minecraft:set_count", "count": { "type": "minecraft:uniform", "min": 2, "max": 5 } } }
				      ]
				    }
				  ]
				}
				""".formatted(keyEntries, MOD_ID, MOD_ID);
	}

	private static String potionEntry(String potionId, int weight) {
		return """
				        {
				          "type": "minecraft:item",
				          "name": "minecraft:potion",
				          "weight": %d,
				          "modifier": {
				            "type": "minecraft:set_components",
				            "components": {
				              "minecraft:potion_contents": {
				                "potion": "%s"
				              }
				            }
				          }
				        }""".formatted(weight, potionId);
	}

	private static void writeJson(RuntimeResourcePack rrp, String path, String json) {
		rrp.addResource(PackType.SERVER_DATA, modId(path + ".json"), json.getBytes(StandardCharsets.UTF_8));
	}

	private static String humanize(String enumName) {
		String[] parts = enumName.toLowerCase(Locale.ROOT).split("_");
		StringBuilder sb = new StringBuilder();
		for (int i = 0; i < parts.length; i++) {
			if (parts[i].isEmpty()) continue;
			if (i > 0) sb.append(' ');
			sb.append(Character.toUpperCase(parts[i].charAt(0))).append(parts[i].substring(1));
		}
		return sb.toString();
	}

	private static String truncate(String text, int maxLen) {
		if (text == null) return "";
		return text.length() <= maxLen ? text : text.substring(0, maxLen);
	}

	private static String jsonString(String value) {
		StringBuilder sb = new StringBuilder(value.length() + 2).append('"');
		for (int i = 0; i < value.length(); i++) {
			char c = value.charAt(i);
			switch (c) {
				case '"' -> sb.append("\\\"");
				case '\\' -> sb.append("\\\\");
				case '\n' -> sb.append("\\n");
				case '\r' -> sb.append("\\r");
				case '\t' -> sb.append("\\t");
				default -> sb.append(c);
			}
		}
		return sb.append('"').toString();
	}
}
