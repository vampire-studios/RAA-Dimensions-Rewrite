package net.vampirestudios.geogenesis_dimensions.structure;

import net.minecraft.resources.Identifier;
import net.vampirestudios.geogenesis_dimensions.BiomeKind;
import net.vampirestudios.geogenesis_dimensions.CivilizationSystem;
import net.vampirestudios.geogenesis_dimensions.SurfaceRuleGenerator;
import net.vampirestudios.geogenesis_dimensions.TerrainSelection;
import net.vampirestudios.geogenesis_dimensions.TerrainShape;
import net.vampirestudios.geogenesis_dimensions.TerrainTrait;
import net.vampirestudios.geogenesis_dimensions.material.MaterialAssignment;
import net.vampirestudios.geogenesis_dimensions.structure.megastructure.ElevatorShaftStructure;
import net.vampirestudios.geogenesis_dimensions.structure.megastructure.EmergencyStairwellStructure;
import net.vampirestudios.geogenesis_dimensions.structure.megastructure.FluorescentAtriumStructure;
import net.vampirestudios.geogenesis_dimensions.structure.megastructure.GrandHotelLobbyStructure;
import net.vampirestudios.geogenesis_dimensions.structure.megastructure.PoolroomsSanctuaryStructure;
import net.vampirestudios.geogenesis_dimensions.structure.megastructure.ServerControlRoomStructure;
import net.vampirestudios.geogenesis_dimensions.structure.megastructure.SurvivorOutpostStructure;
import net.vampirestudios.geogenesis_dimensions.structure.civilization.ArchiveVaultStructure;
import net.vampirestudios.geogenesis_dimensions.structure.civilization.ArtisanWorkshopStructure;
import net.vampirestudios.geogenesis_dimensions.structure.civilization.AstralOrreryStructure;
import net.vampirestudios.geogenesis_dimensions.structure.civilization.BarracksStructure;
import net.vampirestudios.geogenesis_dimensions.structure.civilization.BathhouseStructure;
import net.vampirestudios.geogenesis_dimensions.structure.civilization.ClocktowerStructure;
import net.vampirestudios.geogenesis_dimensions.structure.civilization.ConservatoryStructure;
import net.vampirestudios.geogenesis_dimensions.structure.civilization.CouncilHallStructure;
import net.vampirestudios.geogenesis_dimensions.structure.civilization.CrystalResonatorStructure;
import net.vampirestudios.geogenesis_dimensions.structure.civilization.FarmsteadStructure;
import net.vampirestudios.geogenesis_dimensions.structure.civilization.FoundryStructure;
import net.vampirestudios.geogenesis_dimensions.structure.civilization.GranaryStructure;
import net.vampirestudios.geogenesis_dimensions.structure.civilization.HunterShelterStructure;
import net.vampirestudios.geogenesis_dimensions.structure.civilization.LonghouseStructure;
import net.vampirestudios.geogenesis_dimensions.structure.civilization.MarketSquareStructure;
import net.vampirestudios.geogenesis_dimensions.structure.civilization.PalisadeCampStructure;
import net.vampirestudios.geogenesis_dimensions.structure.civilization.QuarantineWardStructure;
import net.vampirestudios.geogenesis_dimensions.structure.civilization.ScriptoriumStructure;
import net.vampirestudios.geogenesis_dimensions.structure.civilization.SiegeCampStructure;
import net.vampirestudios.geogenesis_dimensions.structure.civilization.SignalBonfireStructure;
import net.vampirestudios.geogenesis_dimensions.structure.civilization.TotemCircleStructure;
import net.vampirestudios.geogenesis_dimensions.structure.civilization.TravelerCampStructure;
import net.vampirestudios.geogenesis_dimensions.structure.civilization.WindmillStructure;
import net.vampirestudios.geogenesis_dimensions.structure.landmark.AmphitheaterStructure;
import net.vampirestudios.geogenesis_dimensions.structure.landmark.AqueductStructure;
import net.vampirestudios.geogenesis_dimensions.structure.landmark.ArchStructure;
import net.vampirestudios.geogenesis_dimensions.structure.landmark.BeaconSpireStructure;
import net.vampirestudios.geogenesis_dimensions.structure.landmark.BridgeGateStructure;
import net.vampirestudios.geogenesis_dimensions.structure.landmark.CairnStructure;
import net.vampirestudios.geogenesis_dimensions.structure.landmark.ColonnadeStructure;
import net.vampirestudios.geogenesis_dimensions.structure.landmark.FallenColumnStructure;
import net.vampirestudios.geogenesis_dimensions.structure.landmark.GateRuinStructure;
import net.vampirestudios.geogenesis_dimensions.structure.landmark.ObeliskStructure;
import net.vampirestudios.geogenesis_dimensions.structure.landmark.ReliquaryStructure;
import net.vampirestudios.geogenesis_dimensions.structure.landmark.RoadsideAltarStructure;
import net.vampirestudios.geogenesis_dimensions.structure.landmark.RuinedHouseStructure;
import net.vampirestudios.geogenesis_dimensions.structure.landmark.RuinedKeepStructure;
import net.vampirestudios.geogenesis_dimensions.structure.landmark.RuinedShrineStructure;
import net.vampirestudios.geogenesis_dimensions.structure.landmark.StandingStoneStructure;
import net.vampirestudios.geogenesis_dimensions.structure.landmark.StoneCircleStructure;
import net.vampirestudios.geogenesis_dimensions.structure.landmark.SunkenCourtStructure;
import net.vampirestudios.geogenesis_dimensions.structure.landmark.TombStructure;
import net.vampirestudios.geogenesis_dimensions.structure.landmark.WatchtowerStructure;
import net.vampirestudios.geogenesis_dimensions.structure.landmark.WaystoneStructure;
import net.vampirestudios.geogenesis_dimensions.structure.landmark.WellStructure;
import net.vampirestudios.geogenesis_dimensions.structure.niche.AbyssalVentShrineStructure;
import net.vampirestudios.geogenesis_dimensions.structure.niche.AstralSundialStructure;
import net.vampirestudios.geogenesis_dimensions.structure.niche.AvalancheShelterStructure;
import net.vampirestudios.geogenesis_dimensions.structure.niche.BackroomsBoilerRoomStructure;
import net.vampirestudios.geogenesis_dimensions.structure.niche.BoardwalkShrineStructure;
import net.vampirestudios.geogenesis_dimensions.structure.niche.BogHutStructure;
import net.vampirestudios.geogenesis_dimensions.structure.niche.CanopyTreehouseStructure;
import net.vampirestudios.geogenesis_dimensions.structure.niche.CaravanseraiStructure;
import net.vampirestudios.geogenesis_dimensions.structure.niche.DrownedDomeStructure;
import net.vampirestudios.geogenesis_dimensions.structure.niche.DruidArchStructure;
import net.vampirestudios.geogenesis_dimensions.structure.niche.DrydockStructure;
import net.vampirestudios.geogenesis_dimensions.structure.niche.FerryLandingStructure;
import net.vampirestudios.geogenesis_dimensions.structure.niche.GlacierObservatoryStructure;
import net.vampirestudios.geogenesis_dimensions.structure.niche.HarborPierStructure;
import net.vampirestudios.geogenesis_dimensions.structure.niche.IceCairnTombStructure;
import net.vampirestudios.geogenesis_dimensions.structure.niche.LighthouseStructure;
import net.vampirestudios.geogenesis_dimensions.structure.niche.MagmaFoundryStructure;
import net.vampirestudios.geogenesis_dimensions.structure.niche.ObsidianRiftScarStructure;
import net.vampirestudios.geogenesis_dimensions.structure.niche.PeatKilnStructure;
import net.vampirestudios.geogenesis_dimensions.structure.niche.PrismTempleStructure;
import net.vampirestudios.geogenesis_dimensions.structure.niche.RangerWatchpostStructure;
import net.vampirestudios.geogenesis_dimensions.structure.niche.SeaStackWatchtowerStructure;
import net.vampirestudios.geogenesis_dimensions.structure.niche.SporeSanctuaryStructure;
import net.vampirestudios.geogenesis_dimensions.structure.niche.SummitMonasteryStructure;
import net.vampirestudios.geogenesis_dimensions.structure.niche.SunkenColossusStructure;
import net.vampirestudios.geogenesis_dimensions.structure.niche.WatermillStructure;
import net.vampirestudios.geogenesis_dimensions.structure.niche.ZigguratStructure;
import net.vampirestudios.geogenesis_dimensions.structure.portal.RelayGateStructure;
import net.vampirestudios.geogenesis_dimensions.structure.topology.HangingMonasteryStructure;
import net.vampirestudios.geogenesis_dimensions.structure.topology.SkyDockStructure;
import net.vampirestudios.geogenesis_dimensions.structure.topology.SubterraneanOutpostStructure;
import net.vampirestudios.geogenesis_dimensions.structure.topology.SuspendedBridgeStructure;
import net.vampirestudios.geogenesis_dimensions.structure.topology.TunnelBulkheadStructure;
import net.vampirestudios.geogenesis_dimensions.structure.topology.VoidAnchorStructure;
import net.vampirestudios.packwright.api.RuntimeResourcePack;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Random;
import java.util.Set;

