package com.thomas.connectedbuilding.world;

import com.thomas.connectedbuilding.network.ConnectedPositionSync;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.dimension.DimensionType;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

public final class BuildingSystem {
	private static final Map<MinecraftServer, BuildingSystem> SYSTEMS = new HashMap<>();
	private static final int NETHER_PORTAL_SEARCH_RADIUS = 8;

	private final MinecraftServer server;
	private final ConnectedWorldData overworldData;
	private final Map<net.minecraft.resources.ResourceKey<Level>, DimensionBuildingNetwork> networks = new HashMap<>();
	private final Map<BlockPos, NetherPortalLink> activeNetherPortalLinks = new HashMap<>();

	private BuildingSystem(MinecraftServer server) {
		this.server = server;
		this.overworldData = ConnectedWorldData.get(server);
		getNetwork(server.overworld());
	}

	public static BuildingSystem get(MinecraftServer server) {
		return SYSTEMS.computeIfAbsent(server, BuildingSystem::new);
	}

	public boolean canPlace(ServerLevel level, BlockPos pos) {
		if (!isManagedDimension(level)) {
			return true;
		}
		if (level.dimension() == Level.NETHER) {
			discoverNetherPortal(level, pos);
		}
		return getNetwork(level).canPlace(pos);
	}

	public void notePendingPlacement(ServerLevel level, BlockPos pos) {
		getNetwork(level).notePendingPlacement(pos);
	}

	public void notePendingFluidPlacement(ServerLevel level, BlockPos pos) {
		getNetwork(level).notePendingFluidPlacement(pos);
	}

	public void processPendingPlacements(ServerLevel level) {
		if (!isManagedDimension(level)) {
			return;
		}
		boolean changed = getNetwork(level).processPendingPlacements();
		if (changed && level.dimension() == Level.OVERWORLD) {
			refreshEndPortalLinks();
			ServerLevel nether = server.getLevel(Level.NETHER);
			if (nether != null) {
				refreshNetherPortalLinks(nether);
			}
		}
	}

	public void removePlayerPlaced(ServerLevel level, BlockPos pos) {
		if (!isManagedDimension(level)) {
			return;
		}
		getNetwork(level).removePlayerPlaced(pos);
		if (level.dimension() == Level.OVERWORLD) {
			refreshEndPortalLinks();
			ServerLevel nether = server.getLevel(Level.NETHER);
			if (nether != null) {
				refreshNetherPortalLinks(nether);
			}
		} else if (level.dimension() == Level.NETHER) {
			refreshNetherPortalLinks(level);
		}
	}

	public boolean isAnchor(ServerLevel level, BlockPos pos) {
		if (level.dimension() == Level.OVERWORLD) {
			return overworldData.getAnchor().filter(pos::equals).isPresent();
		}
		return isManagedDimension(level) && getNetwork(level).isAnchor(pos);
	}

	public Set<BlockPos> connectedPositions(ServerLevel level) {
		return isManagedDimension(level) ? getNetwork(level).markedPositions() : Set.of();
	}

	public void refreshPortalConnections() {
		ServerLevel nether = server.getLevel(Level.NETHER);
		if (nether != null) {
			refreshNetherPortalLinks(nether);
		}
		refreshEndPortalLinks();
		ServerLevel end = server.getLevel(Level.END);
		DimensionBuildingNetwork endNetwork = networks.get(Level.END);
		if (end != null && endNetwork != null) {
			endNetwork.recalculate(anchorPositions(end));
		}
	}

	public void validateLoadedRegistry(ServerLevel level) {
		if (!isManagedDimension(level)) {
			return;
		}
		getNetwork(level).validateLoadedRegistry();
		if (level.dimension() == Level.OVERWORLD) {
			refreshEndPortalLinks();
		}
	}

	public void onPlayerChangedLevel(ServerPlayer player, ServerLevel destination) {
		if (destination.dimension() == Level.NETHER) {
			discoverNetherPortal(destination, player.blockPosition());
		}
		ConnectedPositionSync.sendToPlayer(
				player,
				destination.dimension().identifier(),
				connectedPositions(destination)
		);
	}

	private DimensionBuildingNetwork getNetwork(ServerLevel level) {
		var dimension = level.dimension();
		DimensionBuildingNetwork existing = networks.get(dimension);
		if (existing != null) {
			return existing;
		}

		PlayerPlacedData data;
		if (dimension == Level.OVERWORLD) {
			data = overworldData;
		} else {
			data = ConnectedDimensionData.get(level);
		}

		if (dimension == Level.NETHER) {
			refreshNetherPortalLinks(level);
		}

		DimensionBuildingNetwork network = new DimensionBuildingNetwork(level, data);
		networks.put(dimension, network);
		network.recalculate(anchorPositions(level));
		return network;
	}

