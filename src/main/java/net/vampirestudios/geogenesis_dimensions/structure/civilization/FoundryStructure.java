package net.vampirestudios.geogenesis_dimensions.structure.civilization;

import net.vampirestudios.geogenesis_dimensions.structure.LandmarkDefinition;
import net.vampirestudios.geogenesis_dimensions.structure.LandmarkVariant;
import net.vampirestudios.geogenesis_dimensions.structure.PlacementGroup;
import net.vampirestudios.geogenesis_dimensions.structure.StructurePalette;
import net.vampirestudios.geogenesis_dimensions.structure.TemplateBuilder;
import net.vampirestudios.geogenesis_dimensions.structure.TerrainAdaptation;

import java.util.List;

import static net.vampirestudios.geogenesis_dimensions.structure.StructureBlocks.*;

/** Civic Foundry (Tech 3): brick-and-stone smithy workshop with tall furnace chimney and quenching trough. */
public final class FoundryStructure {

	public static final LandmarkDefinition DEFINITION = LandmarkDefinition.of(
			"foundry", "civilizations/foundries", PlacementGroup.CIVILIZATION_OUTPOST, 4, 26,
			TerrainAdaptation.BEARD_BOX,
			List.of(
					LandmarkVariant.of("", 1, FoundryStructure::buildFoundryNbt)
			)
	);

	private FoundryStructure() {}

	private static byte[] buildFoundryNbt(StructurePalette p) {
		TemplateBuilder t = new TemplateBuilder(13, 13, 11);
		t.fill(0, 0, 0, 12, 0, 10, p::foundation);
		t.fill(1, 0, 1, 11, 0, 9, p::floor);

		// Heavy stone workshop shell with wide front forge opening.
		t.fill(1, 1, 1, 11, 5, 9, p::wall);
		t.clear(2, 1, 2, 10, 5, 8);
		t.clear(5, 1, 1, 7, 3, 1);
		for (int x : new int[] {3, 9}) {
			t.fill(x, 2, 1, x, 3, 1, ironBars());
		}

		// Sloped roof & tall brick chimney stack on the east wall.
		t.fill(0, 6, 0, 12, 6, 10, p.accentBricks());
		t.fill(2, 7, 2, 10, 7, 8, p.bricks());
		t.fill(9, 1, 6, 11, 12, 8, p.accentBricks());
		t.clear(10, 1, 7, 10, 12, 7);
		t.set(10, 1, 7, lava());
		t.set(9, 2, 7, ironBars());
		t.set(9, 3, 7, ironBars());

		// Smelting & smithing stations.
		t.set(9, 1, 3, vanillaBlock("blast_furnace", "facing", "west", "lit", "true"));
		t.set(9, 1, 4, vanillaBlock("blast_furnace", "facing", "west", "lit", "true"));
		t.set(9, 1, 5, vanillaBlock("furnace", "facing", "west", "lit", "false"));
		// Quenching water trough.
		t.fill(2, 1, 6, 2, 1, 8, p.accentPolished());
		t.set(2, 1, 7, water());
		t.set(4, 1, 7, facing("anvil", "north"));
		t.set(5, 1, 7, vanillaBlock("smithing_table"));
		t.set(6, 1, 7, vanillaBlock("grindstone", "face", "floor", "facing", "north"));
		t.set(2, 1, 3, vanillaBlock("coal_block"));
		t.set(2, 1, 4, vanillaBlock("raw_iron_block"));
		t.setChest(3, 1, 8, "north", "minecraft:chests/village/village_weaponsmith");
		t.setBarrel(4, 1, 8, "minecraft:chests/village/village_armorer");
		t.set(6, 5, 5, lantern(true));
		return t.build();
	}
}
