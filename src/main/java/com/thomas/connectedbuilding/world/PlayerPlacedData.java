package com.thomas.connectedbuilding.world;

import net.minecraft.core.BlockPos;

import java.util.Set;

public interface PlayerPlacedData {
	Set<BlockPos> getPlayerPlaced();

	Set<BlockPos> getPlayerPlacedFluidSources();

	void addPlayerPlaced(BlockPos pos);

	void addPlayerPlacedFluidSource(BlockPos pos);

	void removePlayerPlaced(BlockPos pos);

	void replacePlayerPlaced(Set<BlockPos> positions);
}
