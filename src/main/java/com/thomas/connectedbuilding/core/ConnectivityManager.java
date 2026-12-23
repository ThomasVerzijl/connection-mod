package com.thomas.connectedbuilding.core;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;

import java.util.ArrayDeque;
import java.util.Collections;
import java.util.HashSet;
import java.util.Queue;
import java.util.Set;

public final class ConnectivityManager {
	private final Set<BlockPos> connectedPositions = new HashSet<>();

	public Set<BlockPos> recalculate(BlockPos anchor, Set<BlockPos> playerPlacedPositions) {
		return recalculate(Set.of(anchor), playerPlacedPositions);
	}

	public Set<BlockPos> recalculate(Set<BlockPos> anchors, Set<BlockPos> playerPlacedPositions) {
		connectedPositions.clear();

		Queue<BlockPos> pending = new ArrayDeque<>();
		pending.addAll(anchors);

		while (!pending.isEmpty()) {
			BlockPos current = pending.remove();

			for (Direction direction : Direction.values()) {
				BlockPos neighbor = current.relative(direction);
				if (playerPlacedPositions.contains(neighbor) && connectedPositions.add(neighbor)) {
					pending.add(neighbor);
				}
			}
		}

		return snapshot();
	}

	public boolean isConnected(BlockPos pos) {
		return connectedPositions.contains(pos);
	}

	public boolean canPlaceNextTo(BlockPos placementPos, BlockPos anchor) {
		return canPlaceNextTo(placementPos, Set.of(anchor));
	}

	public boolean canPlaceNextTo(BlockPos placementPos, Set<BlockPos> anchors) {
		if (anchors.contains(placementPos)) {
			return false;
		}

		for (Direction direction : Direction.values()) {
			BlockPos neighbor = placementPos.relative(direction);
			if (anchors.contains(neighbor) || connectedPositions.contains(neighbor)) {
				return true;
			}
		}

		return false;
	}

	public Set<BlockPos> snapshot() {
		return Set.copyOf(connectedPositions);
	}

	public Set<BlockPos> view() {
		return Collections.unmodifiableSet(connectedPositions);
	}
}
