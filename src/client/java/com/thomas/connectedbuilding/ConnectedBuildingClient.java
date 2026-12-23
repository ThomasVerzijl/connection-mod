package com.thomas.connectedbuilding;

import com.mojang.blaze3d.platform.InputConstants;
import com.thomas.connectedbuilding.network.ConnectedPositionsPayload;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelExtractionEvents;
import net.minecraft.client.KeyMapping;
import net.minecraft.core.BlockPos;
import net.minecraft.gizmos.GizmoStyle;
import net.minecraft.gizmos.Gizmos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.phys.AABB;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

public class ConnectedBuildingClient implements ClientModInitializer {
	private static final KeyMapping TOGGLE_MARKERS = KeyMappingHelper.registerKeyMapping(new KeyMapping(
			"key.connectedbuilding.toggle_markers",
			InputConstants.Type.KEYBOARD,
			InputConstants.KEY_K,
			KeyMapping.Category.MISC
	));
	private static final Map<Identifier, Map<Long, Set<BlockPos>>> CONNECTED_POSITIONS = new HashMap<>();
	private static final double MAX_MARKER_DISTANCE_SQUARED = 64.0 * 64.0;
	private static final int MARKER_COLOR = 0xFF65E572;
	private static final GizmoStyle MARKER_STYLE = GizmoStyle.stroke(MARKER_COLOR, 1.5f);
	private static boolean markersEnabled = true;

	@Override
	public void onInitializeClient() {
		ClientPlayNetworking.registerGlobalReceiver(ConnectedPositionsPayload.TYPE, (payload, context) ->
				context.client().execute(() -> {
					Map<Long, Set<BlockPos>> dimensionPositions =
							CONNECTED_POSITIONS.computeIfAbsent(payload.dimension(), ignored -> new HashMap<>());
					if (payload.replace()) {
						dimensionPositions.clear();
					}
					for (BlockPos pos : payload.positions()) {
						long chunk = ChunkPos.pack(pos.getX() >> 4, pos.getZ() >> 4);
						if (payload.remove()) {
							Set<BlockPos> positions = dimensionPositions.get(chunk);
							if (positions != null && positions.remove(pos) && positions.isEmpty()) {
								dimensionPositions.remove(chunk);
							}
						} else {
							dimensionPositions.computeIfAbsent(chunk, ignored -> new HashSet<>()).add(pos);
						}
					}
				})
		);

		ClientPlayConnectionEvents.JOIN.register((handler, sender, client) -> CONNECTED_POSITIONS.clear());
		ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> CONNECTED_POSITIONS.clear());

		ClientTickEvents.END_CLIENT_TICK.register(client -> {
			while (TOGGLE_MARKERS.consumeClick()) {
				markersEnabled = !markersEnabled;
				if (client.player != null) {
					client.player.sendOverlayMessage(
							Component.translatable(markersEnabled
									? "message.connectedbuilding.markers_on"
									: "message.connectedbuilding.markers_off")
					);
				}
			}
		});

		LevelExtractionEvents.END_EXTRACTION.register(context -> {
			if (!markersEnabled) {
				return;
			}

			Map<Long, Set<BlockPos>> dimensionPositions =
					CONNECTED_POSITIONS.get(context.level().dimension().identifier());
			if (dimensionPositions == null) {
				return;
			}

			BlockPos cameraPos = BlockPos.containing(context.camera().position());
			int centerChunkX = cameraPos.getX() >> 4;
			int centerChunkZ = cameraPos.getZ() >> 4;
			try (Gizmos.TemporaryCollection ignored =
						 context.levelRenderer().collectPerFrameRenderThreadGizmos()) {
				for (int chunkX = centerChunkX - 5; chunkX <= centerChunkX + 5; chunkX++) {
					for (int chunkZ = centerChunkZ - 5; chunkZ <= centerChunkZ + 5; chunkZ++) {
						Set<BlockPos> positions = dimensionPositions.get(ChunkPos.pack(chunkX, chunkZ));
						if (positions == null) {
							continue;
						}
						for (BlockPos pos : positions) {
							if (context.level().isLoaded(pos)
									&& pos.distToCenterSqr(context.camera().position()) <= MAX_MARKER_DISTANCE_SQUARED) {
								Gizmos.cuboid(
										new AABB(
												pos.getX() + 0.39, pos.getY() + 1.02, pos.getZ() + 0.39,
												pos.getX() + 0.61, pos.getY() + 1.24, pos.getZ() + 0.61
										),
										MARKER_STYLE
								);
							}
						}
					}
				}
			}
		});
	}
}
