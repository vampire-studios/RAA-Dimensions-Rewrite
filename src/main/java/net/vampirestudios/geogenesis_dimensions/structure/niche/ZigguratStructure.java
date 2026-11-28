package net.vampirestudios.geogenesis_dimensions.structure.niche;

import net.vampirestudios.geogenesis_dimensions.structure.LandmarkDefinition;
import net.vampirestudios.geogenesis_dimensions.structure.LandmarkVariant;
import net.vampirestudios.geogenesis_dimensions.structure.PlacementGroup;
import net.vampirestudios.geogenesis_dimensions.structure.StructurePalette;
import net.vampirestudios.geogenesis_dimensions.structure.TemplateBuilder;
import net.vampirestudios.geogenesis_dimensions.structure.TerrainAdaptation;

import java.util.List;

import static net.vampirestudios.geogenesis_dimensions.structure.StructureBlocks.*;

/** Step-Pyramid / Ziggurat: terraced arid monument with exterior ceremonial stairs and inner vault chamber. */
public final class ZigguratStructure {

	public static final LandmarkDefinition DEFINITION = LandmarkDefinition.of(
			"ziggurat", "niche/ziggurats", PlacementGroup.CLIMATE, 3, 30,
			TerrainAdaptation.BEARD_BOX,
			List.of(
					LandmarkVariant.of("", 1, ZigguratStructure::buildZigguratNbt)
			)
	);

	private ZigguratStructure() {}

	private static byte[] buildZigguratNbt(StructurePalette p) {
		TemplateBuilder t = new TemplateBuilder(17, 15, 17);
		// Four stepped ziggurat tiers rising y=0..11.
		for (int tier = 0; tier < 4; tier++) {
			int inset = tier * 2;
			int y0 = tier * 3;
			int y1 = y0 + 2;
			t.fill(inset, y0, inset, 16 - inset, y1, 16 - inset, p::wall);
			// Chiseled frieze around top of each tier.
			for (int i = inset; i <= 16 - inset; i++) {
				t.set(i, y1, inset, p.accentBricks());
				t.set(i, y1, 16 - inset, p.accentBricks());
				t.set(inset, y1, i, p.accentBricks());
				t.set(16 - inset, y1, i, p.accentBricks());
			}
		}

		// Grand exterior ceremonial stairway ascending the north face (x=7..9).
		for (int y = 0; y < 12; y++) {
			int z = y / 2 + 1;
			if (z <= 6) {
				t.fill(7, y, z, 9, y, z, p.brickStairs("south", "bottom"));
				t.clear(7, y + 1, z, 9, y + 3, z);
			}
		}

		// Summit temple altar (y=12..14).
		for (int[] corner : new int[][] {{6, 6}, {10, 6}, {6, 10}, {10, 10}}) {
			t.fill(corner[0], 12, corner[1], corner[0], 14, corner[1], p.accentPolished());
		}
		t.set(8, 12, 8, p.accentChiseled());
		t.set(8, 13, 8, campfire(true));
		t.set(6, 14, 6, lantern(false));
		t.set(10, 14, 10, lantern(false));

		// Hidden inner burial vault carved into the lower heart of the ziggurat!
		t.clear(5, 1, 5, 11, 5, 11);
		t.fill(5, 0, 5, 11, 0, 11, p::floor);
		// Secret south entrance passage into the vault.
		t.clear(7, 1, 12, 9, 3, 16);
		t.set(8, 4, 16, p.accentChiseled());
		// Vault sarcophagus, gold accent, pots, and desert pyramid treasure.
		t.fill(7, 1, 7, 9, 1, 9, p.accentPolished());
		t.set(8, 2, 8, vanillaBlock("gold_block"));
		t.setChest(6, 1, 6, "south", "minecraft:chests/desert_pyramid");
		t.setChest(10, 1, 6, "south", "minecraft:chests/desert_pyramid");
		t.set(6, 1, 10, vanillaBlock("decorated_pot", "facing", "north", "cracked", "false", "waterlogged", "false"));
		t.set(10, 1, 10, vanillaBlock("decorated_pot", "facing", "north", "cracked", "true", "waterlogged", "false"));
		t.set(8, 5, 8, soulLantern(true));
		return t.build();
	}
}