import static net.vampirestudios.geogenesis_dimensions.structure.StructureJson.id;

/**
 * Registers the single-piece, material-themed landmarks, topology structures, biome-niche
 * structures, cross-dimension relay gates, and tech/history-tiered civilization buildings
 * for each generated dimension.
 */
public final class LandmarkStructures {

	private static final List<LandmarkDefinition> STRUCTURES = List.of(
			CairnStructure.DEFINITION,
			StandingStoneStructure.DEFINITION,
			WaystoneStructure.DEFINITION,
			WellStructure.DEFINITION,
			StoneCircleStructure.DEFINITION,
			ObeliskStructure.DEFINITION,
			RoadsideAltarStructure.DEFINITION,
			FallenColumnStructure.DEFINITION,

			ArchStructure.DEFINITION,
			RuinedShrineStructure.DEFINITION,
			TombStructure.DEFINITION,
			AqueductStructure.DEFINITION,
			RuinedHouseStructure.DEFINITION,
			ColonnadeStructure.DEFINITION,
			GateRuinStructure.DEFINITION,
			SunkenCourtStructure.DEFINITION,

			WatchtowerStructure.DEFINITION,
			ReliquaryStructure.DEFINITION,
			BridgeGateStructure.DEFINITION,
			BeaconSpireStructure.DEFINITION,
			AmphitheaterStructure.DEFINITION,
			RuinedKeepStructure.DEFINITION
	);

