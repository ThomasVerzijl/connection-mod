package com.thomas.connectedbuilding.world;

import com.thomas.connectedbuilding.core.ConnectivityManager;
import com.thomas.connectedbuilding.core.PlayerPlacedBlockRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;

import java.util.HashMap;
import java.util.Map;

public final class BuildingSystem {
	private static final Map<MinecraftServer, BuildingSystem> SYSTEMS = new HashMap<>();

	private final MinecraftServer server;
	private final PlayerPlacedBlockRegistry registry = new PlayerPlacedBlockRegistry();
	private final ConnectivityManager connectivity = new ConnectivityManager();
	private final Map<BlockPos, PendingPlacement> pendingPlacements = new HashMap<>();
	private final java.util.Set<BlockPos> trackedSources = new java.util.HashSet<>();

	private BuildingSystem(MinecraftServer server) {
		this.server = server;
		ConnectedWorldData data = ConnectedWorldData.get(server);
		registry.replaceWith(data.getPlayerPlaced());
		trackedSources.addAll(data.getPlayerPlacedFluidSources());
		recalculate();
	}

	public static BuildingSystem get(MinecraftServer server) {
		return SYSTEMS.computeIfAbsent(server, BuildingSystem::new);
	}

	public boolean canPlace(BlockPos pos) {
		return ConnectedWorldData.get(server).getAnchor()
				.map(anchor -> connectivity.canPlaceNextTo(pos, anchor))
				.orElse(false);
	}

	public void notePendingPlacement(BlockPos pos) {
		notePendingPlacement(pos, false);
	}

	public void notePendingFluidPlacement(BlockPos pos) {
		notePendingPlacement(pos, true);
	}

	private void notePendingPlacement(BlockPos pos, boolean fluidSourceOnly) {
		ServerLevel overworld = server.overworld();
		BlockPos target = pos.immutable();
		Map<BlockPos, BlockState> before = new HashMap<>();
		if (fluidSourceOnly) {
			before.put(target, overworld.getBlockState(target));
		} else {
			before.put(target, overworld.getBlockState(target));
			for (Direction direction : Direction.values()) {
				BlockPos neighbor = target.relative(direction);
				before.put(neighbor, overworld.getBlockState(neighbor));
			}
		}
		pendingPlacements.put(target, new PendingPlacement(Map.copyOf(before), fluidSourceOnly));
	}

	public void processPendingPlacements() {
		if (pendingPlacements.isEmpty()) {
			return;
		}

		ServerLevel overworld = server.overworld();
		boolean changed = false;
		ConnectedWorldData data = ConnectedWorldData.get(server);
		for (Map.Entry<BlockPos, PendingPlacement> pending : pendingPlacements.entrySet()) {
			BlockPos target = pending.getKey();
			BlockState placedState = overworld.getBlockState(target);
			FluidState targetFluid = overworld.getFluidState(target);
			PendingPlacement placement = pending.getValue();
			if (placement.fluidSourceOnly()) {
				BlockState previous = placement.before().get(target);
				if (!targetFluid.isSource() || previous.getFluidState().isSource()) {
					continue;
				}

				registry.add(target);
				data.addPlayerPlacedFluidSource(target);
				trackedSources.add(target);
				changed = true;
				continue;
			}
			if (placedState.isAir()) {
				continue;
			}

			for (Map.Entry<BlockPos, BlockState> before : placement.before().entrySet()) {
				BlockPos pos = before.getKey();
				if (!overworld.isLoaded(pos)) {
					continue;
				}

				BlockState current = overworld.getBlockState(pos);
				if (current.isAir() || current.equals(before.getValue())) {
					continue;
				}

				if (pos.equals(target) || current.getBlock() == placedState.getBlock()) {
					registry.add(pos);
					data.addPlayerPlaced(pos);
					trackedSources.remove(pos);
					changed = true;
				}
			}
		}
		pendingPlacements.clear();
		if (changed) {
			recalculate();
		}
	}

	public void removePlayerPlaced(BlockPos pos) {
		if (registry.contains(pos)) {
			registry.remove(pos);
			trackedSources.remove(pos);
			ConnectedWorldData.get(server).removePlayerPlaced(pos);
			recalculate();
		}
	}

	public void validateLoadedRegistry() {
		ServerLevel overworld = server.overworld();
		boolean changed = false;
		for (BlockPos pos : registry.snapshot()) {
			if (!overworld.isLoaded(pos)) {
				continue;
			}

			BlockState state = overworld.getBlockState(pos);
			if (state.isAir()) {
				registry.remove(pos);
				trackedSources.remove(pos);
				changed = true;
				continue;
			}

			if (trackedSources.contains(pos) && !overworld.getFluidState(pos).isSource()) {
				registry.remove(pos);
				trackedSources.remove(pos);
				changed = true;
			}
		}

		if (changed) {
			ConnectedWorldData data = ConnectedWorldData.get(server);
			data.replacePlayerPlaced(registry.snapshot());
			recalculate();
		}
	}

	public void recalculate() {
		ConnectedWorldData data = ConnectedWorldData.get(server);
		data.getAnchor().ifPresent(anchor -> connectivity.recalculate(anchor, registry.snapshot()));
	}

	public boolean isAnchor(BlockPos pos) {
		return ConnectedWorldData.get(server).getAnchor().filter(pos::equals).isPresent();
	}

	private record PendingPlacement(Map<BlockPos, BlockState> before, boolean fluidSourceOnly) {
	}
}
