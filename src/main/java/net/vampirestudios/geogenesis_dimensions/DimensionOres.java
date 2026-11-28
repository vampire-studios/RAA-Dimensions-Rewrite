package net.vampirestudios.geogenesis_dimensions;

import net.minecraft.resources.Identifier;
import net.vampirestudios.packwright.api.RuntimeResourcePack;
import net.vampirestudios.packwright.data.worldgen.HeightProvider;
import net.vampirestudios.packwright.data.worldgen.VerticalAnchor;
import net.vampirestudios.packwright.data.worldgen.feature.Features;
import net.vampirestudios.packwright.data.worldgen.feature.PlacedFeature;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Random;
import java.util.Set;

import static net.vampirestudios.geogenesis_dimensions.GeogenesisDimensions.modId;
import static net.vampirestudios.packwright.util.ResourceHelpers.vanillaId;

/**
 * Gives each generated dimension its own mineral table and vein signature: which ores appear,
 * how common they are, and whether the world rolled a distinctive mineral richness modifier
 * (such as {@link VeinModifier#GILDED_CRUST} or {@link VeinModifier#ANCIENT_STRATA}).
 *
 * <p>Overworld-compatible ores reference vanilla configured features that replace
 * {@code #minecraft:stone_ore_replaceables}; Nether-native minerals ({@link Mineral#QUARTZ}
 * and {@link Mineral#ANCIENT_DEBRIS}) register custom configured features targeting
 * {@code #minecraft:stone_ore_replaceables} so they generate reliably inside every generated
 * dimension stone.</p>
 *
 * <p>Coal and iron are always present so a dimension can't dead-end progression.</p>
 */
public final class DimensionOres {

	private static final Identifier STONE_ORE_REPLACEABLES = vanillaId("stone_ore_replaceables");

	public enum Mineral {
		COAL("ore_coal", null, 0, false, 18, 1.0F, uniform(VerticalAnchor.absolute(0), VerticalAnchor.belowTop(0))),
		IRON("ore_iron", null, 0, false, 12, 1.0F, trapezoid(-24, 72)),
		COPPER("ore_copper_small", null, 0, false, 12, 0.9F, trapezoid(-16, 112)),
		GOLD("ore_gold_buried", null, 0, false, 4, 0.8F, trapezoid(-64, 32)),
		REDSTONE("ore_redstone", null, 0, false, 5, 0.8F, uniform(VerticalAnchor.aboveBottom(0), VerticalAnchor.absolute(16))),
		LAPIS("ore_lapis", null, 0, false, 3, 0.7F, trapezoid(-32, 32)),
		DIAMOND("ore_diamond_small", null, 0, false, 4, 0.6F, uniform(VerticalAnchor.aboveBottom(0), VerticalAnchor.absolute(16))),
		EMERALD("ore_emerald", null, 0, false, 4, 0.38F, trapezoid(-16, 224)),
		QUARTZ(null, "nether_quartz_ore", 10, false, 7, 0.35F, uniform(VerticalAnchor.aboveBottom(10), VerticalAnchor.belowTop(10))),
		ANCIENT_DEBRIS(null, "ancient_debris", 3, true, 1, 0.08F, trapezoid(-56, 24));

		private final String vanillaFeature;
		private final String customOreBlock;
		private final int veinSize;
		private final boolean scatteredBuried;
		private final int baseCount;
		private final float presence;
		private final HeightProvider height;

		Mineral(String vanillaFeature, String customOreBlock, int veinSize, boolean scatteredBuried,
		        int baseCount, float presence, HeightProvider height) {
			this.vanillaFeature = vanillaFeature;
			this.customOreBlock = customOreBlock;
			this.veinSize = veinSize;
			this.scatteredBuried = scatteredBuried;
			this.baseCount = baseCount;
			this.presence = presence;
			this.height = height;
		}
	}

	/**
	 * Optional per-dimension mineral signature that boosts one thematic ore family
	 * and surfaces in lore chronicles and world metadata.
	 */
	public enum VeinModifier {
		STANDARD("Balanced Veins", null, 1.0F),
		IRON_VEINS("Iron-Rich Strata", Mineral.IRON, 1.85F),
		GILDED_CRUST("Gilded Crust", Mineral.GOLD, 2.2F),
		CRYSTAL_SEAMS("Crystal Seams", Mineral.QUARTZ, 2.0F),
		REDSTONE_SURGE("Redstone Surge", Mineral.REDSTONE, 2.0F),
		DEEP_DIAMONDS("Diamond Veins", Mineral.DIAMOND, 1.9F),
		EMERALD_LODE("Emerald Lode", Mineral.EMERALD, 2.2F),
		ANCIENT_STRATA("Ancient Debris Strata", Mineral.ANCIENT_DEBRIS, 2.0F);

		private final String displayName;
		private final Mineral boosted;
		private final float multiplier;

		VeinModifier(String displayName, Mineral boosted, float multiplier) {
			this.displayName = displayName;
			this.boosted = boosted;
			this.multiplier = multiplier;
		}

		public String displayName() {
			return displayName;
		}

		public Mineral boostedMineral() {
			return boosted;
		}
	}