	private static final List<LandmarkDefinition> CIVILIZATION_STRUCTURES = List.of(
			TravelerCampStructure.DEFINITION,
			FarmsteadStructure.DEFINITION,
			ArtisanWorkshopStructure.DEFINITION,
			GranaryStructure.DEFINITION,

			MarketSquareStructure.DEFINITION,
			BathhouseStructure.DEFINITION,
			CouncilHallStructure.DEFINITION,
			BarracksStructure.DEFINITION
	);

	private static final List<LandmarkDefinition> FRONTIER_CIVILIZATION_STRUCTURES = List.of(
			LonghouseStructure.DEFINITION,
			TotemCircleStructure.DEFINITION,
			HunterShelterStructure.DEFINITION,
			SignalBonfireStructure.DEFINITION,
			PalisadeCampStructure.DEFINITION
	);

	private static final List<LandmarkDefinition> CLASSICAL_CIVILIZATION_STRUCTURES = List.of(
			WindmillStructure.DEFINITION,
			ScriptoriumStructure.DEFINITION,
			ConservatoryStructure.DEFINITION,
			ClocktowerStructure.DEFINITION,
			FoundryStructure.DEFINITION
	);

	private static final List<LandmarkDefinition> ARCANE_CIVILIZATION_STRUCTURES = List.of(
			AstralOrreryStructure.DEFINITION,
			CrystalResonatorStructure.DEFINITION,
			ArchiveVaultStructure.DEFINITION
	);

	private static final List<LandmarkDefinition> RUINED_HISTORY_STRUCTURES = List.of(
			QuarantineWardStructure.DEFINITION,
			SiegeCampStructure.DEFINITION
	);

	private LandmarkStructures() {}

	public static void registerForDimension(
			RuntimeResourcePack rrp,
			String dimensionPath,
			Collection<Identifier> biomeIds,
			Random random,
			MaterialAssignment materials
	) {
		registerForDimension(rrp, dimensionPath, biomeIds, random, materials, DimensionLootTables.TableSet.VANILLA_DEFAULT);
	}

	public static void registerForDimension(
			RuntimeResourcePack rrp,
			String dimensionPath,
			Collection<Identifier> biomeIds,
			Random random,
			MaterialAssignment materials,
			DimensionLootTables.TableSet lootTables
	) {
		registerDefinitions(rrp, dimensionPath, biomeIds, random, materials, lootTables, STRUCTURES);
	}

	/** Registers the rare Cross-Dimension Relay Gate linking this dimension to its neighbors. */
	public static void registerPortalRelay(
			RuntimeResourcePack rrp,
			String dimensionPath,
			Collection<Identifier> biomeIds,
			Random random,
			MaterialAssignment materials,
			DimensionLootTables.TableSet lootTables
	) {
		registerDefinitions(rrp, dimensionPath + "_relay", biomeIds, random, materials, lootTables,
				List.of(RelayGateStructure.DEFINITION));
	}

