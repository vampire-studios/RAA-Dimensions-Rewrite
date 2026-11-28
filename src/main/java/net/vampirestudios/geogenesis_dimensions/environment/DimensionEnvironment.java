package net.vampirestudios.geogenesis_dimensions.environment;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.vampirestudios.geogenesis_dimensions.GeogenesisDimensionsConfig;
import net.vampirestudios.packwright.assets.lang.Lang;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import static net.vampirestudios.geogenesis_dimensions.GeogenesisDimensions.MOD_ID;
import static net.vampirestudios.geogenesis_dimensions.GeogenesisDimensions.modId;

/**
 * Runtime world rules for generated dimensions: lowered or heightened gravity,
 * hazardous atmospheres (with indoor shelter detection), beneficial lucid resonance,
 * and arrival title banners.
 *
 * <p>Gravity and knockback modifiers are transient, so entities leaving the dimension
 * never retain stale attribute modifiers.</p>
 */
public final class DimensionEnvironment {

	/** A hazardous atmosphere, and what keeps a player safe from it. */
	public enum Hazard {
		NONE("none"),
		/** Poisons anyone outdoors without a helmet or water breathing. */
		TOXIC("toxic"),
		/** Freezes anyone outdoors not wearing leather and not near warmth. */
		FREEZING("freezing"),
		/** Sets anyone under the open sky alight unless they have fire resistance or are in water or rain. */
		SCORCHING("scorching"),
		/** Corrupted miasma: pulses darkness and wither unless indoors or near soul-fire/beacons. */
		MIASMA("miasma"),
		/** Thin exosphere on lunar/planetoid worlds: saps stamina outdoors without a helmet or water breathing. */
		THIN_AIR("thin_air"),
		/** Crushing abyssal depths: slows movement and mining underwater unless protected by water breathing or conduit power. */
		PRESSURE("pressure"),
		/** Dense alien spores: induces brief nausea and weakness outdoors without a helmet or regeneration. */
		SPORE_BLIGHT("spore_blight");

		private final String id;

		Hazard(String id) {
			this.id = id;
		}

		public String id() {
			return id;
		}

		String warningKey() {
			return MOD_ID + ".environment.hazard." + id;
		}
	}

	/** A beneficial dimensional resonance. */
	public enum Boon {
		NONE("none"),
		/** Lucid resonance: grants gentle night vision, swiftness, and haste pulses. */
		LUCID("lucid"),
		/** Verdant vitality: gently restores health when injured and grants minor resilience. */
		VITALITY("vitality"),
		/** Aetherial updrafts: grants high leaps and soft landings across skyborne worlds. */
		AETHERIAL("aetherial"),
		/** Tidal grace: grants water breathing and swift swimming in aquatic worlds. */
		TIDAL_GRACE("tidal_grace"),
		/** Crystal clarity: sharpens sight and mining speed in crystalline realms. */
		CRYSTAL_CLARITY("crystal_clarity");

		private final String id;

		Boon(String id) {
			this.id = id;
		}

		public String id() {
			return id;
		}

		String noticeKey() {
			return MOD_ID + ".environment.boon." + id;
		}
	}

	/** One dimension's rules; {@code gravityScale} 1.0 is normal gravity. */
	public record Effects(double gravityScale, Hazard hazard, Boon boon) {
		public static final Effects NORMAL = new Effects(1.0, Hazard.NONE, Boon.NONE);

		public Effects(double gravityScale, Hazard hazard) {
			this(gravityScale, hazard, Boon.NONE);
		}

		public boolean lowGravity() {
			return gravityScale < 0.999;
		}

		public boolean highGravity() {
			return gravityScale > 1.001;
		}

		public boolean alteredGravity() {
			return lowGravity() || highGravity();
		}

		public boolean isNormal() {
			return !alteredGravity() && hazard == Hazard.NONE && boon == Boon.NONE;
		}
	}

	private static final Identifier GRAVITY_MODIFIER = modId("dimension_gravity");
	private static final Identifier FALL_DAMAGE_MODIFIER = modId("dimension_gravity_fall_damage");
	private static final Identifier HIGH_GRAVITY_KNOCKBACK_MODIFIER = modId("high_gravity_knockback_resistance");
	private static final int CHECK_INTERVAL = 20;
	private static final int WARMTH_RADIUS = 4;
	private static final int WARD_RADIUS = 5;