	/** Complete mineral registration result for one dimension. */
	public record MineralProfile(Identifier[] placedFeatureIds, VeinModifier veinModifier) {}

	private static final float FAVOURED_RICHNESS = 1.6F;
	/** Sparse terrain gives each placement attempt less chance of landing in stone. */
	private static final float SPARSE_TERRAIN_RICHNESS = 1.5F;

	private DimensionOres() {
	}

	/**
	 * @return placed feature ids in a fixed order, so every biome in the dimension lists
	 *         them consistently
	 */
	static Identifier[] register(
			RuntimeResourcePack rrp,
			String uniqueSuffix,
			TerrainShape shape,
			Set<Mineral> favoured,
			Random random
	) {
		return registerProfile(rrp, uniqueSuffix, shape, favoured, random).placedFeatureIds();
	}

	/**
	 * Registers all ores for one dimension and returns both the placed feature IDs and the
	 * rolled {@link VeinModifier} signature.
	 */
	static MineralProfile registerProfile(
			RuntimeResourcePack rrp,
			String uniqueSuffix,
			TerrainShape shape,
			Set<Mineral> favoured,
			Random random
	) {
		Objects.requireNonNull(rrp, "rrp");
		Objects.requireNonNull(uniqueSuffix, "uniqueSuffix");
		Objects.requireNonNull(shape, "shape");
		Objects.requireNonNull(favoured, "favoured");
		Objects.requireNonNull(random, "random");

		VeinModifier veinModifier = rollVeinModifier(favoured, random);
		boolean hasDeepTerrain = SurfaceRuleGenerator.holdsFluid(shape);
		List<Identifier> placedFeatureIds = new ArrayList<>();

		for (Mineral mineral : Mineral.values()) {
			// Always roll both, so one mineral's outcome can't change the next one's.
			float presenceRoll = random.nextFloat();
			float richness = 0.6F + random.nextFloat() * 0.9F;
			boolean boostedByModifier = veinModifier.boosted == mineral;
			if (presenceRoll >= mineral.presence && !favoured.contains(mineral) && !boostedByModifier) {
				continue;
			}

			if (favoured.contains(mineral)) richness *= FAVOURED_RICHNESS;
			if (boostedByModifier) richness *= veinModifier.multiplier;
			if (!hasDeepTerrain) richness *= SPARSE_TERRAIN_RICHNESS;

			Identifier configuredRef = resolveConfiguredFeature(rrp, uniqueSuffix, mineral);
			Identifier id = modId("ore_" + uniqueSuffix + "_" + mineral.name().toLowerCase(Locale.ROOT));
			rrp.addPlacedFeature(id, PlacedFeature.placedReference(configuredRef)
					.count(Math.max(1, Math.round(mineral.baseCount * richness)))
					.inSquare()
					// Without deep terrain the usual depths are empty, so spread over the whole column.
					.heightRange(hasDeepTerrain
							? mineral.height
							: uniform(VerticalAnchor.aboveBottom(0), VerticalAnchor.belowTop(0)))
					.biomeFilter());
			placedFeatureIds.add(id);
		}

		return new MineralProfile(placedFeatureIds.toArray(Identifier[]::new), veinModifier);
	}

	static VeinModifier rollVeinModifier(Set<Mineral> favoured, Random random) {
		if (random.nextFloat() >= 0.42F) {
			return VeinModifier.STANDARD;
		}
		// Prefer modifiers aligned with the dimension's favoured minerals, with a small chance for any rare vein
		List<VeinModifier> candidates = new ArrayList<>();
		for (VeinModifier mod : VeinModifier.values()) {
			if (mod == VeinModifier.STANDARD) continue;
			if (mod.boosted != null && favoured.contains(mod.boosted)) {
				candidates.add(mod);
				candidates.add(mod);
			} else if (mod != VeinModifier.ANCIENT_STRATA) {
				candidates.add(mod);
			}
		}
		if (candidates.isEmpty()) {
			return VeinModifier.IRON_VEINS;
		}
		return candidates.get(random.nextInt(candidates.size()));
	}

	private static Identifier resolveConfiguredFeature(RuntimeResourcePack rrp, String uniqueSuffix, Mineral mineral) {
		if (mineral.vanillaFeature != null) {
			return vanillaId(mineral.vanillaFeature);
		}
		Identifier featId = modId("feat_ore_" + uniqueSuffix + "_" + mineral.name().toLowerCase(Locale.ROOT));
		if (mineral.scatteredBuried) {
			rrp.addFeature(featId, Features.scatteredOre(
					STONE_ORE_REPLACEABLES,
					vanillaId(mineral.customOreBlock),
					mineral.veinSize
			).discardChanceOnAirExposure(1.0F).build());
		} else {
			rrp.addFeature(featId, Features.ore(
					STONE_ORE_REPLACEABLES,
					vanillaId(mineral.customOreBlock),
					mineral.veinSize
			).build());
		}
		return featId;
	}

	private static HeightProvider uniform(VerticalAnchor min, VerticalAnchor max) {
		return HeightProvider.uniform(min, max);
	}

	private static HeightProvider trapezoid(int minY, int maxY) {
		return HeightProvider.trapezoid(VerticalAnchor.absolute(minY), VerticalAnchor.absolute(maxY), 0);
	}
}