	public static void registerForTopology(
			RuntimeResourcePack rrp,
			String dimensionPath,
			Collection<Identifier> biomeIds,
			Collection<Identifier> caveBiomeIds,
			TerrainSelection terrain,
			Random random,
			MaterialAssignment materials
	) {
		registerForTopology(rrp, dimensionPath, biomeIds, caveBiomeIds, terrain, random, materials,
				DimensionLootTables.TableSet.VANILLA_DEFAULT);
	}

	public static void registerForTopology(
			RuntimeResourcePack rrp,
			String dimensionPath,
			Collection<Identifier> biomeIds,
			Collection<Identifier> caveBiomeIds,
			TerrainSelection terrain,
			Random random,
			MaterialAssignment materials,
			DimensionLootTables.TableSet lootTables
	) {
		registerForTopology(rrp, dimensionPath, biomeIds, caveBiomeIds, terrain, random, materials,
				lootTables, SurfaceRuleGenerator.MegastructureLayout.STANDARD);
	}

	public static void registerForTopology(
			RuntimeResourcePack rrp,
			String dimensionPath,
			Collection<Identifier> biomeIds,
			Collection<Identifier> caveBiomeIds,
			TerrainSelection terrain,
			Random random,
			MaterialAssignment materials,
			DimensionLootTables.TableSet lootTables,
			SurfaceRuleGenerator.MegastructureLayout megaLayout
	) {
		Objects.requireNonNull(terrain, "terrain");
		SurfaceRuleGenerator.MegastructureLayout layout = megaLayout != null
				? megaLayout
				: SurfaceRuleGenerator.MegastructureLayout.STANDARD;
		TerrainShape shape = terrain.shape();
		List<LandmarkDefinition> matched = new ArrayList<>();
		boolean enclosedOutpostAdded = false;

		switch (shape) {
			case FLOATING_ISLANDS, FRAGMENTED, COLUMNAR, PLANETOIDS, CLOUD_SEA -> {
				matched.add(SkyDockStructure.DEFINITION);
				matched.add(VoidAnchorStructure.DEFINITION);
				matched.add(SuspendedBridgeStructure.DEFINITION);
			}
			case VOID -> matched.add(VoidAnchorStructure.DEFINITION);
			default -> {
				if (terrain.has(TerrainTrait.BRIDGED)
						|| terrain.has(TerrainTrait.CANYONED)
						|| terrain.has(TerrainTrait.RIFTED)) {
					matched.add(SuspendedBridgeStructure.DEFINITION);
				}
			}
		}

		switch (shape) {
			case CEILING -> matched.add(HangingMonasteryStructure.DEFINITION.withPlacement("underground_structures", null, 116));
			case DUAL_SURFACE -> matched.add(HangingMonasteryStructure.DEFINITION);
			case CAVERNOUS, INTERIOR -> {
				matched.add(HangingMonasteryStructure.DEFINITION);
				matched.add(TunnelBulkheadStructure.DEFINITION);
				matched.add(SubterraneanOutpostStructure.DEFINITION);
				enclosedOutpostAdded = true;
			}
			case TUBULAR, CELLULAR, POCKETED -> {
				matched.add(TunnelBulkheadStructure.DEFINITION);
				matched.add(SubterraneanOutpostStructure.DEFINITION);
				enclosedOutpostAdded = true;
			}
			case MEGASTRUCTURE -> {
				int storey = layout.storey();
				matched.add(ElevatorShaftStructure.forStorey(storey, layout.storeyY(1)));
				matched.add(EmergencyStairwellStructure.forStorey(storey, layout.storeyY(1)));
				matched.add(SurvivorOutpostStructure.atHeight(layout.storeyY(2)));
				matched.add(PoolroomsSanctuaryStructure.atHeight(Math.max(0, layout.storeyY(1) - 2)));
				matched.add(ServerControlRoomStructure.atHeight(layout.storeyY(3)));
				matched.add(FluorescentAtriumStructure.forStorey(storey, layout.storeyY(2)));
				matched.add(GrandHotelLobbyStructure.forStorey(storey, layout.storeyY(2)));
				matched.add(BackroomsBoilerRoomStructure.atHeight(layout.storeyY(Math.min(4, Math.max(1, layout.storeys() - 2)))));
			}
			default -> {
			}
		}

		if (!matched.isEmpty()) {
			registerDefinitions(rrp, dimensionPath + "_topology", biomeIds, random, materials, lootTables, matched);
		}

		if (!enclosedOutpostAdded && caveBiomeIds != null && !caveBiomeIds.isEmpty()) {
			registerDefinitions(
					rrp,
					dimensionPath + "_cave",
					caveBiomeIds,
					random,
					materials,
					lootTables,
					List.of(SubterraneanOutpostStructure.DEFINITION.withPlacement("underground_structures", null, -12))
			);
		}
	}

