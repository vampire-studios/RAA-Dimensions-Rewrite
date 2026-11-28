package net.vampirestudios.geogenesis_dimensions.structure.niche;

import net.vampirestudios.geogenesis_dimensions.structure.LandmarkDefinition;
import net.vampirestudios.geogenesis_dimensions.structure.LandmarkVariant;
import net.vampirestudios.geogenesis_dimensions.structure.PlacementGroup;
import net.vampirestudios.geogenesis_dimensions.structure.StructurePalette;
import net.vampirestudios.geogenesis_dimensions.structure.TemplateBuilder;
import net.vampirestudios.geogenesis_dimensions.structure.TerrainAdaptation;

import java.util.List;

import static net.vampirestudios.geogenesis_dimensions.structure.StructureBlocks.*;

/** Magma Foundry / Basalt Forge: volcanic smelter with glowing lava channels, blast furnaces, and chimney stack. */
public final class MagmaFoundryStructure {

	public static final LandmarkDefinition DEFINITION = LandmarkDefinition.of(
			"magma_foundry", "niche/magma_foundries", PlacementGroup.ALPINE_VOLCANIC, 5, 26,
			TerrainAdaptation.BEARD_BOX,
			List.of(
					LandmarkVariant.of("", 1, MagmaFoundryStructure::buildMagmaFoundryNbt)
			)
	).withSpawnOverrides(net.vampirestudios.geogenesis_dimensions.structure.StructureJson.SpawnOverride.pieceMonsters(
			new net.vampirestudios.geogenesis_dimensions.structure.StructureJson.MobSpawn("minecraft:blaze", 4, 1, 2),
			new net.vampirestudios.geogenesis_dimensions.structure.StructureJson.MobSpawn("minecraft:magma_cube", 5, 1, 2)
	));

	private MagmaFoundryStructure() {}

	private static byte[] buildMagmaFoundryNbt(StructurePalette p) {
		TemplateBuilder t = new TemplateBuilder(13, 14, 13);
		// Heavy blackstone & dimension-stone forge deck.
		t.fill(0, 0, 0, 12, 0, 12, p::foundation);
		t.fill(1, 1, 1, 11, 1, 11, p::floor);

		// Molten lava forge channel running around a central crucible.
		t.fill(5, 1, 5, 7, 1, 7, lava());
		t.fill(4, 1, 4, 8, 1, 4, vanillaBlock("polished_blackstone_bricks"));
		t.fill(4, 1, 8, 8, 1, 8, vanillaBlock("polished_blackstone_bricks"));
		t.set(6, 1, 3, lava());
		t.set(6, 1, 9, lava());

		// Open-sided smelter hall pillars & ribbed roof.
		for (int[] pillar : new int[][] {{1, 1}, {11, 1}, {1, 6}, {11, 6}, {1, 11}, {11, 11}}) {
			t.fill(pillar[0], 2, pillar[1], pillar[0], 7, pillar[1], vanillaBlock("polished_basalt", "axis", "y"));
		}
		t.fill(1, 7, 1, 11, 7, 11, p.accentBricks());
		t.clear(5, 7, 5, 7, 7, 7);

		// Tall central furnace chimney (y=7..13).
		for (int y = 7; y <= 13; y++) {
			t.fill(4, y, 4, 8, y, 8, y % 2 == 0 ? vanillaBlock("polished_blackstone_bricks") : p.accentBricks());
			t.clear(5, y, 5, 7, y, 7);
		}
		t.set(6, 8, 6, ironBars());
		t.set(5, 13, 5, vanillaBlock("magma_block"));
		t.set(7, 13, 7, vanillaBlock("magma_block"));

		// Forge equipment: blast furnaces, anvils, smithing tables, ore blocks, smithing loot.
		t.set(2, 2, 3, vanillaBlock("blast_furnace", "facing", "east", "lit", "true"));
		t.set(2, 2, 4, vanillaBlock("blast_furnace", "facing", "east", "lit", "true"));
		t.set(2, 2, 8, facing("anvil", "north"));
		t.set(2, 2, 9, vanillaBlock("grindstone", "face", "floor", "facing", "east"));
		t.set(10, 2, 3, vanillaBlock("smithing_table"));
		t.set(10, 2, 4, vanillaBlock("raw_iron_block"));
		t.set(10, 2, 5, vanillaBlock("raw_gold_block"));
		t.setChest(10, 2, 9, "west", "minecraft:chests/bastion_other");
		t.setBarrel(10, 2, 8, "minecraft:chests/village/village_weaponsmith");
		t.set(3, 6, 3, soulLantern(true));
		t.set(9, 6, 9, soulLantern(true));
		return t.build();
	}
}
