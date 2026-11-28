package net.vampirestudios.geogenesis_dimensions.structure.niche;

import net.vampirestudios.geogenesis_dimensions.structure.LandmarkDefinition;
import net.vampirestudios.geogenesis_dimensions.structure.LandmarkVariant;
import net.vampirestudios.geogenesis_dimensions.structure.PlacementGroup;
import net.vampirestudios.geogenesis_dimensions.structure.StructurePalette;
import net.vampirestudios.geogenesis_dimensions.structure.TemplateBuilder;
import net.vampirestudios.geogenesis_dimensions.structure.TerrainAdaptation;

import java.util.List;

import static net.vampirestudios.geogenesis_dimensions.structure.StructureBlocks.*;

/** Ice-Locked Cairn Tomb: frosted packed-ice and masonry burial barrow housing a frozen crypt. */
public final class IceCairnTombStructure {

	public static final LandmarkDefinition DEFINITION = LandmarkDefinition.of(
			"ice_cairn_tomb", "niche/ice_cairn_tombs", PlacementGroup.CLIMATE, 5, 24,
			TerrainAdaptation.BEARD_BOX,
			List.of(
					LandmarkVariant.of("", 1, IceCairnTombStructure::buildIceCairnNbt)
			)
	).withSpawnOverrides(net.vampirestudios.geogenesis_dimensions.structure.StructureJson.SpawnOverride.pieceMonsters(
			new net.vampirestudios.geogenesis_dimensions.structure.StructureJson.MobSpawn("minecraft:stray", 6, 1, 2)
	));

	private IceCairnTombStructure() {}

	private static byte[] buildIceCairnNbt(StructurePalette p) {
		TemplateBuilder t = new TemplateBuilder(13, 9, 13);
		int cx = 6;
		int cz = 6;

		// Domed frozen cairn shell made of snow, packed ice, and weathered masonry.
		for (int y = 0; y <= 7; y++) {
			double radius = 5.8 - y * 0.68;
			for (int x = 0; x < 13; x++) {
				for (int z = 0; z < 13; z++) {
					double d = Math.hypot(x - cx, z - cz);
					if (d <= radius) {
						if (y == 0) {
							t.set(x, 0, z, d <= 3.5 ? p.floor(x, 0, z) : p.foundation(x, 0, z));
						} else if (d >= radius - 1.35) {
							int pick = StructurePalette.pattern(x, y, z, 5);
							t.set(x, y, z, pick == 0 ? vanillaBlock("packed_ice")
									: (pick == 1 ? vanillaBlock("snow_block") : p.weathered(x, y, z)));
						} else {
							t.set(x, y, z, AIR);
						}
					}
				}
			}
		}

		// Crown ice spire & standing guard stones.
		t.set(cx, 7, cz, vanillaBlock("blue_ice"));
		t.set(cx, 8, cz, p.accentChiseled());

		// Carved north crypt doorway.
		t.clear(5, 1, 0, 7, 3, 3);
		t.fill(4, 1, 1, 4, 4, 1, p.accentPolished());
		t.fill(8, 1, 1, 8, 4, 1, p.accentPolished());
		t.fill(4, 4, 1, 8, 4, 1, p.accentBricks());
		t.set(4, 5, 1, soulLantern(false));
		t.set(8, 5, 1, soulLantern(false));

		// Interior frozen bier encased in packed ice, warrior chest, and skulls.
		t.fill(5, 1, 6, 7, 1, 8, p.accentPolished());
		t.set(6, 2, 7, vanillaBlock("packed_ice"));
		t.set(6, 2, 6, skull(0));
		t.set(4, 1, 7, candles(3, true));
		t.set(8, 1, 7, candles(3, true));
		t.setChest(6, 1, 9, "north", "minecraft:chests/igloo_chest");
		t.set(6, 5, 6, soulLantern(true));
		return t.build();
	}
}