	public static void registerForBiomeNiches(
			RuntimeResourcePack rrp,
			String dimensionPath,
			Map<Identifier, BiomeKind> biomeIdToKind,
			TerrainSelection terrain,
			CivilizationSystem.History history,
			Random random,
			MaterialAssignment materials
	) {
		registerForBiomeNiches(rrp, dimensionPath, biomeIdToKind, terrain, history, random, materials,
				DimensionLootTables.TableSet.VANILLA_DEFAULT);
	}

	public static void registerForBiomeNiches(
			RuntimeResourcePack rrp,
			String dimensionPath,
			Map<Identifier, BiomeKind> biomeIdToKind,
			TerrainSelection terrain,
			CivilizationSystem.History history,
			Random random,
			MaterialAssignment materials,
			DimensionLootTables.TableSet lootTables
	) {
		Objects.requireNonNull(biomeIdToKind, "biomeIdToKind");
		Objects.requireNonNull(terrain, "terrain");
		if (biomeIdToKind.isEmpty()) return;

		Set<Identifier> allBiomes = biomeIdToKind.keySet();
		List<Identifier> coastBiomes = new ArrayList<>();
		List<Identifier> riverBiomes = new ArrayList<>();
		List<Identifier> oceanBiomes = new ArrayList<>();
		List<Identifier> peakBiomes = new ArrayList<>();
		List<Identifier> volcanicBiomes = new ArrayList<>();
		List<Identifier> riftBiomes = new ArrayList<>();
		List<Identifier> aridBiomes = new ArrayList<>();
		List<Identifier> frozenBiomes = new ArrayList<>();
		List<Identifier> wetlandBiomes = new ArrayList<>();
		List<Identifier> forestBiomes = new ArrayList<>();
		List<Identifier> fungalBiomes = new ArrayList<>();
		List<Identifier> exoticBiomes = new ArrayList<>();

		for (Map.Entry<Identifier, BiomeKind> entry : biomeIdToKind.entrySet()) {
			Identifier id = entry.getKey();
			BiomeKind kind = entry.getValue();
			if (kind == null) continue;

			switch (kind.category()) {
				case COAST -> coastBiomes.add(id);
				case FRESHWATER -> riverBiomes.add(id);
				case OCEAN -> oceanBiomes.add(id);
				case WETLAND -> wetlandBiomes.add(id);
				case FOREST -> {
					if (kind == BiomeKind.MANGROVE_FOREST || kind == BiomeKind.FLOODED_FOREST) {
						wetlandBiomes.add(id);
					}
					if (kind == BiomeKind.FUNGAL_FOREST || kind == BiomeKind.LUMINOUS_FOREST) {
						fungalBiomes.add(id);
					}
					forestBiomes.add(id);
				}
				case VOLCANIC -> {
					volcanicBiomes.add(id);
					riftBiomes.add(id);
				}
				case ARID -> {
					if (kind == BiomeKind.ASH_BARRENS) {
						volcanicBiomes.add(id);
						riftBiomes.add(id);
					} else {
						aridBiomes.add(id);
					}
				}
				case EXOTIC -> {
					exoticBiomes.add(id);
					if (kind == BiomeKind.VOID_WASTES || kind == BiomeKind.OBSIDIAN_FIELDS || kind == BiomeKind.CHORUS_WASTES) {
						riftBiomes.add(id);
					}
				}
				default -> {}
			}

			if (kind == BiomeKind.FUNGAL_CAVES) {
				fungalBiomes.add(id);
			}
			if (kind == BiomeKind.CRYSTAL_CAVES || kind == BiomeKind.GEODE_GARDEN) {
				exoticBiomes.add(id);
			}
			if (kind == BiomeKind.ALPINE || kind == BiomeKind.STONY_BARRENS || kind == BiomeKind.ALPINE_MEADOW) {
				peakBiomes.add(id);
			}
			if (kind.category() != BiomeKind.Category.OCEAN
					&& (kind.temperature() == BiomeKind.Temperature.FROZEN
					|| kind.temperature() == BiomeKind.Temperature.COLD)) {
				frozenBiomes.add(id);
			}
		}

		if (oceanBiomes.isEmpty() && (terrain.has(TerrainTrait.OCEANIC) || terrain.shape() == TerrainShape.SUBMERGED)) {
			oceanBiomes.addAll(allBiomes);
		}
		if (peakBiomes.isEmpty() && terrain.has(TerrainTrait.MOUNTAINOUS)) {
			peakBiomes.addAll(allBiomes);
		}
		if (forestBiomes.isEmpty() && terrain.shape() == TerrainShape.MEGAFLORA) {
			forestBiomes.addAll(allBiomes);
		}
		if (volcanicBiomes.isEmpty() && history != null && history.isMolten()) {
			volcanicBiomes.addAll(allBiomes);
		}
		if (terrain.has(TerrainTrait.RIFTED)) {
			Set<Identifier> merged = new LinkedHashSet<>(riftBiomes);
			merged.addAll(allBiomes);
			riftBiomes = new ArrayList<>(merged);
		}

		Set<Identifier> waterfrontBiomes = new LinkedHashSet<>(coastBiomes);
		waterfrontBiomes.addAll(riverBiomes);

		Set<Identifier> avalancheBiomes = new LinkedHashSet<>(peakBiomes);
		avalancheBiomes.addAll(frozenBiomes);

		if (!coastBiomes.isEmpty()) {
			registerDefinitions(rrp, dimensionPath + "_niche_coast", coastBiomes, random, materials, lootTables,
					List.of(LighthouseStructure.DEFINITION, DrydockStructure.DEFINITION));
		}
		if (!riverBiomes.isEmpty()) {
			registerDefinitions(rrp, dimensionPath + "_niche_river", riverBiomes, random, materials, lootTables,
					List.of(WatermillStructure.DEFINITION));
		}
		if (!waterfrontBiomes.isEmpty()) {
			registerDefinitions(rrp, dimensionPath + "_niche_waterfront", waterfrontBiomes, random, materials, lootTables,
					List.of(HarborPierStructure.DEFINITION, FerryLandingStructure.DEFINITION));
		}
		if (!oceanBiomes.isEmpty()) {
			registerDefinitions(rrp, dimensionPath + "_niche_ocean", oceanBiomes, random, materials, lootTables,
					List.of(
							DrownedDomeStructure.DEFINITION,
							SunkenColossusStructure.DEFINITION,
							SeaStackWatchtowerStructure.DEFINITION,
							AbyssalVentShrineStructure.DEFINITION
					));
		}
		if (!peakBiomes.isEmpty()) {
			registerDefinitions(rrp, dimensionPath + "_niche_peak", peakBiomes, random, materials, lootTables,
					List.of(SummitMonasteryStructure.DEFINITION));
		}
		if (!volcanicBiomes.isEmpty()) {
			registerDefinitions(rrp, dimensionPath + "_niche_volcanic", volcanicBiomes, random, materials, lootTables,
					List.of(MagmaFoundryStructure.DEFINITION));
		}
		if (!riftBiomes.isEmpty()) {
			registerDefinitions(rrp, dimensionPath + "_niche_rift", riftBiomes, random, materials, lootTables,
					List.of(ObsidianRiftScarStructure.DEFINITION));
		}
		if (!avalancheBiomes.isEmpty()) {
			registerDefinitions(rrp, dimensionPath + "_niche_avalanche", avalancheBiomes, random, materials, lootTables,
					List.of(AvalancheShelterStructure.DEFINITION));
		}
		if (!aridBiomes.isEmpty()) {
			registerDefinitions(rrp, dimensionPath + "_niche_arid", aridBiomes, random, materials, lootTables,
					List.of(CaravanseraiStructure.DEFINITION, ZigguratStructure.DEFINITION));
		}
		if (!frozenBiomes.isEmpty()) {
			registerDefinitions(rrp, dimensionPath + "_niche_frozen", frozenBiomes, random, materials, lootTables,
					List.of(IceCairnTombStructure.DEFINITION, GlacierObservatoryStructure.DEFINITION));
		}
		if (!wetlandBiomes.isEmpty()) {
			registerDefinitions(rrp, dimensionPath + "_niche_wetland", wetlandBiomes, random, materials, lootTables,
					List.of(BogHutStructure.DEFINITION, BoardwalkShrineStructure.DEFINITION, PeatKilnStructure.DEFINITION));
		}
		if (!forestBiomes.isEmpty()) {
			registerDefinitions(rrp, dimensionPath + "_niche_forest", forestBiomes, random, materials, lootTables,
					List.of(CanopyTreehouseStructure.DEFINITION, DruidArchStructure.DEFINITION, RangerWatchpostStructure.DEFINITION));
		}
		if (!fungalBiomes.isEmpty()) {
			registerDefinitions(rrp, dimensionPath + "_niche_fungal", fungalBiomes, random, materials, lootTables,
					List.of(SporeSanctuaryStructure.DEFINITION));
		}
		if (!exoticBiomes.isEmpty()) {
			registerDefinitions(rrp, dimensionPath + "_niche_exotic", exoticBiomes, random, materials, lootTables,
					List.of(PrismTempleStructure.DEFINITION, AstralSundialStructure.DEFINITION));
		}
	}

