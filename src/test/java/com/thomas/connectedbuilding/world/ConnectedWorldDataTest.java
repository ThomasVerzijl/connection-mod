package com.thomas.connectedbuilding.world;

import com.google.gson.JsonElement;
import com.mojang.serialization.JsonOps;
import net.minecraft.core.BlockPos;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ConnectedWorldDataTest {
	@Test
	void playerPouredFluidSourceIsPersisted() {
		BlockPos source = new BlockPos(4, 70, -2);
		ConnectedWorldData data = new ConnectedWorldData();
		data.addPlayerPlacedFluidSource(source);

		JsonElement encoded = ConnectedWorldData.CODEC.encodeStart(JsonOps.INSTANCE, data).getOrThrow();
		ConnectedWorldData loaded = ConnectedWorldData.CODEC.parse(JsonOps.INSTANCE, encoded).getOrThrow();

		assertTrue(loaded.getPlayerPlaced().contains(source));
		assertTrue(loaded.getPlayerPlacedFluidSources().contains(source));
	}

	@Test
	void convertingFluidSourceToBlockClearsItsFluidMarker() {
		BlockPos pos = new BlockPos(4, 70, -2);
		ConnectedWorldData data = new ConnectedWorldData();
		data.addPlayerPlacedFluidSource(pos);

		data.addPlayerPlaced(pos);

		assertTrue(data.getPlayerPlaced().contains(pos));
		assertFalse(data.getPlayerPlacedFluidSources().contains(pos));
	}
}
