package net.vampirestudios.geogenesis_dimensions.structure.topology;

import net.vampirestudios.geogenesis_dimensions.structure.LandmarkDefinition;
import net.vampirestudios.geogenesis_dimensions.structure.LandmarkVariant;
import net.vampirestudios.geogenesis_dimensions.structure.PlacementGroup;
import net.vampirestudios.geogenesis_dimensions.structure.StructurePalette;
import net.vampirestudios.geogenesis_dimensions.structure.TemplateBuilder;
import net.vampirestudios.geogenesis_dimensions.structure.TerrainAdaptation;

import java.util.List;

import static net.vampirestudios.geogenesis_dimensions.structure.StructureBlocks.*;

/**
 * Tunnel Bulkhead Gate: fortified stone-and-iron portcullis checkpoint built for
 * {@code TUBULAR}, {@code CELLULAR}, {@code POCKETED}, {@code CAVERNOUS}, and {@code INTERIOR} dimensions.
 */
public final class TunnelBulkheadStructure {

	public static final LandmarkDefinition DEFINITION = LandmarkDefinition.of(
			"tunnel_bulkhead", "topology/tunnel_bulkheads", PlacementGroup.TOPOLOGY, 5, 26,
			TerrainAdaptation.ENCAPSULATE, "underground_structures", null, 48,
			List.of(
					LandmarkVariant.of("", 3, TunnelBulkheadStructure::buildBulkheadGateNbt),
					LandmarkVariant.of("breached", 2, TunnelBulkheadStructure::buildBreachedBulkheadNbt)
			)
	);

	private TunnelBulkheadStructure() {}

	private static byte[] buildBulkheadGateNbt(StructurePalette p) {
		TemplateBuilder t = new TemplateBuilder(13, 9, 11);
		// Heavy masonry bulkhead frame spanning the passage.
		t.fill(0, 0, 0, 12, 0, 10, p::foundation);
		t.fill(1, 0, 1, 11, 0, 9, p::floor);
		t.fill(0, 1, 0, 12, 8, 10, p::wall);
		// Carve main transit tunnel through north-south.
		t.clear(4, 1, 0, 8, 5, 10);
		// Side guard chambers east and west of the bulkhead wall.
		t.clear(1, 1, 2, 3, 4, 8);
		t.clear(9, 1, 2, 11, 4, 8);
		t.clear(3, 1, 4, 3, 3, 6);
		t.clear(9, 1, 4, 9, 3, 6);

		// Reinforced central bulkhead wall & raised iron portcullis at z=5.
		t.fill(3, 1, 5, 3, 6, 5, p.accentPolished());
		t.fill(9, 1, 5, 9, 6, 5, p.accentPolished());
		t.fill(4, 6, 5, 8, 7, 5, p.accentBricks());
		t.set(6, 6, 5, p.accentChiseled());
		for (int x = 4; x <= 8; x++) {
			t.fill(x, 4, 5, x, 5, 5, ironBars());
		}

		// Warning soul lanterns & guardroom supplies.
		t.set(4, 5, 2, soulLantern(true));
		t.set(8, 5, 8, soulLantern(true));
		t.set(1, 1, 2, vanillaBlock("anvil", "facing", "east"));
		t.set(1, 1, 3, vanillaBlock("grindstone", "face", "floor", "facing", "east"));
		t.setBarrel(1, 1, 7, "minecraft:chests/pillager_outpost");
		t.setChest(11, 1, 7, "west", "minecraft:chests/stronghold_corridor");
		t.set(11, 1, 3, vanillaBlock("blast_furnace", "facing", "west", "lit", "false"));
		t.set(2, 4, 5, lantern(true));
		t.set(10, 4, 5, lantern(true));
		return t.build();
	}

	private static byte[] buildBreachedBulkheadNbt(StructurePalette p) {
		TemplateBuilder t = new TemplateBuilder(13, 9, 9);
		t.fill(0, 0, 0, 12, 0, 8, p::foundation);
		t.fill(0, 1, 0, 12, 8, 8, p::wall);
		t.clear(3, 1, 0, 9, 5, 8);
		// Jagged breached portcullis bars and rubble.
		t.fill(3, 1, 4, 3, 6, 4, p.accentPolished());
		t.fill(9, 1, 4, 9, 6, 4, p.accentPolished());
		t.fill(4, 5, 4, 5, 5, 4, ironBars());
		t.fill(8, 3, 4, 8, 5, 4, ironBars());
		t.set(5, 1, 5, p.stone());
		t.set(6, 1, 4, p.weathered(6, 1, 4));
		t.set(7, 1, 3, p.stone());
		t.set(4, 5, 2, vanillaBlock("cobweb"));
		t.set(8, 5, 6, vanillaBlock("cobweb"));
		t.set(4, 1, 1, soulLantern(false));
		t.setChest(8, 1, 7, "west", "minecraft:chests/simple_dungeon");
		return t.build();
	}
}