	public static void registerForCivilization(
			RuntimeResourcePack rrp,
			String dimensionPath,
			String civilizationPath,
			Collection<Identifier> biomeIds,
			Random random,
			MaterialAssignment materials
	) {
		registerForCivilization(rrp, dimensionPath, civilizationPath, biomeIds, random, materials,
				DimensionLootTables.TableSet.VANILLA_DEFAULT, null);
	}

	public static void registerForCivilization(
			RuntimeResourcePack rrp,
			String dimensionPath,
			String civilizationPath,
			Collection<Identifier> biomeIds,
			Random random,
			MaterialAssignment materials,
			CivilizationSystem.History history
	) {
		registerForCivilization(rrp, dimensionPath, civilizationPath, biomeIds, random, materials,
				DimensionLootTables.TableSet.VANILLA_DEFAULT, history);
	}

	public static void registerForCivilization(
			RuntimeResourcePack rrp,
			String dimensionPath,
			String civilizationPath,
			Collection<Identifier> biomeIds,
			Random random,
			MaterialAssignment materials,
			DimensionLootTables.TableSet lootTables,
			CivilizationSystem.History history
	) {
		Objects.requireNonNull(civilizationPath, "civilizationPath");
		if (civilizationPath.isBlank() || !civilizationPath.matches("[a-z0-9_/-]+")) {
			throw new IllegalArgumentException(
					"civilizationPath must contain only lowercase path characters: " + civilizationPath
			);
		}

		List<LandmarkDefinition> selected = new ArrayList<>(CIVILIZATION_STRUCTURES);
		int tech = history == null ? 3 : history.effectiveTechLevel();

		if (tech <= 2) {
			selected.addAll(FRONTIER_CIVILIZATION_STRUCTURES);
		}
		if (tech >= 3) {
			selected.addAll(CLASSICAL_CIVILIZATION_STRUCTURES);
		}
		if (tech >= 4 || (history != null && (history.isLucid() || history.isSpaceLike()))) {
			selected.addAll(ARCANE_CIVILIZATION_STRUCTURES);
		}
		if (history != null && (history.isCorrupted() || history.isDead() || history.isAbandoned())) {
			selected.addAll(RUINED_HISTORY_STRUCTURES);
		}

		boolean inhabited = history != null && history.isCivilized() && !history.isAbandoned() && !history.isDead();
		registerDefinitions(
				rrp,
				dimensionPath + "_civilization_" + civilizationPath,
				biomeIds,
				random,
				materials,
				lootTables,
				inhabited,
				selected
		);
	}

