package net.vampirestudios.geogenesis_dimensions.material;

import net.vampirestudios.geogenesis_dimensions.block.MaterialShape;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Locale;
import java.util.Map;
import java.util.Random;
import java.util.Set;

/**
 * Generates stable registry-safe material names and formats their user-facing
 * block names.
 *
 * <p>The generated material name describes only the material or species. Block
 * form words such as {@code stone}, {@code bark}, {@code log}, and
 * {@code planks} are added later by {@link #blockDisplayName(MaterialShape, String)}.
 */
public final class MaterialNames {

	private static final int MAX_MATERIAL_NAME_REROLLS = 512;

	private static final String[] STONE_ADJECTIVES = {
			"ancient", "ashen", "auric", "banded", "blue", "bone", "brassy", "cobalt",
			"crimson", "deep", "dusky", "ember", "frosted", "gilded", "glacial", "glass",
			"grainy", "honey", "iron", "jade", "lichen", "lunar", "marbled", "moonlit",
			"mottled", "ochre", "opal", "pearl", "porous", "rimed", "rust", "silver",
			"smoky", "speckled", "storm", "sunken", "veined", "violet", "weathered"
	};
	private static final String[] STONE_NOUNS = {
			"andesite", "arkose", "azurite", "barite", "basalt", "breccia", "calcite",
			"chalkstone", "chert", "cinnabar", "diorite", "dolomite", "feldspar", "felsite",
			"flint", "fluorite", "galena", "gneiss", "granite", "greenstone", "gypsum",
			"hematite", "hornfels", "limestone", "magnetite", "malachite", "marble", "mica",
			"mudstone", "obsidian", "olivine", "orpiment", "pegmatite", "phyllite", "porphyry",
			"pumice", "pyrite", "quartzite", "realgar", "schist", "serpentine", "shale",
			"siltstone", "slate", "soapstone", "stone", "syenite", "travertine", "tuff", "wacke"
	};
	private static final String[] RAA_STONE_CORES = {
			"aer", "brun", "cairn", "drak", "dral", "dusk", "eld", "ferr", "gran", "grom",
			"karn", "kaur", "marn", "morth", "nox", "orun", "rav", "skarn", "solm", "thaur",
			"uln", "vael", "vulk"
	};
	private static final String[] RAA_STONE_SUFFIXES = {
			"ar", "crag", "en", "flint", "gneiss", "ite", "marble", "olith", "on", "rock",
			"schist", "shale", "slate", "spar", "stone"
	};

	/*
	 * Wood base names describe the tree/species, never a manufactured block form.
	 * Do not put bark/log/plank/timber/lumber/grain in these lists.
	 */
	private static final String[] WOOD_ADJECTIVES = {
			"amber", "ashen", "blooming", "brindle", "cinder", "copper", "dawn", "dusky",
			"frost", "ghost", "golden", "hearth", "hollow", "honey", "ivory", "lantern",
			"mire", "moss", "moon", "night", "rain", "raven", "rootbound", "sable",
			"shadow", "shiver", "silver", "smoke", "spire", "star", "storm", "sun",
			"tangle", "thorned", "veil", "winter"
	};
	private static final String[] WOOD_NOUNS = {
			"acacia", "alder", "ash", "aspen", "baobab", "beech", "birch", "cedar",
			"chestnut", "cypress", "dogwood", "elder", "elm", "fir", "hawthorn", "hazel",
			"hemlock", "hornbeam", "juniper", "larch", "laurel", "linden", "locust",
			"mahogany", "mangrove", "maple", "myrtle", "oak", "olive", "pine", "poplar",
			"redwood", "rowan", "sequoia", "spruce", "sycamore", "tamarack", "teak",
			"walnut", "willow", "witchwood", "yew"
	};
	private static final String[] WOOD_COMPOUND_PREFIXES = {
			"amber", "briar", "cinder", "dawn", "dusk", "ember", "frost", "ghost",
			"gloom", "gold", "hollow", "iron", "lantern", "moon", "moss", "night",
			"raven", "shadow", "silver", "star", "storm", "sun", "thorn", "veil", "winter"
	};
	private static final String[] WOOD_COMPOUND_ROOTS = {
			"alder", "ash", "briar", "cedar", "elm", "fir", "hazel", "laurel",
			"linden", "oak", "pine", "rowan", "spruce", "thorn", "willow", "yew"
	};
	private static final String[] RESERVED_WOOD_FORM_WORDS = {
			"bark", "grain", "heartwood", "leaves", "log", "lumber", "plank", "planks",
			"sapling", "timber", "wood"
	};

