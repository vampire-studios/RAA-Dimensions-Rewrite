package net.vampirestudios.geogenesis_dimensions.structure.topology;

import net.vampirestudios.geogenesis_dimensions.structure.LandmarkDefinition;
import net.vampirestudios.geogenesis_dimensions.structure.LandmarkVariant;
import net.vampirestudios.geogenesis_dimensions.structure.PlacementGroup;
import net.vampirestudios.geogenesis_dimensions.structure.StructurePalette;
import net.vampirestudios.geogenesis_dimensions.structure.TemplateBuilder;
import net.vampirestudios.geogenesis_dimensions.structure.TerrainAdaptation;

import java.util.List;

import static net.vampirestudios.geogenesis_dimensions.structure.StructureBlocks.*;

/** Suspended Bridge Span: twin stone anchor gate-towers linked by a weathered hanging bridge deck. */
public final class SuspendedBridgeStructure {

	public static final LandmarkDefinition DEFINITION = LandmarkDefinition.of(
			"suspended_bridge", "topology/suspended_bridges", PlacementGroup.TOPOLOGY, 4, 30,
			TerrainAdaptation.BEARD_THIN,
			List.of(
					LandmarkVariant.of("", 3, SuspendedBridgeStructure::buildSuspendedBridgeNbt),
					LandmarkVariant.of("broken", 2, SuspendedBridgeStructure::buildBrokenSpanNbt)
			)
	);

	private SuspendedBridgeStructure() {}

	private static byte[] buildSuspendedBridgeNbt(StructurePalette p) {
		TemplateBuilder t = new TemplateBuilder(9, 12, 23);
		buildAnchorTower(t, p, 0);
		buildAnchorTower(t, p, 18);

		// Slightly sagging hanging timber bridge span between z=5 and z=17.
		for (int z = 5; z <= 17; z++) {
			int sag = (z >= 8 && z <= 14) ? 2 : 3;
			t.fill(2, sag, z, 6, sag, z, p.planks());
			t.set(2, sag + 1, z, p.fence(true, false, true, false));
			t.set(6, sag + 1, z, p.fence(true, false, true, false));
			// Suspension cables rising toward the anchor towers.
			int cableY = 9 - Math.min(4, Math.min(z - 4, 18 - z));
			t.set(2, cableY, z, ironBars());
			t.set(6, cableY, z, ironBars());
			if (z == 8 || z == 14) {
				for (int y = sag + 2; y < cableY; y++) {
					t.set(2, y, z, ironBars());
					t.set(6, y, z, ironBars());
				}
			}
		}
		t.set(2, 5, 11, lantern(false));
		t.set(6, 5, 11, lantern(false));
		t.setChest(1, 4, 2, "east", "minecraft:chests/pillager_outpost");
		t.setBarrel(7, 4, 20, "minecraft:chests/simple_dungeon");
		return t.build();
	}

	private static byte[] buildBrokenSpanNbt(StructurePalette p) {
		TemplateBuilder t = new TemplateBuilder(9, 12, 21);
		buildAnchorTower(t, p, 0);
		buildAnchorTower(t, p, 16);

		// North deck breaks off at z=9; south deck resumes at z=13.
		for (int z = 5; z <= 8; z++) {
			t.fill(2, 3, z, 6, 3, z, p.planks());
			t.set(2, 4, z, p.fence(true, false, true, false));
			t.set(6, 4, z, p.fence(true, false, true, false));
		}
		t.set(3, 2, 9, p.woodSlab("top"));
		t.set(5, 2, 9, p.woodSlab("top"));
		for (int z = 13; z <= 15; z++) {
			t.fill(2, 3, z, 6, 3, z, p.planks());
			t.set(2, 4, z, p.fence(true, false, true, false));
			t.set(6, 4, z, p.fence(true, false, true, false));
		}
		t.set(4, 2, 12, p.woodSlab("bottom"));
		t.setChest(1, 4, 2, "east", "minecraft:chests/simple_dungeon");
		return t.build();
	}

	private static void buildAnchorTower(TemplateBuilder t, StructurePalette p, int z0) {
		t.fill(0, 0, z0, 8, 2, z0 + 4, p::foundation);
		t.fill(1, 3, z0, 7, 3, z0 + 4, p::floor);
		// Twin tall stone pylons flanking the 3-wide roadway.
		for (int x : new int[] {1, 2, 6, 7}) {
			for (int z = z0 + 1; z <= z0 + 3; z++) {
				t.fill(x, 4, z, x, 10, z, p::wall);
			}
		}
		// Overhead arch bridge linking the twin pylons.
		t.fill(2, 9, z0 + 1, 6, 10, z0 + 3, p.accentPolished());
		t.set(4, 11, z0 + 2, p.accentChiseled());
		t.set(4, 8, z0 + 2, lantern(true));
	}
}