	public static void registerForDimensionHistory(
			RuntimeResourcePack rrp,
			String dimensionPath,
			Collection<Identifier> biomeIds,
			Random random,
			MaterialAssignment materials,
			CivilizationSystem.History history
	) {
		registerForDimensionHistory(rrp, dimensionPath, biomeIds, random, materials,
				DimensionLootTables.TableSet.VANILLA_DEFAULT, history);
	}

	public static void registerForDimensionHistory(
			RuntimeResourcePack rrp,
			String dimensionPath,
			Collection<Identifier> biomeIds,
			Random random,
			MaterialAssignment materials,
			DimensionLootTables.TableSet lootTables,
			CivilizationSystem.History history
	) {
		if (history == null) return;
		List<LandmarkDefinition> selected = new ArrayList<>();
		if (history.isLucid() || history.isSpaceLike()) {
			selected.addAll(ARCANE_CIVILIZATION_STRUCTURES);
		}
		if (history.isCorrupted() || history.isDead() || history.isAbandoned()) {
			selected.addAll(RUINED_HISTORY_STRUCTURES);
		}
		if (!selected.isEmpty()) {
			registerDefinitions(rrp, dimensionPath + "_history", biomeIds, random, materials, lootTables, selected);
		}
	}

	/** Biome ids de-duplicated and sorted, so generated JSON is stable across runs. */
	public static List<Identifier> sortedBiomes(Collection<Identifier> biomeIds, String owner) {
		List<Identifier> sorted = biomeIds.stream()
				.map(id -> Objects.requireNonNull(id, "biomeIds cannot contain null"))
				.distinct()
				.sorted(Comparator.comparing(Identifier::toString))
				.toList();
		if (sorted.isEmpty()) {
			throw new IllegalArgumentException("At least one biome is required for " + owner);
		}
		return sorted;
	}