	/*
	 * Leaves normally inherit their wood species. These are only used as a
	 * defensive fallback if leaves are ever generated without a parent wood.
	 */
	private static final String[] LEAVES_ADJECTIVES = {
			"autumn", "bright", "crimson", "ember", "frost", "jade", "moon", "pale",
			"shadow", "silver", "spring", "storm", "sunlit", "verdant"
	};
	private static final String[] LEAVES_NOUNS = {
			"canopy", "fronds", "foliage", "needles", "sprays", "thicket", "boughs", "plumes"
	};

	private static final Set<String> USED_MATERIAL_MODEL_NAMES = new HashSet<>();
	private static final Map<Integer, Set<String>> USED_LEAF_DESCRIPTORS_BY_WOOD = new HashMap<>();

	private MaterialNames() {}

	public static void reset() {
		USED_MATERIAL_MODEL_NAMES.clear();
		USED_LEAF_DESCRIPTORS_BY_WOOD.clear();
	}

	public static String claimModelName(Random random, Family family) {
		String scope = family.name().toLowerCase(Locale.ROOT);
		for (int attempt = 0; attempt < MAX_MATERIAL_NAME_REROLLS; attempt++) {
			String base = switch (family) {
				case STONE -> stoneMaterialModelName(random);
				case WOOD -> woodMaterialModelName(random);
				case LEAVES -> descriptiveMaterialName(random, LEAVES_ADJECTIVES, LEAVES_NOUNS);
			};
			if (!isValidMaterialModelName(base, family)) {
				continue;
			}
			if (USED_MATERIAL_MODEL_NAMES.add(scope + "/" + base)) {
				return base;
			}
		}
		throw new IllegalStateException("Could not generate a unique " + scope + " material name");
	}

	private static String stoneMaterialModelName(Random random) {
		float roll = random.nextFloat();
		if (roll < 0.28F) {
			return pick(random, STONE_NOUNS);
		}
		if (roll < 0.78F) {
			return descriptiveMaterialName(random, STONE_ADJECTIVES, STONE_NOUNS);
		}

		String invented = smoothJoin(pick(random, RAA_STONE_CORES), pick(random, RAA_STONE_SUFFIXES));
		return random.nextFloat() < 0.22F
				? pick(random, STONE_ADJECTIVES) + "_" + invented
				: invented;
	}

	private static String woodMaterialModelName(Random random) {
		float roll = random.nextFloat();
		if (roll < 0.25F) {
			return pick(random, WOOD_NOUNS);
		}
		if (roll < 0.72F) {
			return descriptiveMaterialName(random, WOOD_ADJECTIVES, WOOD_NOUNS);
		}

		return smoothJoin(pick(random, WOOD_COMPOUND_PREFIXES), pick(random, WOOD_COMPOUND_ROOTS));
	}

	private static String descriptiveMaterialName(Random random, String[] adjectives, String[] nouns) {
		for (int attempt = 0; attempt < 12; attempt++) {
			String adjective = pick(random, adjectives);
			String noun = pick(random, nouns);
			if (!isAwkwardWordPair(adjective, noun)) {
				return adjective + "_" + noun;
			}
		}
		return pick(random, nouns);
	}

	private static boolean isAwkwardWordPair(String adjective, String noun) {
		if (adjective.equals(noun) || adjective.endsWith(noun) || noun.endsWith(adjective)) {
			return true;
		}

		String adjectiveStem = adjective;

		String substring = adjectiveStem.substring(0, adjectiveStem.length() - 2);

		if (adjectiveStem.endsWith("ed") && adjectiveStem.length() > 4) {
			adjectiveStem = substring;
		} else if (adjectiveStem.endsWith("ic") && adjectiveStem.length() > 4) {
			adjectiveStem = substring;
		}

		return adjectiveStem.length() >= 4 && noun.startsWith(adjectiveStem);
	}