	private Set<BlockPos> anchorPositions(ServerLevel level) {
		if (level.dimension() == Level.OVERWORLD) {
			return overworldData.getAnchor().map(Set::of).orElseGet(Set::of);
		}
		if (level.dimension() == Level.NETHER) {
			Set<BlockPos> anchors = new HashSet<>();
			for (NetherPortalLink link : activeNetherPortalLinks.values()) {
				anchors.addAll(link.anchors());
			}
			return Set.copyOf(anchors);
		}
		if (level.dimension() == Level.END && !overworldData.getEndPortalLinks().isEmpty()) {
			Set<BlockPos> anchors = new HashSet<>();
			BlockPos spawn = ServerLevel.END_SPAWN_POINT;
			for (int x = -2; x <= 2; x++) {
				for (int z = -2; z <= 2; z++) {
					BlockPos platformBlock = spawn.offset(x, -2, z);
					if (!level.isLoaded(platformBlock)
							|| level.getBlockState(platformBlock).is(Blocks.OBSIDIAN)) {
						anchors.add(platformBlock);
					}
				}
			}
			return Set.copyOf(anchors);
		}
		return Set.of();
	}

	public static boolean isManagedDimension(ServerLevel level) {
		return level.dimension() == Level.OVERWORLD
				|| level.dimension() == Level.NETHER
				|| level.dimension() == Level.END;
	}

	private void discoverNetherPortal(ServerLevel nether, BlockPos near) {
		var netherPortal = nether.getPortalForcer().findClosestPortalPosition(
				near,
				true,
				nether.getWorldBorder()
		);
		if (netherPortal.isEmpty()
				|| Vec3.atCenterOf(netherPortal.orElseThrow()).distanceToSqr(Vec3.atCenterOf(near))
				> NETHER_PORTAL_SEARCH_RADIUS * NETHER_PORTAL_SEARCH_RADIUS) {
			return;
		}

		DimensionBuildingNetwork overworldNetwork = getNetwork(server.overworld());
		Optional<NetherPortalLink> link = resolveNetherPortalLink(
				nether,
				netherPortal.orElseThrow(),
				null,
				overworldNetwork
		);
		if (link.isEmpty()) {
			return;
		}

		ConnectedDimensionData data = ConnectedDimensionData.get(nether);
		List<NetherPortalLink> links = new ArrayList<>(data.getNetherPortalLinks());
		NetherPortalLink discovered = link.orElseThrow();
		activeNetherPortalLinks.put(discovered.netherPortal(), discovered);
		if (links.contains(discovered)) {
			getNetwork(nether).recalculate(anchorPositions(nether));
			return;
		}
		links.removeIf(existing -> existing.netherPortal().equals(discovered.netherPortal()));
		links.add(discovered);
		data.setNetherPortalLinks(links);
		getNetwork(nether).recalculate(anchorPositions(nether));
	}

	private void refreshNetherPortalLinks(ServerLevel nether) {
		ConnectedDimensionData data = ConnectedDimensionData.get(nether);
		List<NetherPortalLink> existingLinks = data.getNetherPortalLinks();
		ServerLevel overworld = server.overworld();
		DimensionBuildingNetwork overworldNetwork = getNetwork(overworld);
		List<NetherPortalLink> retainedLinks = new ArrayList<>();
		Map<BlockPos, NetherPortalLink> validLinks = new HashMap<>();
		for (NetherPortalLink link : existingLinks) {
			retainedLinks.add(link);
			if (!isConnectedPortalFrame(link.overworldFrame(), overworldNetwork)) {
				continue;
			}
			if (!nether.isLoaded(link.netherPortal()) || !overworld.isLoaded(link.overworldPortal())) {
				validLinks.put(link.netherPortal(), link);
				continue;
			}
			Optional<NetherPortalLink> resolved = resolveNetherPortalLink(
					nether,
					link.netherPortal(),
					link.overworldPortal(),
					overworldNetwork
			);
			if (resolved.isEmpty()) {
				resolved = resolveNetherPortalLink(nether, link.netherPortal(), null, overworldNetwork);
			}
			resolved.ifPresent(updated -> validLinks.put(updated.netherPortal(), updated));
		}

		List<NetherPortalLink> updatedLinks = new ArrayList<>(retainedLinks);
		for (NetherPortalLink link : validLinks.values()) {
			updatedLinks.removeIf(existing -> existing.netherPortal().equals(link.netherPortal()));
			updatedLinks.add(link);
		}
		data.setNetherPortalLinks(updatedLinks);

		Map<BlockPos, NetherPortalLink> previousActiveLinks = new HashMap<>(activeNetherPortalLinks);
		activeNetherPortalLinks.clear();
		activeNetherPortalLinks.putAll(validLinks);
		DimensionBuildingNetwork netherNetwork = networks.get(Level.NETHER);
		if (netherNetwork != null && !previousActiveLinks.equals(activeNetherPortalLinks)) {
			netherNetwork.recalculate(anchorPositions(nether));
		}
	}

