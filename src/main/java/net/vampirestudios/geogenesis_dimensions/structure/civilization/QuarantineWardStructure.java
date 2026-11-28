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
 * Quarantine Ward / Blighted Gate (CORRUPTED / DEAD / ABANDONED):
 * barricaded stone checkpoint with iron-bar containment gates, warning braziers, and apothecary supplies.
 */
public final class QuarantineWardStructure {

	public static final LandmarkDefinition DEFINITION = LandmarkDefinition.of(
			"quarantine_ward", "civilizations/quarantine_wards", PlacementGroup.CIVILIZATION_RUIN, 5, 28,
			TerrainAdaptation.BEARD_BOX,
			List.of(
					LandmarkVariant.of("", 1, QuarantineWardStructure::buildQuarantineWardNbt)
			)
	);

	private QuarantineWardStructure() {}

	private static byte[] buildQuarantineWardNbt(StructurePalette p) {
		TemplateBuilder t = new TemplateBuilder(15, 9, 13);
		t.fill(0, 0, 0, 14, 0, 12, p::foundation);
		t.fill(1, 0, 1, 13, 0, 11, p::floor);

		// Twin flanking checkpoint guardhouses connected by a barricaded central gate wall.
		t.fill(1, 1, 2, 4, 5, 10, p::weathered);
		t.clear(2, 1, 3, 3, 4, 9);
		t.fill(10, 1, 2, 13, 5, 10, p::weathered);
		t.clear(11, 1, 3, 12, 4, 9);
		t.fill(1, 6, 2, 4, 6, 10, p.accentBricks());
		t.fill(10, 6, 2, 13, 6, 10, p.accentBricks());

		// Central quarantine barrier wall with iron-bar portcullis & warning bridge overhead.
		t.fill(5, 5, 5, 9, 6, 7, p.accentPolished());
		for (int x = 5; x <= 9; x++) {
			if (x != 7) t.fill(x, 1, 6, x, 4, 6, ironBars());
			else t.fill(x, 3, 6, x, 4, 6, ironBars());
		}
		// Timber & stone roadblock barricades in front of the gate.
		t.set(5, 1, 3, p.strippedLog("x"));
		t.set(6, 1, 3, p.fence(false, true, false, true));
		t.set(8, 1, 3, p.strippedLog("x"));
		t.set(9, 1, 3, p.stone());

		// Warning soul-fire braziers atop gate pylons.
		t.set(4, 7, 5, p.accentChiseled());
		t.set(4, 8, 5, soulCampfire(true));
		t.set(10, 7, 5, p.accentChiseled());
		t.set(10, 8, 5, soulCampfire(true));

		// Side doorways & abandoned apothecary/quarantine interior.
		t.clear(4, 1, 8, 4, 3, 8);
		t.clear(10, 1, 8, 10, 3, 8);
		t.set(2, 1, 4, vanillaBlock("brewing_stand"));
		t.set(2, 1, 5, vanillaBlock("water_cauldron", "level", "2"));
		t.set(2, 4, 9, vanillaBlock("cobweb"));
		t.setChest(2, 1, 9, "east", p.survivalLoot());
		t.setBed(12, 1, 4, "south", "gray");
		t.set(11, 1, 9, skull(4));
		t.setBarrel(12, 1, 9, "minecraft:chests/simple_dungeon");
		t.set(7, 4, 5, soulLantern(true));
		t.set(7, 4, 7, soulLantern(true));
		return t.build();
	}
}