	private static boolean isValidMaterialModelName(String name, Family family) {
		if (name == null || name.isBlank() || name.startsWith("_") || name.endsWith("_") || name.contains("__")) {
			return false;
		}
		if (family != Family.WOOD) {
			return true;
		}

		for (String part : name.split("_")) {
			if (isReservedWoodFormWord(part)) {
				return false;
			}
		}
		return true;
	}

	private static String smoothJoin(String base, String suffix) {
		if (base.endsWith(suffix)) {
			return base;
		}
		if (!base.isEmpty() && !suffix.isEmpty() && base.charAt(base.length() - 1) == suffix.charAt(0)) {
			return base + suffix.substring(1);
		}
		return base + suffix;
	}

	private static String pick(Random random, String[] values) {
		return values[random.nextInt(values.length)];
	}

	public static String displayName(String modelName) {
		StringBuilder out = new StringBuilder();
		for (String part : modelName.split("_")) {
			if (part.isBlank()) {
				continue;
			}
			if (!out.isEmpty()) {
				out.append(' ');
			}
			out.append(Character.toUpperCase(part.charAt(0)));
			if (part.length() > 1) {
				out.append(part.substring(1));
			}
		}
		return out.toString();
	}

	/**
	 * Builds a color-aware leaf name. The first leaf variant remains the plain,
	 * canonical species leaves; additional variants are named from their actual
	 * RGB tint, for example {@code Amber Salix} or {@code Dark Violet Salix}.
	 *
	 * <p>{@link #blockDisplayName(MaterialShape, String)} appends the final
	 * {@code Leaves} form word.
	 */
	public static String leafDisplayName(
			int woodIndex,
			String baseName,
			int rgb,
			int ordinal,
			int count
	) {
		if (count <= 1 || ordinal == 0) {
			return baseName;
		}

		Hsv hsv = Hsv.fromRgb(rgb);
		String hue = hueName(hsv);
		String descriptor = leafColorDescriptor(hsv, hue);
		Set<String> used = USED_LEAF_DESCRIPTORS_BY_WOOD.computeIfAbsent(woodIndex, ignored -> new HashSet<>());

		if (used.add(descriptor)) {
			return descriptor + " " + baseName;
		}

		for (String candidate : leafDescriptorFallbacks(hsv, hue, ordinal, count)) {
			if (used.add(candidate)) {
				return candidate + " " + baseName;
			}
		}

		// This is only a final collision guard. With at most seven variants, the
		// semantic fallbacks above should normally resolve every duplicate.
		return descriptor + " Variant " + (ordinal + 1) + " " + baseName;
	}

	private static String leafColorDescriptor(Hsv hsv, String hue) {
		if (hsv.saturation() < 0.12F) {
			return hue;
		}
		if (hsv.value() < 0.30F) {
			return "Dusky " + hue;
		}
		if (hsv.value() < 0.43F) {
			return "Dark " + hue;
		}
		if (hsv.value() > 0.86F && hsv.saturation() < 0.48F) {
			return "Pale " + hue;
		}
		if (hsv.value() > 0.86F) {
			return "Bright " + hue;
		}
		if (hsv.saturation() < 0.30F) {
			return "Muted " + hue;
		}
		if (hsv.saturation() > 0.78F) {
			return "Vivid " + hue;
		}
		return hue;
	}

	private static String[] leafDescriptorFallbacks(Hsv hsv, String hue, int ordinal, int count) {
		String relative = ordinal < Math.max(1, count / 2) ? "Deep " : "Pale ";
		String saturation = hsv.saturation() < 0.50F ? "Soft " : "Rich ";
		String brightness = hsv.value() < 0.55F ? "Shadowed " : "Luminous ";
		return new String[] {
				hue,
				relative + hue,
				saturation + hue,
				brightness + hue,
				"Autumnal " + hue,
				"Radiant " + hue
		};
	}

	private static String hueName(Hsv hsv) {
		if (hsv.saturation() < 0.12F) {
			if (hsv.value() >= 0.86F) return "White";
			if (hsv.value() >= 0.68F) return "Silver";
			if (hsv.value() >= 0.45F) return "Gray";
			if (hsv.value() >= 0.25F) return "Ashen";
			return "Black";
		}

		float hue = hsv.hue();
		if (hue < 12.0F || hue >= 345.0F) return "Crimson";
		if (hue < 28.0F) return "Vermilion";
		if (hue < 45.0F) return "Copper";
		if (hue < 60.0F) return "Amber";
		if (hue < 78.0F) return "Golden";
		if (hue < 100.0F) return "Lime";
		if (hue < 145.0F) return "Verdant";
		if (hue < 175.0F) return "Jade";
		if (hue < 200.0F) return "Teal";
		if (hue < 225.0F) return "Azure";
		if (hue < 250.0F) return "Cobalt";
		if (hue < 275.0F) return "Indigo";
		if (hue < 300.0F) return "Violet";
		if (hue < 325.0F) return "Magenta";
		if (hue < 345.0F) return "Rose";
		return "Crimson";
	}

