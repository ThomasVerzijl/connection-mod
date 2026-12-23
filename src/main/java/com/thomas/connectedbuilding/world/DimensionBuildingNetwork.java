package com.thomas.connectedbuilding.world;

import com.thomas.connectedbuilding.core.ConnectivityManager;
import com.thomas.connectedbuilding.core.PlayerPlacedBlockRegistry;
import com.thomas.connectedbuilding.network.ConnectedPositionSync;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

public final class DimensionBuildingNetwork {
	private final ServerLevel level;
	private final PlayerPlacedData data;
	private final PlayerPlacedBlockRegistry registry = new PlayerPlacedBlockRegistry();
	private final ConnectivityManager connectivity = new ConnectivityManager();
	private final Map<BlockPos, PendingPlacement> pendingPlacements = new HashMap<>();
	private final Set<BlockPos> trackedSources = new HashSet<>();
	private Set<BlockPos> anchors = Set.of();

	public DimensionBuildingNetwork(ServerLevel level, PlayerPlacedData data) {
		this.level = level;
		this.data = data;
		registry.replaceWith(data.getPlayerPlaced());
		trackedSources.addAll(data.getPlayerPlacedFluidSources());
	}

	public boolean canPlace(BlockPos pos) {
		return connectivity.canPlaceNextTo(pos, anchors);
	}

	public boolean isConnected(BlockPos pos) {
		return anchors.contains(pos) || connectivity.isConnected(pos);
	}

	public boolean isAnchor(BlockPos pos) {
		return anchors.contains(pos);
	}

	public Set<BlockPos> connectedPositions() {
		return connectivity.snapshot();
	}

	public Set<BlockPos> markedPositions() {
		Set<BlockPos> positions = new HashSet<>(connectivity.snapshot());
		positions.addAll(anchors);
		return Set.copyOf(positions);
	}

	public void notePendingPlacement(BlockPos pos) {
		notePendingPlacement(pos, false);
	}

	public void notePendingFluidPlacement(BlockPos pos) {
		notePendingPlacement(pos, true);
	}

	private void notePendingPlacement(BlockPos pos, boolean fluidSourceOnly) {
		BlockPos target = pos.immutable();
		Map<BlockPos, BlockState> before = new HashMap<>();
		before.put(target, level.getBlockState(target));
		if (!fluidSourceOnly) {
			for (Direction direction : Direction.values()) {
				BlockPos neighbor = target.relative(direction);
				before.put(neighbor, level.getBlockState(neighbor));
			}
		}
		pendingPlacements.put(target, new PendingPlacement(Map.copyOf(before), fluidSourceOnly));
	}

	public boolean processPendingPlacements() {
		if (pendingPlacements.isEmpty()) {
			return false;
		}

		boolean changed = false;
		for (Map.Entry<BlockPos, PendingPlacement> pending : pendingPlacements.entrySet()) {
			BlockPos target = pending.getKey();
			BlockState placedState = level.getBlockState(target);
			FluidState targetFluid = level.getFluidState(target);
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
				if (!level.isLoaded(pos)) {
					continue;
				}

				BlockState current = level.getBlockState(pos);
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
			recalculate(anchors);
		}
		return changed;
	}

	public void removePlayerPlaced(BlockPos pos) {
		if (registry.contains(pos)) {
			registry.remove(pos);
			trackedSources.remove(pos);
			data.removePlayerPlaced(pos);
			recalculate(anchors);
		}
	}

	public void validateLoadedRegistry() {
		boolean changed = false;
		for (BlockPos pos : registry.snapshot()) {
			if (!level.isLoaded(pos)) {
				continue;
			}

			BlockState state = level.getBlockState(pos);
			if (state.isAir()) {
				registry.remove(pos);
				trackedSources.remove(pos);
				changed = true;
				continue;
			}

			if (trackedSources.contains(pos) && !level.getFluidState(pos).isSource()) {
				registry.remove(pos);
				trackedSources.remove(pos);
				changed = true;
			}
		}

		if (changed) {
			data.replacePlayerPlaced(registry.snapshot());
			recalculate(anchors);
		}
	}

	public void recalculate(Set<BlockPos> newAnchors) {
		Set<BlockPos> previousPositions = markedPositions();
		anchors = newAnchors.stream().map(BlockPos::immutable).collect(java.util.stream.Collectors.toUnmodifiableSet());
		connectivity.recalculate(anchors, registry.snapshot());
		Set<BlockPos> currentPositions = markedPositions();
		if (previousPositions.equals(currentPositions)) {
			return;
		}

		Set<BlockPos> addedPositions = new HashSet<>(currentPositions);
		addedPositions.removeAll(previousPositions);
		Set<BlockPos> removedPositions = new HashSet<>(previousPositions);
		removedPositions.removeAll(currentPositions);
		ConnectedPositionSync.sendChanges(level, addedPositions, removedPositions);
	}

	private record PendingPlacement(Map<BlockPos, BlockState> before, boolean fluidSourceOnly) {
	}
}
