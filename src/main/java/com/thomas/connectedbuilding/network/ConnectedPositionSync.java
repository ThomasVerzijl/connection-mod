package com.thomas.connectedbuilding.network;

import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.resources.Identifier;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

public final class ConnectedPositionSync {
	private static final int POSITIONS_PER_PACKET = 512;

	private ConnectedPositionSync() {
	}

	public static void sendChanges(
			ServerLevel level,
			Set<BlockPos> addedPositions,
			Set<BlockPos> removedPositions
	) {
		for (ServerPlayer player : level.getServer().getPlayerList().getPlayers()) {
				if (player.level() != level) {
				continue;
			}
			if (!ServerPlayNetworking.canSend(player, ConnectedPositionsPayload.TYPE)) {
				continue;
			}
			sendPositions(player, level.dimension().identifier(), addedPositions, false, false);
			sendPositions(player, level.dimension().identifier(), removedPositions, false, true);
		}
	}

	public static void sendToPlayer(ServerPlayer player, Identifier dimension, Set<BlockPos> positions) {
		if (!ServerPlayNetworking.canSend(player, ConnectedPositionsPayload.TYPE)) {
			return;
		}

		sendPositions(player, dimension, positions, true, false);
	}

	private static void sendPositions(
			ServerPlayer player,
			Identifier dimension,
			Set<BlockPos> positions,
			boolean replace,
			boolean remove
	) {
		List<BlockPos> snapshot = new ArrayList<>(positions);
		if (snapshot.isEmpty()) {
			if (replace) {
				ServerPlayNetworking.send(
						player,
						new ConnectedPositionsPayload(dimension, true, false, List.of())
				);
			}
			return;
		}

		for (int start = 0; start < snapshot.size(); start += POSITIONS_PER_PACKET) {
			int end = Math.min(start + POSITIONS_PER_PACKET, snapshot.size());
			ServerPlayNetworking.send(
					player,
					new ConnectedPositionsPayload(dimension, replace, remove, snapshot.subList(start, end))
			);
			replace = false;
		}
	}
}