	private static final Map<ResourceKey<Level>, Effects> EFFECTS = new ConcurrentHashMap<>();
	private static final Map<UUID, ResourceKey<Level>> LAST_DIMENSION = new ConcurrentHashMap<>();

	private DimensionEnvironment() {}

	public static void init() {
		ServerTickEvents.END_SERVER_TICK.register(DimensionEnvironment::tickServer);
		ServerEntityEvents.ENTITY_LOAD.register((entity, level) -> {
			if (entity instanceof LivingEntity living && !(entity instanceof ServerPlayer)) {
				applyGravity(living, effectsFor(level.dimension()));
			}
		});
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> LAST_DIMENSION.clear());
		ServerPlayConnectionEvents.DISCONNECT.register((handler, server) ->
				LAST_DIMENSION.remove(handler.getPlayer().getUUID()));
	}

	/** Forgets every dimension's rules; called before a world's dimensions are (re)generated. */
	public static void clear() {
		EFFECTS.clear();
		LAST_DIMENSION.clear();
	}

	public static void register(ResourceKey<Level> dimension, Effects effects) {
		if (effects.isNormal()) {
			EFFECTS.remove(dimension);
		} else {
			EFFECTS.put(dimension, effects);
		}
	}

	public static Effects effectsFor(ResourceKey<Level> dimension) {
		return EFFECTS.getOrDefault(dimension, Effects.NORMAL);
	}

	/** Text appended to a dimension's portal label, e.g. {@code ", Low gravity, Toxic air"}. */
	public static String labelSuffix(ResourceKey<Level> dimension) {
		Effects effects = effectsFor(dimension);
		StringBuilder suffix = new StringBuilder();
		if (effects.lowGravity()) suffix.append(", Low gravity");
		else if (effects.highGravity()) suffix.append(", High gravity");
		switch (effects.hazard()) {
			case TOXIC -> suffix.append(", Toxic air");
			case FREEZING -> suffix.append(", Deadly cold");
			case SCORCHING -> suffix.append(", Burning sky");
			case MIASMA -> suffix.append(", Corrupted miasma");
			case THIN_AIR -> suffix.append(", Thin atmosphere");
			case PRESSURE -> suffix.append(", Crushing depths");
			case SPORE_BLIGHT -> suffix.append(", Spore blight");
			case NONE -> {
			}
		}
		switch (effects.boon()) {
			case LUCID -> suffix.append(", Lucid resonance");
			case VITALITY -> suffix.append(", Verdant vitality");
			case AETHERIAL -> suffix.append(", Aetherial updrafts");
			case TIDAL_GRACE -> suffix.append(", Tidal grace");
			case CRYSTAL_CLARITY -> suffix.append(", Crystal clarity");
			case NONE -> {
			}
		}
		return suffix.toString();
	}

	/** English text for the arrival warnings and boons. */
	public static void addLangEntries(Lang lang) {
		lang.entry(Hazard.TOXIC.warningKey(), "The air here is toxic. Wear a helmet or seek shelter indoors.");
		lang.entry(Hazard.FREEZING.warningKey(), "The cold here is deadly. Wear leather, seek shelter, or stay near a fire.");
		lang.entry(Hazard.SCORCHING.warningKey(), "The sky here burns. Seek shade, shelter, water, or fire resistance.");
		lang.entry(Hazard.MIASMA.warningKey(), "A corrupted miasma lingers here. Seek shelter or stand near soul fire.");
		lang.entry(Hazard.THIN_AIR.warningKey(), "The atmosphere is thin here. Wear a helmet, drink water breathing, or shelter indoors.");
		lang.entry(Hazard.PRESSURE.warningKey(), "Crushing pressure weighs on the depths here. Use water breathing or conduit power underwater.");
		lang.entry(Hazard.SPORE_BLIGHT.warningKey(), "Dense spores drift in the air. Wear a helmet or seek shelter indoors.");
		lang.entry(Boon.LUCID.noticeKey(), "A lucid resonance sharpens your senses here.");
		lang.entry(Boon.VITALITY.noticeKey(), "A verdant vitality mends your wounds in this realm.");
		lang.entry(Boon.AETHERIAL.noticeKey(), "Aetherial updrafts lighten your leaps and cushion your falls.");
		lang.entry(Boon.TIDAL_GRACE.noticeKey(), "Tidal grace grants effortless breath and swiftness beneath the waves.");
		lang.entry(Boon.CRYSTAL_CLARITY.noticeKey(), "Crystalline clarity heightens your sight and swings.");
		lang.entry(MOD_ID + ".environment.low_gravity", "Gravity is weak here.");
		lang.entry(MOD_ID + ".environment.high_gravity", "Gravity pulls heavily here.");
	}

	private static void tickServer(MinecraftServer server) {
		if (server.getTickCount() % CHECK_INTERVAL != 0) return;
		for (ServerPlayer player : server.getPlayerList().getPlayers()) {
			ResourceKey<Level> dimension = player.level().dimension();
			Effects effects = effectsFor(dimension);
			applyGravity(player, effects);

			ResourceKey<Level> previous = LAST_DIMENSION.put(player.getUUID(), dimension);
			if (!dimension.equals(previous)) {
				notifyOnArrival(player, dimension, effects);
			}

			if (!player.isCreative() && !player.isSpectator()) {
				if (effects.hazard() != Hazard.NONE) {
					applyHazard(player, effects.hazard());
				}
				if (effects.boon() != Boon.NONE) {
					applyBoon(player, effects.boon());
				}
			}
		}
	}

	private static void notifyOnArrival(ServerPlayer player, ResourceKey<Level> dimension, Effects effects) {
		if (effects.hazard() != Hazard.NONE) {
			player.sendOverlayMessage(Component.translatable(effects.hazard().warningKey()));
		} else if (effects.boon() != Boon.NONE) {
			player.sendOverlayMessage(Component.translatable(effects.boon().noticeKey()));
		} else if (effects.lowGravity()) {
			player.sendOverlayMessage(Component.translatable(MOD_ID + ".environment.low_gravity"));
		} else if (effects.highGravity()) {
			player.sendOverlayMessage(Component.translatable(MOD_ID + ".environment.high_gravity"));
		}
	}

	/** Adds, updates, or removes gravity modifiers so they always match the entity's current dimension. */
	private static void applyGravity(LivingEntity entity, Effects effects) {
		GeogenesisDimensionsConfig.EnvironmentSettings env = GeogenesisDimensionsConfig.active().environmentSettings();
		boolean applyLow = env.lowGravityEnabled() && effects.lowGravity();
		boolean applyHigh = env.highGravityEnabled() && effects.highGravity();
		boolean wanted = applyLow || applyHigh;
		double scale = effects.gravityScale();
		setModifier(entity, Attributes.GRAVITY, GRAVITY_MODIFIER, wanted, scale - 1.0,
				AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
		setModifier(entity, Attributes.FALL_DAMAGE_MULTIPLIER, FALL_DAMAGE_MODIFIER, wanted, scale - 1.0,
				AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
		// Heavy gravity anchors entities firmly against knockback
		setModifier(entity, Attributes.KNOCKBACK_RESISTANCE, HIGH_GRAVITY_KNOCKBACK_MODIFIER,
				applyHigh, 0.25, AttributeModifier.Operation.ADD_VALUE);
	}

	private static void setModifier(
			LivingEntity entity,
			Holder<Attribute> attribute,
			Identifier id,
			boolean wanted,
			double amount,
			AttributeModifier.Operation operation
	) {
		AttributeInstance instance = entity.getAttribute(attribute);
		if (instance == null) return;
		AttributeModifier existing = instance.getModifier(id);
		if (!wanted) {
			if (existing != null) instance.removeModifier(id);
			return;
		}
		if (existing != null && Math.abs(existing.amount() - amount) <= 1e-4 && existing.operation() == operation) {
			return;
		}
		if (existing != null) {
			instance.removeModifier(id);
		}
		instance.addTransientModifier(new AttributeModifier(id, amount, operation));
	}

	private static void applyHazard(ServerPlayer player, Hazard hazard) {
		if (!GeogenesisDimensionsConfig.active().environmentSettings().hazardsEnabled()) {
			return;
		}
		boolean sheltered = isSheltered(player);
		switch (hazard) {
			case TOXIC -> {
				if (sheltered) return;
				boolean protectedHead = !player.getItemBySlot(EquipmentSlot.HEAD).isEmpty();
				if (!protectedHead && !player.hasEffect(MobEffects.WATER_BREATHING) && !player.hasEffect(MobEffects.POISON)) {
					player.addEffect(new MobEffectInstance(MobEffects.POISON, 120, 0));
				}
			}
			case FREEZING -> {
				if (sheltered) return;
				if (player.canFreeze() && !nearWarmth(player)) {
					player.setTicksFrozen(Math.min(player.getTicksFrozen() + 3 * CHECK_INTERVAL, 300));
				}
			}
			case SCORCHING -> {
				ServerLevel level = (ServerLevel) player.level();
				if (!sheltered
						&& !player.hasEffect(MobEffects.FIRE_RESISTANCE)
						&& !player.isInWaterOrRain()
						&& level.canSeeSky(player.blockPosition().above())) {
					player.igniteForSeconds(3.0F);
				}
			}
			case MIASMA -> {
				if (sheltered || nearSoulWard(player) || player.hasEffect(MobEffects.REGENERATION)) return;
				if (!player.hasEffect(MobEffects.DARKNESS)) {
					player.addEffect(new MobEffectInstance(MobEffects.DARKNESS, 100, 0, true, false));
				}
				if (!player.hasEffect(MobEffects.WITHER)) {
					player.addEffect(new MobEffectInstance(MobEffects.WITHER, 80, 0, true, true));
				}
			}
			case THIN_AIR -> {
				if (sheltered) return;
				boolean protectedHead = !player.getItemBySlot(EquipmentSlot.HEAD).isEmpty();
				if (!protectedHead && !player.hasEffect(MobEffects.WATER_BREATHING)) {
					if (!player.hasEffect(MobEffects.MINING_FATIGUE)) {
						player.addEffect(new MobEffectInstance(MobEffects.MINING_FATIGUE, 80, 0, true, false));
					}
					if (!player.hasEffect(MobEffects.HUNGER)) {
						player.addEffect(new MobEffectInstance(MobEffects.HUNGER, 100, 0, true, false));
					}
				}
			}
			case PRESSURE -> {
				if (!player.isUnderWater()
						|| player.hasEffect(MobEffects.WATER_BREATHING)
						|| player.hasEffect(MobEffects.CONDUIT_POWER)) {
					return;
				}
				if (!player.hasEffect(MobEffects.SLOWNESS)) {
					player.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 80, 0, true, false));
				}
				if (!player.hasEffect(MobEffects.MINING_FATIGUE)) {
					player.addEffect(new MobEffectInstance(MobEffects.MINING_FATIGUE, 80, 0, true, false));
				}
				int air = player.getAirSupply();
				if (air > 15) {
					player.setAirSupply(air - 15);
				}
			}
			case SPORE_BLIGHT -> {
				if (sheltered) return;
				boolean protectedHead = !player.getItemBySlot(EquipmentSlot.HEAD).isEmpty();
				if (!protectedHead && !player.hasEffect(MobEffects.REGENERATION)) {
					if (!player.hasEffect(MobEffects.WEAKNESS)) {
						player.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 100, 0, true, false));
					}
					if (!player.hasEffect(MobEffects.NAUSEA) && player.tickCount % 100 < CHECK_INTERVAL) {
						player.addEffect(new MobEffectInstance(MobEffects.NAUSEA, 120, 0, true, false));
					}
				}
			}
			case NONE -> {
			}
		}
	}

	private static void applyBoon(ServerPlayer player, Boon boon) {
		if (!GeogenesisDimensionsConfig.active().environmentSettings().boonsEnabled()) {
			return;
		}
		switch (boon) {
			case LUCID -> {
				// Gentle ambient sensory clarity & mobility boon in Lucid worlds
				player.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, 260, 0, true, false));
				player.addEffect(new MobEffectInstance(MobEffects.SPEED, 60, 0, true, false));
				player.addEffect(new MobEffectInstance(MobEffects.HASTE, 60, 0, true, false));
			}
			case VITALITY -> {
				if (player.getHealth() < player.getMaxHealth() && !player.hasEffect(MobEffects.REGENERATION)) {
					player.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 80, 0, true, false));
				}
				player.addEffect(new MobEffectInstance(MobEffects.RESISTANCE, 60, 0, true, false));
			}
			case AETHERIAL -> {
				player.addEffect(new MobEffectInstance(MobEffects.JUMP_BOOST, 60, 1, true, false));
				player.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 60, 0, true, false));
			}
			case TIDAL_GRACE -> {
				player.addEffect(new MobEffectInstance(MobEffects.WATER_BREATHING, 80, 0, true, false));
				if (player.isInWater()) {
					player.addEffect(new MobEffectInstance(MobEffects.DOLPHINS_GRACE, 60, 0, true, false));
				}
			}
			case CRYSTAL_CLARITY -> {
				player.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, 260, 0, true, false));
				player.addEffect(new MobEffectInstance(MobEffects.HASTE, 60, 1, true, false));
			}
			case NONE -> {
			}
		}
	}

	/**
	 * Indoor shelter check: true when the sky is blocked above the player and at least one
	 * sturdy overhead roof block sits within 10 blocks (e.g. Avalanche Shelter, Quarantine Ward,
	 * Drowned Dome, or a player-built refuge).
	 */
	private static boolean isSheltered(ServerPlayer player) {
		Level level = player.level();
		BlockPos start = player.blockPosition().above(2);
		if (level.canSeeSky(start)) return false;
		BlockPos.MutableBlockPos probe = new BlockPos.MutableBlockPos();
		int maxY = Math.min(level.getMaxY(), start.getY() + 10);
		for (int y = start.getY(); y <= maxY; y++) {
			probe.set(start.getX(), y, start.getZ());
			BlockState state = level.getBlockState(probe);
			if (!state.isAir() && state.getFluidState().isEmpty() && state.isSolidRender()) {
				return true;
			}
		}
		return false;
	}

	private static boolean nearWarmth(ServerPlayer player) {
		Level level = player.level();
		BlockPos centre = player.blockPosition();
		BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
		for (int dx = -WARMTH_RADIUS; dx <= WARMTH_RADIUS; dx++) {
			for (int dy = -2; dy <= 2; dy++) {
				for (int dz = -WARMTH_RADIUS; dz <= WARMTH_RADIUS; dz++) {
					pos.setWithOffset(centre, dx, dy, dz);
					if (isWarm(level.getBlockState(pos))) return true;
				}
			}
		}
		return false;
	}

	private static boolean isWarm(BlockState state) {
		if (state.is(Blocks.CAMPFIRE) || state.is(Blocks.SOUL_CAMPFIRE)) {
			return state.getValue(CampfireBlock.LIT);
		}
		return state.is(Blocks.FIRE) || state.is(Blocks.SOUL_FIRE) || state.is(Blocks.LAVA) || state.is(Blocks.MAGMA_BLOCK);
	}

	private static boolean nearSoulWard(ServerPlayer player) {
		Level level = player.level();
		BlockPos centre = player.blockPosition();
		BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
		for (int dx = -WARD_RADIUS; dx <= WARD_RADIUS; dx++) {
			for (int dy = -2; dy <= 3; dy++) {
				for (int dz = -WARD_RADIUS; dz <= WARD_RADIUS; dz++) {
					pos.setWithOffset(centre, dx, dy, dz);
					BlockState state = level.getBlockState(pos);
					if (state.is(Blocks.SOUL_LANTERN)
							|| state.is(Blocks.SOUL_TORCH)
							|| state.is(Blocks.SOUL_WALL_TORCH)
							|| state.is(Blocks.SOUL_FIRE)
							|| state.is(Blocks.BEACON)
							|| (state.is(Blocks.SOUL_CAMPFIRE) && state.getValue(CampfireBlock.LIT))) {
						return true;
					}
				}
			}
		}
		return false;
	}
}
