package net.vampirestudios.geogenesis_dimensions.structure.niche;

import net.vampirestudios.geogenesis_dimensions.structure.LandmarkDefinition;
import net.vampirestudios.geogenesis_dimensions.structure.LandmarkVariant;
import net.vampirestudios.geogenesis_dimensions.structure.PlacementGroup;
import net.vampirestudios.geogenesis_dimensions.structure.StructurePalette;
import net.vampirestudios.geogenesis_dimensions.structure.TemplateBuilder;
import net.vampirestudios.geogenesis_dimensions.structure.TerrainAdaptation;

import java.util.List;

import static net.vampirestudios.geogenesis_dimensions.structure.StructureBlocks.*;

/** Sunken Colossus / Ruined Statue: monumental weathered ancient stone torso & raised hand on the seabed. */
public final class SunkenColossusStructure {

	public static final LandmarkDefinition DEFINITION = LandmarkDefinition.of(
			"sunken_colossus", "niche/sunken_colossi", PlacementGroup.OCEANIC, 3, 28,
			TerrainAdaptation.BEARD_THIN,
			List.of(
					LandmarkVariant.of("", 1, SunkenColossusStructure::buildSunkenColossusNbt)
			)
	);

	private SunkenColossusStructure() {}

	private static byte[] buildSunkenColossusNbt(StructurePalette p) {
		TemplateBuilder t = new TemplateBuilder(15, 17, 13);
		// Stepped sunken plinth on the seabed.
		t.fill(1, 0, 1, 13, 0, 11, p::foundation);
		t.fill(2, 1, 2, 12, 1, 10, p::floor);

		// Monumental torso rising from y=2..9 (centered at x=7, z=6).
		t.fill(4, 2, 4, 10, 8, 8, p::wall);
		t.fill(3, 5, 4, 11, 8, 8, p::weathered);
		// Carved chest emblem with sea lantern heart.
		t.set(7, 6, 4, p.accentChiseled());
		t.set(7, 5, 4, vanillaBlock("sea_lantern"));
		t.set(6, 6, 4, p.accentPolished());
		t.set(8, 6, 4, p.accentPolished());

		// Crowned weathered head (y=9..13).
		t.fill(5, 9, 4, 9, 12, 8, p::wall);
		// Recessed glowing eyes & brow ridge.
		t.set(6, 11, 4, vanillaBlock("sea_lantern"));
		t.set(8, 11, 4, vanillaBlock("sea_lantern"));
		t.fill(5, 13, 4, 9, 13, 8, p.accentBricks());
		for (int x : new int[] {5, 7, 9}) {
			t.set(x, 14, 4, p.accentPolished());
			t.set(x, 14, 8, p.accentPolished());
		}

		// Left arm broken off onto the seabed; right arm raised skyward holding a beacon bowl.
		t.fill(11, 6, 5, 13, 12, 7, p::wall);
		t.fill(11, 13, 4, 13, 13, 8, p.accentPolished());
		t.set(12, 14, 6, vanillaBlock("sea_lantern"));
		t.set(12, 15, 6, vanillaBlock("prismarine"));
		// Fallen forearm debris on the west side.
		t.fill(1, 2, 5, 3, 3, 7, p::weathered);
		t.set(2, 4, 6, seaPickle(3));

		// Sunken offering shrine at the statue's feet.
		t.fill(5, 2, 2, 9, 2, 3, vanillaBlock("dark_prismarine"));
		t.setChest(7, 3, 2, "north", "minecraft:chests/underwater_ruin_big");
		t.set(5, 3, 2, seaPickle(4));
		t.set(9, 3, 2, seaPickle(4));
		return t.build();
	}
}
