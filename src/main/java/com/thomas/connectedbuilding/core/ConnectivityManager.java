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
		connectedPositions.clear();

		Queue<BlockPos> pending = new ArrayDeque<>();
		pending.add(anchor);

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
		if (placementPos.equals(anchor)) {
			return false;
		}

		for (Direction direction : Direction.values()) {
			BlockPos neighbor = placementPos.relative(direction);
			if (neighbor.equals(anchor) || connectedPositions.contains(neighbor)) {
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
