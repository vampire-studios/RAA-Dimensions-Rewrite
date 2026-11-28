package net.vampirestudios.geogenesis_dimensions.structure.niche;

import net.vampirestudios.geogenesis_dimensions.structure.LandmarkDefinition;
import net.vampirestudios.geogenesis_dimensions.structure.LandmarkVariant;
import net.vampirestudios.geogenesis_dimensions.structure.PlacementGroup;
import net.vampirestudios.geogenesis_dimensions.structure.StructurePalette;
import net.vampirestudios.geogenesis_dimensions.structure.TemplateBuilder;
import net.vampirestudios.geogenesis_dimensions.structure.TerrainAdaptation;

import java.util.List;

import static net.vampirestudios.geogenesis_dimensions.structure.StructureBlocks.*;

/** Overgrown Druid Arch: mossy megalithic forest archway framing an ancient stone altar and flowering grove. */
public final class DruidArchStructure {

	public static final LandmarkDefinition DEFINITION = LandmarkDefinition.of(
			"druid_arch", "niche/druid_arches", PlacementGroup.WETLAND_FOREST, 5, 22,
			TerrainAdaptation.BEARD_THIN,
			List.of(
					LandmarkVariant.of("", 1, DruidArchStructure::buildDruidArchNbt)
			)
	);

	private DruidArchStructure() {}

	private static byte[] buildDruidArchNbt(StructurePalette p) {
		TemplateBuilder t = new TemplateBuilder(11, 10, 9);
		// Moss-draped ceremonial paving.
		for (int x = 1; x <= 9; x++) {
			for (int z = 1; z <= 7; z++) {
				if ((x + z) % 3 == 0) t.set(x, 0, z, vanillaBlock("moss_block"));
				else t.set(x, 0, z, p.foundation(x, 0, z));
			}
		}

		// Twin thick megalithic stone piers (x=1..2 and x=8..9) rising to a curved mossy arch.
		t.fill(1, 1, 3, 2, 6, 5, p::weathered);
		t.fill(8, 1, 3, 9, 6, 5, p::weathered);
		t.fill(2, 7, 3, 8, 8, 5, p::wall);
		t.fill(3, 8, 3, 7, 9, 5, vanillaBlock("moss_block"));
		t.set(5, 7, 4, p.accentChiseled());
		t.set(5, 6, 4, lantern(true));

		// Flowering azalea shrubs & mossy accents clinging to the piers.
		t.set(1, 7, 4, vanillaBlock("flowering_azalea"));
		t.set(9, 7, 4, vanillaBlock("azalea"));
		t.set(3, 1, 2, vanillaBlock("moss_block"));
		t.set(3, 2, 2, vanillaBlock("flowering_azalea"));
		t.set(7, 1, 6, vanillaBlock("moss_block"));
		t.set(7, 2, 6, vanillaBlock("azalea"));

		// Central druid offering stone & lore chest.
		t.set(5, 1, 4, p.accentPolished());
		t.set(5, 2, 4, candles(3, true));
		t.setChest(5, 1, 6, "north", p.loreLoot());
		return t.build();
	}
}
