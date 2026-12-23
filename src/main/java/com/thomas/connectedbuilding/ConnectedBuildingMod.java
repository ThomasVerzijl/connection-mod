package com.thomas.connectedbuilding;

import com.thomas.connectedbuilding.world.AnchorManager;
import com.thomas.connectedbuilding.world.BuildingSystem;
import com.thomas.connectedbuilding.network.ConnectedPositionsPayload;
import com.thomas.connectedbuilding.network.ConnectedPositionSync;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.entity.event.v1.ServerEntityLevelChangeEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.world.level.Level;
import net.minecraft.server.level.ServerLevel;

import net.minecraft.resources.Identifier;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class ConnectedBuildingMod implements ModInitializer {
	public static final String MOD_ID = "connectedbuilding";
	private static int serverTickCount;

	// This logger is used to write text to the console and the log file.
	// It is considered best practice to use your mod id as the logger's name.
	// That way, it's clear which mod wrote info, warnings, and errors.
	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

	@Override
	public void onInitialize() {
		LOGGER.info("Connected Building mod initialized");
		PayloadTypeRegistry.clientboundPlay().register(
				ConnectedPositionsPayload.TYPE,
				ConnectedPositionsPayload.STREAM_CODEC
		);

		ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> {
			ServerLevel level = handler.player.level();
			ConnectedPositionSync.sendToPlayer(
					handler.player,
					level.dimension().identifier(),
					BuildingSystem.get(server).connectedPositions(level)
			);
		});

		ServerEntityLevelChangeEvents.AFTER_PLAYER_CHANGE_LEVEL.register((player, origin, destination) ->
				BuildingSystem.get(destination.getServer()).onPlayerChangedLevel(player, destination)
		);

		ServerLifecycleEvents.SERVER_STARTED.register(server -> {
			AnchorManager.ensureAnchor(server);
			BuildingSystem.get(server);
		});

		ServerTickEvents.END_LEVEL_TICK.register(level -> {
			AnchorManager.validateAnchor(level);
			if (BuildingSystem.isManagedDimension(level)) {
				BuildingSystem.get(level.getServer()).processPendingPlacements(level);
			}
			if (level.dimension() == Level.OVERWORLD) {
				BuildingSystem system = BuildingSystem.get(level.getServer());
				serverTickCount++;
				if (serverTickCount % 20 == 0) {
					ServerLevel nether = level.getServer().getLevel(Level.NETHER);
					ServerLevel end = level.getServer().getLevel(Level.END);
					system.validateLoadedRegistry(level);
					if (nether != null) {
						system.validateLoadedRegistry(nether);
					}
					if (end != null) {
						system.validateLoadedRegistry(end);
					}
					system.refreshPortalConnections();
				}
			}
		});

		PlayerBlockBreakEvents.BEFORE.register((level, player, pos, state, blockEntity) -> {
			if (level instanceof ServerLevel serverLevel && BuildingSystem.isManagedDimension(serverLevel)) {
				return serverLevel.dimension() != Level.OVERWORLD
						|| !BuildingSystem.get(serverLevel.getServer()).isAnchor(serverLevel, pos);
			}
			return true;
		});

		PlayerBlockBreakEvents.AFTER.register((level, player, pos, state, blockEntity) -> {
			if (level instanceof ServerLevel serverLevel && BuildingSystem.isManagedDimension(serverLevel)) {
				BuildingSystem.get(serverLevel.getServer()).removePlayerPlaced(serverLevel, pos);
			}
		});
	}

	public static Identifier id(String path) {
		return Identifier.fromNamespaceAndPath(MOD_ID, path);
	}
}