	public static String blockDisplayName(MaterialShape shape, String materialName) {
		String baseName = shape.family() == MaterialDefinition.Family.STONE
				? materialName
				: stripTrailingWoodFormWord(materialName);

		return switch (shape.shapeId()) {
			case "stone" -> baseName;
			case "wall" -> baseName + " Wall";
			case "bricks" -> baseName + " Bricks";
			case "brick_stairs" -> baseName + " Brick Stairs";
			case "brick_slab" -> baseName + " Brick Slab";
			case "brick_wall" -> baseName + " Brick Wall";

			case "polished" -> "Polished " + baseName;
			case "polished_stairs" -> "Polished " + baseName + " Stairs";
			case "polished_slab" -> "Polished " + baseName + " Slab";
			case "polished_wall" -> "Polished " + baseName + " Wall";
			case "chiseled" -> "Chiseled " + baseName;
			case "tiles" -> baseName + " Tiles";

			case "log" -> baseName + " Log";
			case "stripped_log" -> "Stripped " + baseName + " Log";
			case "wood" -> woodBlockDisplayName(baseName);
			case "stripped_wood" -> "Stripped " + woodBlockDisplayName(baseName);
			case "planks" -> baseName + " Planks";
			case "stairs" -> baseName + " Stairs";
			case "slab" -> baseName + " Slab";
			case "fence" -> baseName + " Fence";
			case "fence_gate" -> baseName + " Fence Gate";
			case "door" -> baseName + " Door";
			case "trapdoor" -> baseName + " Trapdoor";
			case "button" -> baseName + " Button";
			case "pressure_plate" -> baseName + " Pressure Plate";
			case "leaves" -> baseName + " Leaves";
			case "sapling" -> baseName + " Sapling";
			default -> baseName + " Block";
		};
	}

	private static String stripTrailingWoodFormWord(String materialName) {
		String trimmed = materialName.trim();
		int separator = trimmed.lastIndexOf(' ');
		if (separator <= 0) {
			return trimmed;
		}

		String trailingWord = trimmed.substring(separator + 1).toLowerCase(Locale.ROOT);
		return isReservedWoodFormWord(trailingWord)
				? trimmed.substring(0, separator)
				: trimmed;
	}

	private static boolean isReservedWoodFormWord(String word) {
		for (String reserved : RESERVED_WOOD_FORM_WORDS) {
			if (reserved.equals(word)) {
				return true;
			}
		}
		return false;
	}

	private static String woodBlockDisplayName(String materialName) {
		return materialName.toLowerCase(Locale.ROOT).endsWith("wood")
				? materialName
				: materialName + " Wood";
	}

	public enum Family {
		STONE,
		WOOD,
		LEAVES
	}

	private record Hsv(float hue, float saturation, float value) {

		private static Hsv fromRgb(int rgb) {
			float red = ((rgb >> 16) & 0xFF) / 255.0F;
			float green = ((rgb >> 8) & 0xFF) / 255.0F;
			float blue = (rgb & 0xFF) / 255.0F;

			float max = Math.max(red, Math.max(green, blue));
			float min = Math.min(red, Math.min(green, blue));
			float delta = max - min;

			float hue;
			if (delta == 0.0F) {
				hue = 0.0F;
			} else if (max == red) {
				hue = 60.0F * (((green - blue) / delta) % 6.0F);
			} else if (max == green) {
				hue = 60.0F * (((blue - red) / delta) + 2.0F);
			} else {
				hue = 60.0F * (((red - green) / delta) + 4.0F);
			}
			if (hue < 0.0F) {
				hue += 360.0F;
			}

			float saturation = max == 0.0F ? 0.0F : delta / max;
			return new Hsv(hue, saturation, max);
		}
	}
}