package com.thomas.connectedbuilding.core;

import net.minecraft.core.BlockPos;

import java.util.Collections;
import java.util.HashSet;
import java.util.Set;

public final class PlayerPlacedBlockRegistry {
	private final Set<BlockPos> positions = new HashSet<>();

	public void add(BlockPos pos) {
		positions.add(pos.immutable());
	}

	public void remove(BlockPos pos) {
		positions.remove(pos);
	}

	public boolean contains(BlockPos pos) {
		return positions.contains(pos);
	}

	public Set<BlockPos> snapshot() {
		return Set.copyOf(positions);
	}

	public void clear() {
		positions.clear();
	}

	public void replaceWith(Set<BlockPos> newPositions) {
		positions.clear();
		newPositions.forEach(this::add);
	}

	public int size() {
		return positions.size();
	}

	public Set<BlockPos> view() {
		return Collections.unmodifiableSet(positions);
	}
}
