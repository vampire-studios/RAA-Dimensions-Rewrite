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

	/*
	 * Texture/structural stone adjectives that fit any color ("Veined Marble", "Banded Slate").
	 * Color words are chosen separately from the material's actual RGB tint so green stone
	 * is never named "Crimson Basalt".
	 */
	private static final String[] STONE_TEXTURE_ADJECTIVES = {
			"ancient", "banded", "bedded", "coarse", "columnar", "craggy", "crystalline",
			"deep", "flaky", "flecked", "foliated", "fractured", "frosted", "glacial",
			"glassy", "grainy", "granular", "layered", "lichened", "marbled", "mottled",
			"pitted", "porous", "ribbed", "rimed", "rough", "scoured", "sheared",
			"silky", "speckled", "streaked", "striated", "veined", "vitreous", "weathered"
	};
	private static final String[] STONE_ADJECTIVES = {
			"amber", "ancient", "ashen", "auric", "azure", "banded", "bedded", "black",
			"bone", "cobalt", "coarse", "columnar", "craggy", "crimson", "crystalline",
			"deep", "dusky", "flaky", "flecked", "foliated", "fractured", "frosted",
			"gilded", "glacial", "glassy", "grainy", "granular", "honey", "ivory", "jade",
			"layered", "lichened", "marbled", "mottled", "ochre", "olive", "opal", "pale",
			"pearl", "pitted", "porous", "ribbed", "rimed", "rose", "rough", "russet",
			"rusty", "sable", "scoured", "sheared", "silky", "silver", "smoky", "speckled",
			"streaked", "striated", "umber", "veined", "violet", "vitreous", "weathered", "white"
	};
	/*
	 * Real rock and mineral names. Cinnabar and sulfur are vanilla stone families since 26.4
	 * (see VANILLA_FAMILY_NAMES), so they are not used here at all.
	 */
	private static final String[] STONE_NOUNS = {
			"alunite", "amphibolite", "andesite", "anorthosite", "aplite", "argillite",
			"arkose", "azurite", "barite", "basalt", "bluestone", "breccia", "calcite",
			"chalkstone", "charnockite", "chert", "dacite", "diabase", "diorite", "dolomite",
			"dunite", "eclogite", "epidote", "feldspar", "felsite", "flagstone", "flint",
			"fluorite", "gabbro", "galena", "gneiss", "granite", "granulite", "greenstone",
			"greywacke", "gypsum", "hematite", "hornfels", "ignimbrite", "ironstone",
			"jasper", "kimberlite", "latite", "lherzolite", "limestone", "magnetite",
			"malachite", "marble", "marlstone", "mica", "migmatite", "monzonite", "mudstone",
			"mylonite", "nephelinite", "norite", "novaculite", "obsidian", "olivine", "onyx",
			"orpiment", "pegmatite", "peridotite", "phonolite", "phyllite", "pitchstone",
			"porphyry", "pumice", "pyrite", "quartzite", "realgar", "rhyolite", "sanidine",
			"sardonyx", "schist", "scoria", "serpentine", "shale", "siderite", "siltstone",
			"skarn", "slate", "soapstone", "spilite", "syenite", "talcstone", "trachyte",
			"travertine", "troctolite", "tuff", "wacke", "whinstone"
	};
	/*
	 * Invented stones: a short core plus a mineral-style ending ("Thaurite", "Eldspar",
	 * "Vulkolite"). Endings that are whole rock names ("schist", "shale") made unreadable
	 * clusters like "Granschist", and bare "-en"/"-on" read as typos.
	 */
	private static final String[] RAA_STONE_CORES = {
			"aer", "aldr", "arx", "bren", "brun", "cairn", "caldr", "corv", "dorn", "drak",
			"dral", "dusk", "eld", "falk", "ferr", "gald", "garn", "grom", "hald", "harn",
			"kald", "karn", "kaur", "kor", "krag", "lor", "mald", "marn", "morth", "myr",
			"nord", "nox", "orun", "pyr", "rald", "rav", "rhon", "sarn", "skarn", "solm",
			"storn", "tarn", "thaur", "thorn", "torv", "uln", "vael", "vald", "vorn", "vulk",
			"wyr", "zarn"
	};
	private static final String[] RAA_STONE_SUFFIXES = {
			"ite", "yte", "ine", "olite", "olith", "lith", "spar", "stone", "rock", "marl", "fels"
	};

	/**
	 * Names vanilla already uses for a whole block family. A generated material may not be
	 * exactly one of these, or it would duplicate vanilla's blocks ("Oak Planks", "Basalt",
	 * "Cinnabar Bricks") under our namespace. As a modifier inside a longer name they are fine
	 * ("Ashen Tuff", "Weeping Spruce").
	 */
	private static final Set<String> VANILLA_FAMILY_NAMES = Set.of(
			// stone families
			"amethyst", "andesite", "basalt", "bedrock", "blackstone", "calcite", "cinnabar",
			"cobblestone", "copper", "deepslate", "diorite", "dripstone", "end_stone", "granite",
			"magma", "mud", "netherrack", "obsidian", "packed_mud", "prismarine", "purpur",
			"quartz", "red_sandstone", "resin", "sandstone", "soulshale", "stone", "sulfur",
			"terracotta", "tuff",
			// wood families
			"acacia", "bamboo", "birch", "cherry", "crimson", "dark_oak", "jungle", "mangrove",
			"oak", "pale_oak", "poplar", "spruce", "warped"
	);

	/**
	 * Words a stone name may not contain at all: vanilla minerals new enough that any
	 * "<something> Cinnabar" or "<something> Sulfur" reads as a variant of vanilla's family.
	 */
	private static final Set<String> VANILLA_STONE_WORDS = Set.of("cinnabar", "sulfur");

	/**
	 * Rock words a wood name may not contain anywhere, including inside a one-word compound
	 * ("Stonepine"): "Stone Pine Planks" or "Cragwillow Door" reads as a stone block.
	 */
	private static final String[] STONE_WORDS_IN_WOOD = {
			"stone", "rock", "crag", "flint", "slate", "granite", "marble", "boulder", "pebble"
	};

	/*
	 * Wood base names describe the tree/species, never a manufactured block form.
	 * Do not put bark/log/plank/timber/lumber/grain in these lists.
	 */
	/*
	 * Habitat/habit wood adjectives that fit any color ("Weeping Willow", "Mountain Ash").
	 * Color adjectives are matched to the wood's actual RGB tint when provided.
	 */
	private static final String[] WOOD_HABIT_ADJECTIVES = {
			"alpine", "bitter", "bog", "coastal", "creek", "dwarf", "fen",
			"field", "frost", "ghost", "glade", "grove", "heath", "highland", "hill",
			"hollow", "knotted", "lowland", "marsh", "meadow", "mist", "moon",
			"mountain", "ridge", "river", "shadow", "shore", "smoke", "snow",
			"storm", "swamp", "sweet", "twisted", "upland", "valley",
			"weeping", "wild", "winter"
	};
	private static final String[] WOOD_ADJECTIVES = {
			"alpine", "amber", "ashen", "bitter", "black", "blood", "bog", "coastal",
			"copper", "creek", "dusky", "dwarf", "ember", "fen", "field",
			"frost", "ghost", "glade", "golden", "gray", "grove", "heath", "highland",
			"hill", "hoary", "hollow", "ivory", "knotted", "lowland", "marsh", "meadow",
			"mist", "moon", "mountain", "red", "ridge", "river", "sable", "shadow",
			"shore", "silver", "smoke", "snow", "storm", "swamp", "sweet",
			"twisted", "upland", "valley", "weeping", "white", "wild", "winter"
	};
	private static final String[] WOOD_NOUNS = {
			"acacia", "alder", "ash", "aspen", "banyan", "baobab", "basswood", "beech",
			"birch", "boxwood", "buckeye", "butternut", "catalpa", "cedar", "chestnut",
			"corkwood", "cottonwood", "cypress", "dogwood", "ebony", "elder", "elm",
			"eucalyptus", "fir", "ginkgo", "hackberry", "hawthorn", "hazel", "hemlock",
			"hickory", "holly", "hornbeam", "ironwood", "jacaranda", "juniper", "kapok",
			"koa", "larch", "laurel", "linden", "locust", "magnolia", "mahogany",
			"mangrove", "maple", "mesquite", "mulberry", "myrtle", "oak", "olive",
			"osage", "paulownia", "pecan", "persimmon", "pine", "poplar", "redwood",
			"rosewood", "rowan", "sassafras", "sequoia", "spruce", "sumac", "sweetgum",
			"sycamore", "tamarack", "teak", "tupelo", "walnut", "wenge", "willow",
			"witchwood", "yew", "zebrawood"
	};
	/*
	 * One-word coined species ("Moonpine", "Blackthorn", "Duskwillow"). Prefixes are short
	 * so the word stays readable, and every root starts with a consonant: a vowel root
	 * glued to a consonant prefix ran together ("Nightalder", "Amberelm").
	 */
	private static final String[] WOOD_NEUTRAL_COMPOUND_PREFIXES = {
			"bog", "briar", "cloud", "dawn", "deep", "fen", "frost", "ghost",
			"gloom", "hearth", "iron", "mist", "moon", "moss", "night", "rain", "rime",
			"shade", "sky", "snow", "star", "storm", "sun", "thorn", "veil",
			"wind", "witch"
	};
	private static final String[] WOOD_COMPOUND_PREFIXES = {
			"black", "blood", "bog", "briar", "cloud", "dawn", "deep", "dusk",
			"ember", "fen", "frost", "ghost", "gloom", "gold", "hearth", "iron", "mist",
			"moon", "moss", "night", "rain", "rime", "shade", "silver", "sky", "snow",
			"star", "storm", "sun", "thorn", "veil", "wind", "witch"
	};
	private static final String[] WOOD_COMPOUND_ROOTS = {
			"beech", "birch", "briar", "cedar", "cypress", "fir", "hazel", "hemlock",
			"hickory", "holly", "juniper", "larch", "laurel", "linden", "locust",
			"maple", "myrtle", "pine", "poplar", "rowan", "spruce", "thorn", "walnut",
			"willow", "yew"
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
		return claimModelNameInternal(random, family, null);
	}

	/**
	 * Claims a unique material model name whose color adjectives (when rolled) match the
	 * material's actual RGB tint instead of clashing with it.
	 */
	public static String claimModelName(Random random, Family family, int rgb) {
		return claimModelNameInternal(random, family, Hsv.fromRgb(rgb));
	}

	private static String claimModelNameInternal(Random random, Family family, Hsv color) {
		String scope = family.name().toLowerCase(Locale.ROOT);
		for (int attempt = 0; attempt < MAX_MATERIAL_NAME_REROLLS; attempt++) {
			String base = switch (family) {
				case STONE -> stoneMaterialModelName(random, color);
				case WOOD -> woodMaterialModelName(random, color);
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

	private static String stoneMaterialModelName(Random random, Hsv color) {
		float roll = random.nextFloat();
		if (roll < 0.28F) {
			return pick(random, STONE_NOUNS);
		}
		String[] adjectives = stoneAdjectivesFor(random, color);
		if (roll < 0.78F) {
			return descriptiveMaterialName(random, adjectives, STONE_NOUNS);
		}

		String invented = smoothJoin(pick(random, RAA_STONE_CORES), pick(random, RAA_STONE_SUFFIXES));
		return random.nextFloat() < 0.22F
				? pick(random, adjectives) + "_" + invented
				: invented;
	}

	private static String[] stoneAdjectivesFor(Random random, Hsv color) {
		if (color == null) return STONE_ADJECTIVES;
		if (random.nextFloat() < 0.45F) return STONE_TEXTURE_ADJECTIVES;
		return stoneColorAdjectives(color);
	}

	private static String[] stoneColorAdjectives(Hsv hsv) {
		if (hsv.saturation() < 0.14F) {
			if (hsv.value() >= 0.80F) return new String[] {"white", "ivory", "pearl", "pale", "silver"};
			if (hsv.value() >= 0.50F) return new String[] {"silver", "pale", "ashen", "smoky", "bone"};
			if (hsv.value() >= 0.28F) return new String[] {"ashen", "smoky", "dusky", "sable"};
			return new String[] {"black", "sable", "dusky", "ashen"};
		}
		if (hsv.value() < 0.24F) {
			return new String[] {"black", "sable", "dusky", "smoky"};
		}
		float h = hsv.hue();
		if (h < 16.0F || h >= 338.0F) {
			return hsv.value() > 0.75F && hsv.saturation() < 0.45F
					? new String[] {"rose", "pale", "opal"}
					: new String[] {"crimson", "russet", "rusty", "rose"};
		}
		if (h < 38.0F) {
			return hsv.value() < 0.45F
					? new String[] {"umber", "russet", "rusty"}
					: new String[] {"amber", "ochre", "russet", "rusty", "honey"};
		}
		if (h < 68.0F) {
			return hsv.value() < 0.48F
					? new String[] {"umber", "ochre", "olive"}
					: new String[] {"amber", "auric", "gilded", "honey", "ochre"};
		}
		if (h < 165.0F) return new String[] {"jade", "olive"};
		if (h < 252.0F) return new String[] {"azure", "cobalt", "opal"};
		return new String[] {"violet", "opal", "rose"};
	}

	/**
	 * Glues a compound species name together, or returns null when the seam would read
	 * badly: a doubled letter ("Thornthorn", "Witchhazel" losing its break) or a root
	 * already inside the prefix.
	 */
	private static String compoundWoodName(Random random, Hsv color) {
		String[] prefixes = woodCompoundPrefixesFor(random, color);
		String prefix = pick(random, prefixes);
		String root = pick(random, WOOD_COMPOUND_ROOTS);
		if (prefix.equals(root) || prefix.charAt(prefix.length() - 1) == root.charAt(0)) {
			return null;
		}
		return prefix + root;
	}

	private static String woodMaterialModelName(Random random, Hsv color) {
		float roll = random.nextFloat();
		if (roll < 0.25F) {
			return pick(random, WOOD_NOUNS);
		}
		if (roll < 0.72F) {
			return descriptiveMaterialName(random, woodAdjectivesFor(random, color), WOOD_NOUNS);
		}

		return compoundWoodName(random, color);
	}

	private static String[] woodAdjectivesFor(Random random, Hsv color) {
		if (color == null) return WOOD_ADJECTIVES;
		if (random.nextFloat() < 0.55F) return WOOD_HABIT_ADJECTIVES;
		return woodColorAdjectives(color);
	}

	private static String[] woodColorAdjectives(Hsv hsv) {
		if (hsv.saturation() < 0.14F) {
			if (hsv.value() >= 0.78F) return new String[] {"white", "ivory", "silver", "hoary"};
			if (hsv.value() >= 0.45F) return new String[] {"gray", "silver", "ashen", "hoary"};
			return new String[] {"black", "sable", "dusky", "ashen"};
		}
		if (hsv.value() < 0.25F) {
			return new String[] {"black", "sable", "dusky"};
		}
		float h = hsv.hue();
		if (h < 18.0F || h >= 335.0F) return new String[] {"red", "blood", "ember"};
		if (h < 42.0F) return new String[] {"copper", "amber", "ember", "red"};
		if (h < 70.0F) return new String[] {"amber", "golden", "copper"};
		// Exotic green/blue/purple woods fall back to habitat/habit words rather than clashing warm colors
		return WOOD_HABIT_ADJECTIVES;
	}

	private static String[] woodCompoundPrefixesFor(Random random, Hsv color) {
		if (color == null) return WOOD_COMPOUND_PREFIXES;
		if (random.nextFloat() < 0.65F) return WOOD_NEUTRAL_COMPOUND_PREFIXES;
		if (color.saturation() < 0.14F) {
			return color.value() >= 0.55F
					? new String[] {"silver", "rime", "frost", "ghost"}
					: new String[] {"black", "dusk", "gloom", "shade"};
		}
		if (color.value() < 0.28F) return new String[] {"black", "dusk", "night", "shade"};
		float h = color.hue();
		if (h < 22.0F || h >= 335.0F) return new String[] {"blood", "ember"};
		if (h < 68.0F) return new String[] {"ember", "gold", "sun"};
		return WOOD_NEUTRAL_COMPOUND_PREFIXES;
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

	/**
	 * Rejects pairs that repeat themselves: the same word ("Ash Ash"), one containing the
	 * other ("Ashen Ash"), or two words sharing a root ("Olive Olivine", "Marbled Marble",
	 * "Glacial Glacier").
	 */
	private static boolean isAwkwardWordPair(String adjective, String noun) {
		if (adjective.equals(noun)
				|| adjective.startsWith(noun) || noun.startsWith(adjective)
				|| adjective.endsWith(noun) || noun.endsWith(adjective)) {
			return true;
		}
		return adjective.length() >= 4 && noun.length() >= 4
				&& adjective.regionMatches(0, noun, 0, 4);
	}

	private static boolean isValidMaterialModelName(String name, Family family) {
		if (name == null || name.isBlank() || name.startsWith("_") || name.endsWith("_") || name.contains("__")) {
			return false;
		}
		if (VANILLA_FAMILY_NAMES.contains(name)) {
			return false;
		}
		if (family == Family.WOOD) {
			for (String stoneWord : STONE_WORDS_IN_WOOD) {
				if (name.contains(stoneWord)) {
					return false;
				}
			}
		}

		for (String part : name.split("_")) {
			if (family == Family.STONE && VANILLA_STONE_WORDS.contains(part)) {
				return false;
			}
			if (family == Family.WOOD && isReservedWoodFormWord(part)) {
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
		// Plain color words, since these stack with "Dark"/"Pale"/"Vivid" ("Vivid Verdant" read oddly)
		if (hue < 12.0F || hue >= 345.0F) return "Crimson";
		if (hue < 28.0F) return "Scarlet";
		if (hue < 45.0F) return "Copper";
		if (hue < 60.0F) return "Amber";
		if (hue < 78.0F) return "Golden";
		if (hue < 100.0F) return "Lime";
		if (hue < 145.0F) return "Green";
		if (hue < 175.0F) return "Jade";
		if (hue < 200.0F) return "Teal";
		if (hue < 225.0F) return "Azure";
		if (hue < 250.0F) return "Blue";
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