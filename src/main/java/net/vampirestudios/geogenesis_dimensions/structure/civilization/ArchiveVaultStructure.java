package net.vampirestudios.geogenesis_dimensions.structure.civilization;

import net.vampirestudios.geogenesis_dimensions.structure.LandmarkDefinition;
import net.vampirestudios.geogenesis_dimensions.structure.LandmarkVariant;
import net.vampirestudios.geogenesis_dimensions.structure.PlacementGroup;
import net.vampirestudios.geogenesis_dimensions.structure.StructurePalette;
import net.vampirestudios.geogenesis_dimensions.structure.TemplateBuilder;
import net.vampirestudios.geogenesis_dimensions.structure.TerrainAdaptation;

import java.util.List;

import static net.vampirestudios.geogenesis_dimensions.structure.StructureBlocks.*;

/** Archive Vault (Tech 4-5 / LUCID / SPACE_LIKE): heavy reinforced bunker safeguarding ancient texts and high-tier treasure. */
public final class ArchiveVaultStructure {

	public static final LandmarkDefinition DEFINITION = LandmarkDefinition.of(
			"archive_vault", "civilizations/archive_vaults", PlacementGroup.CIVILIZATION_ARCANE, 3, 28,
			TerrainAdaptation.BEARD_BOX,
			List.of(
					LandmarkVariant.of("", 1, ArchiveVaultStructure::buildArchiveVaultNbt)
			)
	);

	private ArchiveVaultStructure() {}

	private static byte[] buildArchiveVaultNbt(StructurePalette p) {
		TemplateBuilder t = new TemplateBuilder(13, 9, 15);
		// Thick reinforced double-layered masonry bunker.
		t.fill(0, 0, 0, 12, 0, 14, p::foundation);
		t.fill(1, 0, 1, 11, 0, 13, p::floor);
		t.fill(0, 1, 0, 12, 7, 14, p.accentBricks());
		t.fill(1, 1, 1, 11, 6, 13, p::wall);
		// Outer vestibule (z=2..4) and main vault chamber (z=6..12).
		t.clear(2, 1, 2, 10, 5, 4);
		t.clear(2, 1, 6, 10, 5, 12);

		// Stepped monolithic roof with copper/chiseled trim.
		t.fill(1, 7, 1, 11, 7, 13, p.accentPolished());
		t.fill(3, 8, 3, 9, 8, 11, p.polishedSlab("bottom"));
		t.set(6, 8, 7, vanillaBlock("sea_lantern"));

		// Outer blast doorway & inner iron-bar vault bulkhead.
		t.clear(5, 1, 0, 7, 3, 1);
		t.fill(4, 1, 0, 4, 4, 0, p.accentChiseled());
		t.fill(8, 1, 0, 8, 4, 0, p.accentChiseled());
		t.fill(4, 4, 0, 8, 4, 0, p.accentPolished());
		t.clear(5, 1, 5, 7, 3, 5);
		t.fill(5, 1, 5, 5, 3, 5, ironBars());
		t.fill(7, 1, 5, 7, 3, 5, ironBars());
		t.set(6, 3, 5, ironBars());

		// Vault archive shelves, gold/amethyst reliquary plinth, and high-tier chests.
		t.fill(2, 1, 6, 2, 4, 12, vanillaBlock("bookshelf"));
		t.fill(10, 1, 6, 10, 4, 12, vanillaBlock("bookshelf"));
		t.fill(5, 1, 11, 7, 1, 12, p.accentPolished());
		t.set(6, 2, 12, vanillaBlock("amethyst_block"));
		t.set(6, 3, 12, vanillaBlock("amethyst_cluster", "facing", "up", "waterlogged", "false"));
		t.setChest(5, 2, 11, "north", p.loreLoot());
		t.setChest(7, 2, 11, "north", "minecraft:chests/end_city_treasure");
		t.set(6, 1, 8, facing("lectern", "north"));
		t.set(3, 1, 3, soulLantern(false));
		t.set(9, 1, 3, soulLantern(false));
		t.set(6, 5, 8, vanillaBlock("sea_lantern"));
		return t.build();
	}
}
