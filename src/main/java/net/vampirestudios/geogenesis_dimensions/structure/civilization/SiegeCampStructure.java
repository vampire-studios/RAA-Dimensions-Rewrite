package net.vampirestudios.geogenesis_dimensions.structure.civilization;

import net.vampirestudios.geogenesis_dimensions.structure.LandmarkDefinition;
import net.vampirestudios.geogenesis_dimensions.structure.LandmarkVariant;
import net.vampirestudios.geogenesis_dimensions.structure.PlacementGroup;
import net.vampirestudios.geogenesis_dimensions.structure.StructurePalette;
import net.vampirestudios.geogenesis_dimensions.structure.TemplateBuilder;
import net.vampirestudios.geogenesis_dimensions.structure.TerrainAdaptation;

import java.util.List;

import static net.vampirestudios.geogenesis_dimensions.structure.StructureBlocks.*;

/**
 * Siege Camp / Petrified Battlefield (CORRUPTED / DEAD / ABANDONED):
 * shattered wooden barricades, a standing timber siege frame, scorched ground, and abandoned armory crates.
 */
public final class SiegeCampStructure {

	public static final LandmarkDefinition DEFINITION = LandmarkDefinition.of(
			"siege_camp", "civilizations/siege_camps", PlacementGroup.CIVILIZATION_RUIN, 5, 28,
			TerrainAdaptation.BEARD_THIN,
			List.of(
					LandmarkVariant.of("", 1, SiegeCampStructure::buildSiegeCampNbt)
			)
	);

	private SiegeCampStructure() {}

	private static byte[] buildSiegeCampNbt(StructurePalette p) {
		TemplateBuilder t = new TemplateBuilder(15, 12, 15);
		// Scarred battlefield earthwork with scattered rubble.
		for (int x = 1; x <= 13; x++) {
			for (int z = 1; z <= 13; z++) {
				if ((x + z * 3) % 5 != 0) {
					t.set(x, 0, z, StructurePalette.pattern(x, 0, z, 4) == 0 ? p.accentBricks() : p.foundation(x, 0, z));
				}
			}
		}

		// Forward sharpened-log & plank siege barricades along z=2.
		for (int x = 2; x <= 12; x++) {
			if (x == 7) continue;
			t.set(x, 1, 2, (x % 2 == 0) ? p.log("y") : p.planks());
			t.set(x, 2, 2, (x % 3 == 0) ? p.fence(false, false, false, false) : p.woodSlab("bottom"));
		}

		// Timber trebuchet / siege engine silhouette in the center-west (x=3..7, z=6..11).
		t.fill(3, 1, 6, 7, 1, 11, p.planks());
		t.fill(3, 2, 8, 3, 7, 8, p.log("y"));
		t.fill(7, 2, 8, 7, 7, 8, p.log("y"));
		t.fill(3, 7, 8, 7, 7, 8, p.strippedLog("x"));
		// Diagonal throwing arm & counterweight basket.
		for (int i = 0; i < 6; i++) {
			t.set(5, 5 + i, 10 - i, p.strippedLog("z"));
		}
		t.fill(4, 2, 10, 6, 4, 11, p.accentPolished());
		// Stacked boulder ammunition pile.
		t.set(2, 1, 11, p.stone());
		t.set(2, 1, 12, p.stone());
		t.set(3, 1, 12, p.stone());
		t.set(2, 2, 12, p.stone());

		// Tattered command canopy & abandoned weapon crates on the east side.
		for (int[] post : new int[][] {{9, 7}, {13, 7}, {9, 12}, {13, 12}}) {
			t.fill(post[0], 1, post[1], post[0], 4, post[1], p.log("y"));
		}
		for (int x = 9; x <= 13; x++) {
			for (int z = 7; z <= 12; z++) {
				if ((x + z) % 4 != 0) t.set(x, 5, z, woolSlab(p.textileColor(), "bottom"));
			}
		}
		t.set(11, 1, 8, vanillaBlock("anvil", "facing", "north"));
		t.set(12, 1, 8, vanillaBlock("grindstone", "face", "floor", "facing", "west"));
		t.setBarrel(10, 1, 11, "minecraft:chests/village/village_weaponsmith");
		t.setChest(12, 1, 11, "north", "minecraft:chests/pillager_outpost");
		t.set(8, 1, 5, campfire(false));
		t.set(10, 1, 4, skull(10));
		t.set(5, 1, 4, skull(3));
		t.set(9, 4, 7, soulLantern(true));
		return t.build();
	}
}
