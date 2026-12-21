package com.thomas.connectedbuilding;

import com.thomas.connectedbuilding.world.AnchorManager;
import com.thomas.connectedbuilding.world.BuildingSystem;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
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

		ServerLifecycleEvents.SERVER_STARTED.register(server -> {
			AnchorManager.ensureAnchor(server);
			BuildingSystem.get(server);
		});

		ServerTickEvents.END_LEVEL_TICK.register(level -> {
			AnchorManager.validateAnchor(level);
			if (level.dimension() == Level.OVERWORLD) {
				BuildingSystem system = BuildingSystem.get(level.getServer());
				system.processPendingPlacements();
				serverTickCount++;
				if (serverTickCount % 20 == 0) {
					system.validateLoadedRegistry();
				}
			}
		});

		PlayerBlockBreakEvents.BEFORE.register((level, player, pos, state, blockEntity) -> {
			if (level instanceof ServerLevel serverLevel && serverLevel.dimension() == Level.OVERWORLD) {
				return !BuildingSystem.get(serverLevel.getServer()).isAnchor(pos);
			}
			return true;
		});

		PlayerBlockBreakEvents.AFTER.register((level, player, pos, state, blockEntity) -> {
			if (level instanceof ServerLevel serverLevel && serverLevel.dimension() == Level.OVERWORLD) {
				BuildingSystem.get(serverLevel.getServer()).removePlayerPlaced(pos);
			}
		});
	}

	public static Identifier id(String path) {
		return Identifier.fromNamespaceAndPath(MOD_ID, path);
	}
}
