package net.vampirestudios.geogenesis_dimensions.structure.portal;

import net.vampirestudios.geogenesis_dimensions.structure.LandmarkDefinition;
import net.vampirestudios.geogenesis_dimensions.structure.LandmarkVariant;
import net.vampirestudios.geogenesis_dimensions.structure.PlacementGroup;
import net.vampirestudios.geogenesis_dimensions.structure.StructurePalette;
import net.vampirestudios.geogenesis_dimensions.structure.TemplateBuilder;
import net.vampirestudios.geogenesis_dimensions.structure.TerrainAdaptation;

import java.util.List;

import static net.vampirestudios.geogenesis_dimensions.GeogenesisDimensions.MOD_ID;
import static net.vampirestudios.geogenesis_dimensions.structure.StructureBlocks.*;

/**
 * Cross-Dimension Relay Gate: a rare interdimensional waystation inside generated dimensions
 * housing a dormant {@code shrine_portal} arch and a chest containing attuned {@code portal_key}s
 * pointing directly to neighboring dimensions in the same world.
 */
public final class RelayGateStructure {

	public static final LandmarkDefinition DEFINITION = LandmarkDefinition.of(
			"relay_gate", "portals/relay_gates", PlacementGroup.PORTAL_RELAY, 4, 26,
			TerrainAdaptation.BEARD_BOX,
			List.of(
					LandmarkVariant.of("", 1, RelayGateStructure::buildRelayGateNbt)
			)
	);

	private RelayGateStructure() {}

	private static byte[] buildRelayGateNbt(StructurePalette p) {
		TemplateBuilder t = new TemplateBuilder(11, 10, 11);
		// Circular stepped obsidian-and-dimension-stone dais.
		for (int x = 0; x < 11; x++) {
			for (int z = 0; z < 11; z++) {
				double d = Math.hypot(x - 5, z - 5);
				if (d <= 5.3) {
					t.set(x, 0, z, p.foundation(x, 0, z));
					if (d <= 4.3) {
						t.set(x, 1, z, (x == 5 || z == 5) ? p.accentChiseled() : p.floor(x, 1, z));
					}
				}
			}
		}

		// Standing 5x6 crying-obsidian & accent-stone gateway arch along z=5.
		for (int x = 3; x <= 7; x++) {
			for (int y = 2; y <= 7; y++) {
				boolean border = x == 3 || x == 7 || y == 2 || y == 7;
				if (!border) continue;
				if (x == 5 && y == 2) {
					t.set(x, y, 5, vanillaBlock(MOD_ID + ":shrine_portal"));
				} else if ((x == 3 || x == 7) && (y == 2 || y == 7)) {
					t.set(x, y, 5, vanillaBlock("amethyst_block"));
				} else {
					t.set(x, y, 5, ((x + y) % 2 == 0) ? vanillaBlock("crying_obsidian") : p.accentPolished());
				}
			}
		}
		t.set(5, 8, 5, p.accentChiseled());
		t.set(5, 9, 5, vanillaBlock("amethyst_cluster", "facing", "up", "waterlogged", "false"));

		// Four flanking relay pylons.
		for (int[] corner : new int[][] {{2, 2}, {8, 2}, {2, 8}, {8, 8}}) {
			t.fill(corner[0], 2, corner[1], corner[0], 5, corner[1], p.accentPolished());
			t.set(corner[0], 6, corner[1], soulLantern(false));
		}

		// Relay key chest + lore chronicle chest.
		t.setChest(5, 2, 8, "north", p.relayLoot());
		t.setChest(5, 2, 2, "south", p.loreLoot());
		return t.build();
	}
}
