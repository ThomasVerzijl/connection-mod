package com.thomas.connectedbuilding.world;

import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.Heightmap;

import java.util.Optional;

public final class AnchorManager {
	private AnchorManager() {
	}

	public static void ensureAnchor(MinecraftServer server) {
		ServerLevel overworld = server.overworld();
		ConnectedWorldData data = ConnectedWorldData.get(server);

		if (data.getAnchor().isPresent()) {
			return;
		}

		BlockPos spawn = overworld.getRespawnData().pos();
		int surfaceY = overworld.getHeight(
				Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
				spawn.getX(),
				spawn.getZ()
		);
		BlockPos anchor = new BlockPos(spawn.getX(), surfaceY, spawn.getZ()).immutable();

		overworld.setBlock(anchor, Blocks.BEDROCK.defaultBlockState(), 3);
		data.setAnchor(anchor);
	}

	public static void validateAnchor(ServerLevel level) {
		if (level.dimension() != Level.OVERWORLD) {
			return;
		}

		ConnectedWorldData data = ConnectedWorldData.get(level.getServer());
		Optional<BlockPos> anchor = data.getAnchor();
		if (anchor.isEmpty()) {
			ensureAnchor(level.getServer());
			return;
		}

		BlockPos pos = anchor.orElseThrow();
		if (level.getBlockState(pos).getBlock() != Blocks.BEDROCK) {
			level.setBlock(pos, Blocks.BEDROCK.defaultBlockState(), 3);
		}
	}
}
