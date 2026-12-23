package com.thomas.connectedbuilding.world;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.BlockUtil;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.NetherPortalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.portal.PortalShape;

import java.util.HashSet;
import java.util.Optional;
import java.util.Set;

final class PortalUtils {
	private PortalUtils() {
	}

	static Optional<PortalStructure> findNetherPortal(ServerLevel level, BlockPos portalPos) {
		BlockState portalState = level.getBlockState(portalPos);
		if (!portalState.is(Blocks.NETHER_PORTAL)) {
			return Optional.empty();
		}

		Direction.Axis horizontalAxis = portalState.getValue(NetherPortalBlock.AXIS);
		PortalShape shape = PortalShape.findAnyShape(level, portalPos, horizontalAxis);
		if (!shape.isValid()) {
			return Optional.empty();
		}

		BlockUtil.FoundRectangle rectangle = BlockUtil.getLargestRectangleAround(
				portalPos,
				horizontalAxis,
				21,
				Direction.Axis.Y,
				21,
				pos -> level.getBlockState(pos).is(Blocks.NETHER_PORTAL)
		);
		if (rectangle.axis1Size < 2 || rectangle.axis2Size < 3) {
			return Optional.empty();
		}

		Set<BlockPos> interior = new HashSet<>();
		Set<BlockPos> frame = new HashSet<>();
		for (int horizontal = 0; horizontal < rectangle.axis1Size; horizontal++) {
			for (int vertical = 0; vertical < rectangle.axis2Size; vertical++) {
				int x = rectangle.minCorner.getX() + (horizontalAxis == Direction.Axis.X ? horizontal : 0);
				int z = rectangle.minCorner.getZ() + (horizontalAxis == Direction.Axis.Z ? horizontal : 0);
				BlockPos portalBlock = new BlockPos(x, rectangle.minCorner.getY() + vertical, z);
				interior.add(portalBlock);
				for (Direction direction : Direction.values()) {
					BlockPos neighbor = portalBlock.relative(direction);
					if (level.getBlockState(neighbor).is(Blocks.OBSIDIAN)) {
						frame.add(neighbor.immutable());
					}
				}
			}
		}
		if (frame.size() < 10) {
			return Optional.empty();
		}

		Set<BlockPos> anchors = new HashSet<>(interior);
		anchors.addAll(frame);
		return Optional.of(new PortalStructure(portalPos.immutable(), Set.copyOf(frame), Set.copyOf(anchors)));
	}

	record PortalStructure(BlockPos portal, Set<BlockPos> frame, Set<BlockPos> anchors) {
	}
}