	private Optional<NetherPortalLink> resolveNetherPortalLink(
			ServerLevel nether,
			BlockPos netherPosition,
			BlockPos expectedOverworldPosition,
			DimensionBuildingNetwork overworldNetwork
	) {
		Optional<PortalUtils.PortalStructure> netherPortal =
				PortalUtils.findNetherPortal(nether, netherPosition);
		if (netherPortal.isEmpty()) {
			return Optional.empty();
		}

		ServerLevel overworld = server.overworld();
		double scale = DimensionType.getTeleportationScale(nether.dimensionType(), overworld.dimensionType());
		BlockPos searchPosition = overworld.getWorldBorder().clampToBounds(
				netherPosition.getX() * scale,
				netherPosition.getY(),
				netherPosition.getZ() * scale
		);
		Optional<BlockPos> overworldPortalPosition = overworld.getPortalForcer().findClosestPortalPosition(
				searchPosition,
				false,
				overworld.getWorldBorder()
		);
		if (overworldPortalPosition.isEmpty()
				|| expectedOverworldPosition != null
				&& !overworldPortalPosition.orElseThrow().equals(expectedOverworldPosition)) {
			return Optional.empty();
		}

		Optional<PortalUtils.PortalStructure> overworldPortal =
				PortalUtils.findNetherPortal(overworld, overworldPortalPosition.orElseThrow());
		if (overworldPortal.isEmpty()
				|| !isConnectedPortalFrame(overworldPortal.orElseThrow().frame(), overworldNetwork)) {
			return Optional.empty();
		}

		return Optional.of(new NetherPortalLink(
				netherPortal.orElseThrow().portal(),
				overworldPortal.orElseThrow().portal(),
				netherPortal.orElseThrow().anchors(),
				overworldPortal.orElseThrow().frame()
		));
	}

	private boolean isConnectedPortalFrame(
			Set<BlockPos> framePositions,
			DimensionBuildingNetwork overworldNetwork
	) {
		for (BlockPos frame : framePositions) {
			if (overworldNetwork.isConnected(frame)) {
				return true;
			}
			for (Direction direction : Direction.values()) {
				BlockPos neighbor = frame.relative(direction);
				if (!framePositions.contains(neighbor) && overworldNetwork.isConnected(neighbor)) {
					return true;
				}
			}
		}
		return false;
	}

	private void refreshEndPortalLinks() {
		ServerLevel overworld = server.overworld();
		DimensionBuildingNetwork overworldNetwork = getNetwork(overworld);
		Set<EndPortalLink> links = new HashSet<>();
		for (EndPortalLink knownPortal : overworldData.getEndPortalLinks()) {
			if (!isConnectedPortalFrame(knownPortal.frames(), overworldNetwork)) {
				continue;
			}
			if (!overworld.isLoaded(knownPortal.portal())
					|| overworld.getBlockState(knownPortal.portal()).is(Blocks.END_PORTAL)) {
				links.add(knownPortal);
			}
		}

		Set<BlockPos> candidates = new HashSet<>(overworldNetwork.connectedPositions());
		overworldData.getAnchor().ifPresent(candidates::add);
		for (BlockPos connected : candidates) {
			for (Direction direction : Direction.values()) {
				BlockPos frame = connected.relative(direction);
				if (!overworld.getBlockState(frame).is(Blocks.END_PORTAL_FRAME)) {
					continue;
				}
				findConnectedEndPortal(overworld, frame, overworldNetwork).ifPresent(links::add);
			}
		}

		if (!links.equals(overworldData.getEndPortalLinks())) {
			overworldData.setEndPortalLinks(links);
			DimensionBuildingNetwork endNetwork = networks.get(Level.END);
			ServerLevel end = server.getLevel(Level.END);
			if (endNetwork != null && end != null) {
				endNetwork.recalculate(anchorPositions(end));
			}
		}
	}

	private Optional<EndPortalLink> findConnectedEndPortal(
			ServerLevel overworld,
			BlockPos frame,
			DimensionBuildingNetwork overworldNetwork
	) {
		Set<BlockPos> portals = new HashSet<>();
		for (int x = -3; x <= 3; x++) {
			for (int y = -2; y <= 2; y++) {
				for (int z = -3; z <= 3; z++) {
					BlockPos portal = frame.offset(x, y, z);
					if (overworld.getBlockState(portal).is(Blocks.END_PORTAL)) {
						portals.add(portal.immutable());
					}
				}
			}
		}
		Optional<BlockPos> portal = portals.stream().min(BlockPos::compareTo);
		if (portal.isPresent()) {
			Set<BlockPos> frames = findEndPortalFrames(overworld, portal.orElseThrow());
			if (!frames.isEmpty() && isConnectedPortalFrame(frames, overworldNetwork)) {
				return Optional.of(new EndPortalLink(portal.orElseThrow(), frames));
			}
		}
		return Optional.empty();
	}

	private Set<BlockPos> findEndPortalFrames(ServerLevel overworld, BlockPos portal) {
		Set<BlockPos> frames = new HashSet<>();
		for (int x = -3; x <= 3; x++) {
			for (int y = -2; y <= 2; y++) {
				for (int z = -3; z <= 3; z++) {
					BlockPos frame = portal.offset(x, y, z);
					if (overworld.getBlockState(frame).is(Blocks.END_PORTAL_FRAME)) {
						frames.add(frame.immutable());
					}
				}
			}
		}
		return Set.copyOf(frames);
	}
}
