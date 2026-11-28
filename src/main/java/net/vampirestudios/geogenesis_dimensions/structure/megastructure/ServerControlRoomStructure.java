package net.vampirestudios.geogenesis_dimensions.structure.megastructure;

import net.vampirestudios.geogenesis_dimensions.structure.LandmarkDefinition;
import net.vampirestudios.geogenesis_dimensions.structure.LandmarkVariant;
import net.vampirestudios.geogenesis_dimensions.structure.PlacementGroup;
import net.vampirestudios.geogenesis_dimensions.structure.StructurePalette;
import net.vampirestudios.geogenesis_dimensions.structure.TemplateBuilder;
import net.vampirestudios.geogenesis_dimensions.structure.TerrainAdaptation;

import java.util.List;

import static net.vampirestudios.geogenesis_dimensions.structure.StructureBlocks.*;

/**
 * Mainframe Server Control Room: a humming dark-deepslate nerve center with glowing copper-bulb
 * server racks, a glass monitoring console overlooking a pulsing amethyst data core, and rare
 * lore &amp; relay loot caches.
 */
public final class ServerControlRoomStructure {

	private ServerControlRoomStructure() {}

	public static LandmarkDefinition atHeight(int startY) {
		return LandmarkDefinition.of(
				"mega_server_control_room", "megastructure/server_control_rooms", PlacementGroup.MEGASTRUCTURE, 5, 28,
				TerrainAdaptation.NONE, "underground_structures", null, startY,
				List.of(LandmarkVariant.of("", 1, ServerControlRoomStructure::buildControlRoomNbt))
		);
	}

	private static byte[] buildControlRoomNbt(StructurePalette p) {
		TemplateBuilder t = new TemplateBuilder(13, 8, 13);

		// Dark deepslate bunker enclosure with ceiling cable lighting.
		t.fill(0, 0, 0, 12, 0, 12, vanillaBlock("deepslate_tiles"));
		t.fill(0, 1, 0, 12, 7, 12, vanillaBlock("deepslate_bricks"));
		t.clear(1, 1, 1, 11, 6, 11);
		t.fill(1, 7, 1, 11, 7, 11, vanillaBlock("polished_blackstone"));
		for (int x : new int[] {3, 6, 9}) {
			t.set(x, 7, 3, vanillaBlock("sea_lantern"));
			t.set(x, 7, 9, vanillaBlock("sea_lantern"));
		}

		// North and south security doorways.
		t.clear(5, 1, 0, 7, 3, 0);
		t.clear(5, 1, 12, 7, 3, 12);

		// Flanking twin server-rack walls along east and west bays (x=2, x=10).
		for (int x : new int[] {2, 10}) {
			for (int z = 2; z <= 10; z += 2) {
				t.set(x, 1, z, vanillaBlock("deepslate_tiles"));
				t.set(x, 2, z, vanillaBlock("waxed_copper_bulb", "lit", "true"));
				t.set(x, 3, z, vanillaBlock("deepslate_tiles"));
				t.set(x, 4, z, ironBars());
			}
		}

		// Central glass-walled mainframe core chamber (x=5..7, z=5..7) with glowing amethyst/sea-lantern spire.
		for (int x = 5; x <= 7; x++) {
			for (int z = 5; z <= 7; z++) {
				if (x == 6 && z == 6) continue;
				t.fill(x, 1, z, x, 5, z, vanillaBlock("cyan_stained_glass"));
			}
		}
		t.set(6, 1, 6, vanillaBlock("polished_deepslate"));
		t.set(6, 2, 6, vanillaBlock("sea_lantern"));
		t.set(6, 3, 6, vanillaBlock("amethyst_block"));
		t.set(6, 4, 6, vanillaBlock("sea_lantern"));
		t.set(6, 5, 6, vanillaBlock("amethyst_block"));
		t.set(6, 6, 6, vanillaBlock("waxed_lightning_rod", "facing", "down"));

		// Operator console desk facing the core (z=3).
		t.fill(5, 1, 3, 7, 1, 3, vanillaBlock("polished_deepslate"));
		t.set(6, 2, 3, facing("lectern", "north"));
		t.set(5, 2, 3, vanillaBlock("heavy_weighted_pressure_plate", "power", "0"));
		t.set(7, 2, 3, vanillaBlock("heavy_weighted_pressure_plate", "power", "0"));

		// High-value data archive & cross-dimension relay chests at the rear console.
		t.setChest(5, 1, 10, "north", p.loreLoot());
		t.setChest(7, 1, 10, "north", p.relayLoot());
		t.setBarrel(6, 1, 10, p.survivalLoot());
		return t.build();
	}
}
