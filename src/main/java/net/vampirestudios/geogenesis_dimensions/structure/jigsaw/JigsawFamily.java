package net.vampirestudios.geogenesis_dimensions.structure.jigsaw;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.Identifier;
import net.vampirestudios.geogenesis_dimensions.structure.StructureBlocks;
import net.vampirestudios.geogenesis_dimensions.structure.StructureJson;
import net.vampirestudios.geogenesis_dimensions.structure.StructurePalette;
import net.vampirestudios.geogenesis_dimensions.structure.TemplateBuilder;
import net.vampirestudios.packwright.api.RuntimeResourcePack;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

import static net.vampirestudios.geogenesis_dimensions.GeogenesisDimensions.MOD_ID;
import static net.vampirestudios.geogenesis_dimensions.structure.StructureJson.id;

/**
 * One multi-piece jigsaw structure of one dimension: names its templates, pools, processor list
 * and connectors, and writes them to the data pack.
 *
 * <p>Connectors face out of their piece's bounding box, so a child piece always lands next to
 * its parent instead of inside it. Names are shared across dimensions; pools are per dimension
 * because the templates are built from the dimension's own materials.</p>
 */
final class JigsawFamily {

	private final JigsawStructures.Context context;
	private final String name;

	JigsawFamily(JigsawStructures.Context context, String name) {
		this.context = context;
		this.name = name;
	}

	StructurePalette palette() {
		return context.palette();
	}

	JigsawStructures.Context context() {
		return context;
	}

	/** Shared connector name, e.g. {@code geogenesis_dimensions:catacombs/door}. */
	String connector(String connector) {
		return MOD_ID + ":" + name + "/" + connector;
	}

	/** This dimension's pool id for the family, e.g. {@code geogenesis_dimensions:<dim>/catacombs/passages}. */
	String pool(String pool) {
		return poolId(pool).toString();
	}

	Identifier poolId(String pool) {
		return id(context.dimensionPath() + "/" + name + "/" + pool);
	}

	Identifier structureId() {
		return id(context.dimensionPath() + "_" + name);
	}

	Identifier processorsId() {
		return id(context.dimensionPath() + "/" + name + "_weathering");
	}

	/** Writes one piece template and returns its pool location. */
	String template(String piece, byte[] nbt) {
		String path = context.dimensionPath() + "/jigsaw/" + name + "/" + piece;
		context.rrp().addData(id("structure/" + path + ".nbt"), nbt);
		return id(path).toString();
	}

	/** Starts a template pool; {@link Pool#write()} registers it. */
	Pool newPool(String pool) {
		return new Pool(poolId(pool));
	}

	void writeProcessors(List<String> rules) {
		StructureJson.ruleProcessorList(context.rrp(), processorsId(), rules);
	}

	/** Horizontal connector facing out of the piece; {@code facing} is north/east/south/west. */
	static void door(TemplateBuilder t, int x, int y, int z, String facing, String name, String target,
			String pool, CompoundTag finalState) {
		t.jigsaw(x, y, z, facing + "_up", name, target, pool, StructureBlocks.stateString(finalState), false);
	}

	/** Vertical connector; aligned joints keep stacked pieces in the same rotation. */
	static void vertical(TemplateBuilder t, int x, int y, int z, boolean up, String name, String target,
			String pool, CompoundTag finalState, boolean rollable) {
		t.jigsaw(x, y, z, (up ? "up" : "down") + "_north", name, target, pool,
				StructureBlocks.stateString(finalState), rollable);
	}

	/** Builds a template and returns its bytes; keeps piece builders to one expression. */
	static byte[] build(int width, int height, int depth, Consumer<TemplateBuilder> body) {
		TemplateBuilder template = new TemplateBuilder(width, height, depth);
		body.accept(template);
		return template.build();
	}

	final class Pool {
		private final Identifier id;
		private final List<StructureJson.PoolElement> elements = new ArrayList<>();
		private String fallback = "minecraft:empty";

		private Pool(Identifier id) {
			this.id = id;
		}

		/** Adds a rigid piece using the family's weathering processors. */
		Pool add(String piece, int weight, byte[] nbt) {
			return add(piece, weight, nbt, StructureJson.Projection.RIGID);
		}

		Pool add(String piece, int weight, byte[] nbt, StructureJson.Projection projection) {
			elements.add(new StructureJson.PoolElement(template(piece, nbt), weight, projection, processorsId().toString()));
			return this;
		}

		Pool fallback(String poolName) {
			this.fallback = pool(poolName);
			return this;
		}

		void write() {
			StructureJson.templatePool(context.rrp(), id, elements, fallback);
		}
	}
}