	/** FNV-style salt derived from a stable name, so reordering definitions does not move candidates. */
	public static int placementSalt(int dimensionSalt, String value) {
		int hash = 0x811C9DC5 ^ dimensionSalt;
		String namespacedValue = id(value).toString();

		for (int i = 0; i < namespacedValue.length(); i++) {
			hash ^= namespacedValue.charAt(i);
			hash *= 0x01000193;
		}

		return hash & Integer.MAX_VALUE;
	}

	private static void registerDefinitions(
			RuntimeResourcePack rrp,
			String resourcePrefix,
			Collection<Identifier> biomeIds,
			Random random,
			MaterialAssignment materials,
			DimensionLootTables.TableSet lootTables,
			List<LandmarkDefinition> definitions
	) {
		registerDefinitions(rrp, resourcePrefix, biomeIds, random, materials, lootTables, false, definitions);
	}

	private static void registerDefinitions(
			RuntimeResourcePack rrp,
			String resourcePrefix,
			Collection<Identifier> biomeIds,
			Random random,
			MaterialAssignment materials,
			DimensionLootTables.TableSet lootTables,
			boolean inhabited,
			List<LandmarkDefinition> definitions
	) {
		Objects.requireNonNull(rrp, "rrp");
		Objects.requireNonNull(resourcePrefix, "resourcePrefix");
		Objects.requireNonNull(random, "random");
		Objects.requireNonNull(materials, "materials");

		if (resourcePrefix.isBlank()) {
			throw new IllegalArgumentException("resourcePrefix cannot be blank");
		}

		List<Identifier> sortedBiomeIds = sortedBiomes(biomeIds, resourcePrefix);
		StructurePalette palette = StructurePalette.create(materials, lootTables, inhabited);

		int dimensionSalt = random.nextInt();
		Map<PlacementGroup, List<LandmarkDefinition>> groupedStructures = new EnumMap<>(PlacementGroup.class);

		for (LandmarkDefinition definition : definitions) {
			registerStructure(rrp, resourcePrefix, sortedBiomeIds, palette, definition);
			groupedStructures.computeIfAbsent(definition.group(), ignored -> new ArrayList<>()).add(definition);
		}

		for (PlacementGroup group : PlacementGroup.values()) {
			List<LandmarkDefinition> grouped = groupedStructures.getOrDefault(group, List.of());
			if (grouped.isEmpty()) {
				continue;
			}

			String setName = resourcePrefix + "_" + group.path();
			StructureJson.randomSpreadSet(
					rrp,
					id(setName),
					grouped.stream()
							.map(definition -> new StructureJson.SetEntry(
									id(structureName(resourcePrefix, definition)), definition.weight()))
							.toList(),
					group.spacing(),
					group.separation(),
					placementSalt(dimensionSalt, setName)
			);
		}
	}

	private static void registerStructure(
			RuntimeResourcePack rrp,
			String dimensionPath,
			List<Identifier> biomeIds,
			StructurePalette palette,
			LandmarkDefinition definition
	) {
		String structureName = structureName(dimensionPath, definition);
		String poolName = structureName + "_pool";
		List<StructureJson.PoolElement> poolEntries = new ArrayList<>(definition.variants().size());

		for (LandmarkVariant variant : definition.variants()) {
			String templatePath = definition.folder() + "/" + variant.templateName(dimensionPath);
			rrp.addData(id("structure/" + templatePath + ".nbt"), variant.factory().apply(palette));
			poolEntries.add(new StructureJson.PoolElement(
					id(templatePath).toString(), variant.weight(), StructureJson.Projection.RIGID, "minecraft:empty"));
		}

		StructureJson.templatePool(rrp, id(poolName), poolEntries, "minecraft:empty");
		StructureJson.jigsawStructure(rrp, id(structureName), new StructureJson.JigsawSpec(
				biomeIds,
				definition.step(),
				definition.terrainAdaptation(),
				id(poolName),
				1,
				definition.startHeight(),
				definition.heightmap(),
				definition.maxDistance(),
				0,
				definition.spawnOverrides()
		));
	}

	private static String structureName(String dimensionPath, LandmarkDefinition definition) {
		return dimensionPath + "_" + definition.name();
	}
}
