package net.vampirestudios.geogenesis_dimensions.structure.civilization;

import net.vampirestudios.geogenesis_dimensions.structure.LandmarkDefinition;
import net.vampirestudios.geogenesis_dimensions.structure.LandmarkVariant;
import net.vampirestudios.geogenesis_dimensions.structure.PlacementGroup;
import net.vampirestudios.geogenesis_dimensions.structure.StructurePalette;
import net.vampirestudios.geogenesis_dimensions.structure.TemplateBuilder;
import net.vampirestudios.geogenesis_dimensions.structure.TerrainAdaptation;

import java.util.List;

import static net.vampirestudios.geogenesis_dimensions.structure.StructureBlocks.*;

/** Botanical Conservatory / Greenhouse (Tech 3): glass-vaulted stone conservatory with irrigated garden beds. */
public final class ConservatoryStructure {

	public static final LandmarkDefinition DEFINITION = LandmarkDefinition.of(
			"conservatory", "civilizations/conservatories", PlacementGroup.CIVILIZATION_CENTER, 3, 28,
			TerrainAdaptation.BEARD_BOX,
			List.of(
					LandmarkVariant.of("", 1, ConservatoryStructure::buildConservatoryNbt)
			)
	);

	private ConservatoryStructure() {}

	private static byte[] buildConservatoryNbt(StructurePalette p) {
		TemplateBuilder t = new TemplateBuilder(13, 10, 15);
		t.fill(0, 0, 0, 12, 0, 14, p::foundation);
		t.fill(1, 0, 1, 11, 0, 13, p::floor);

		// Low stone dwarf-walls + tall glass conservatory glazing.
		t.fill(1, 1, 1, 11, 2, 13, p::wall);
		t.fill(1, 3, 1, 11, 6, 13, vanillaBlock("glass"));
		t.clear(2, 1, 2, 10, 6, 12);
		for (int z : new int[] {1, 5, 9, 13}) {
			t.fill(1, 1, z, 1, 6, z, p.accentPolished());
			t.fill(11, 1, z, 11, 6, z, p.accentPolished());
		}
		// Arched glass barrel-vault roof.
		for (int z = 1; z <= 13; z++) {
			boolean rib = (z == 1 || z == 5 || z == 9 || z == 13);
			t.set(2, 7, z, rib ? p.accentBricks() : vanillaBlock("glass"));
			t.set(10, 7, z, rib ? p.accentBricks() : vanillaBlock("glass"));
			t.set(3, 8, z, rib ? p.accentBricks() : vanillaBlock("glass"));
			t.set(9, 8, z, rib ? p.accentBricks() : vanillaBlock("glass"));
			t.fill(4, 9, z, 8, 9, z, rib ? p.accentBricks() : vanillaBlock("glass"));
		}

		// North entrance doorway.
		t.clear(6, 1, 1, 6, 3, 1);
		t.setDoor(6, 1, 1, half -> p.door("south", half, "left"));

		// Central irrigation channel & moss/azalea botanical planter beds.
		for (int z = 3; z <= 11; z++) {
			t.set(6, 0, z, water());
		}
		for (int x : new int[] {3, 4, 8, 9}) {
			for (int z = 3; z <= 11; z++) {
				t.set(x, 1, z, vanillaBlock("moss_block"));
				if ((x + z) % 3 == 0) {
					t.set(x, 2, z, vanillaBlock("flowering_azalea"));
				} else if ((x + z) % 3 == 1) {
					t.set(x, 2, z, vanillaBlock("azalea"));
				}
			}
		}
		t.set(6, 8, 7, vanillaBlock("spore_blossom"));
		t.set(6, 7, 4, lantern(true));
		t.set(6, 7, 10, lantern(true));

		// Botanist's bench & supply chest at the south apse.
		t.set(3, 1, 12, vanillaBlock("brewing_stand"));
		t.set(9, 1, 12, vanillaBlock("composter", "level", "5"));
		t.setChest(6, 1, 12, "north", "minecraft:chests/village/village_plains_house");
		return t.build();
	}
}
