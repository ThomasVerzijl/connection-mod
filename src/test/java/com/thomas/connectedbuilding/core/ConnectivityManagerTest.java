package com.thomas.connectedbuilding.core;

import net.minecraft.core.BlockPos;
import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ConnectivityManagerTest {
	@Test
	void anchorAndSixDirectionalChainAreConnected() {
		BlockPos anchor = new BlockPos(0, 64, 0);
		BlockPos a = new BlockPos(1, 64, 0);
		BlockPos b = new BlockPos(2, 64, 0);
		BlockPos c = new BlockPos(2, 65, 0);

		ConnectivityManager manager = new ConnectivityManager();
		Set<BlockPos> registry = Set.of(a, b, c);

		manager.recalculate(anchor, registry);

		assertTrue(manager.isConnected(a));
		assertTrue(manager.isConnected(b));
		assertTrue(manager.isConnected(c));
		assertTrue(manager.canPlaceNextTo(new BlockPos(2, 66, 0), anchor));
	}

	@Test
	void middleBlockRemovalDisconnectsOnlyItsSide() {
		BlockPos anchor = new BlockPos(0, 64, 0);
		BlockPos a = new BlockPos(1, 64, 0);
		BlockPos b = new BlockPos(2, 64, 0);
		BlockPos c = new BlockPos(3, 64, 0);

		ConnectivityManager manager = new ConnectivityManager();
		Set<BlockPos> before = Set.of(a, b, c);
		manager.recalculate(anchor, before);

		Set<BlockPos> after = new HashSet<>(before);
		after.remove(b);
		manager.recalculate(anchor, after);

		assertTrue(manager.isConnected(a));
		assertFalse(manager.isConnected(c));
		assertFalse(manager.canPlaceNextTo(new BlockPos(4, 64, 0), anchor));
	}

	@Test
	void newBridgeReconnectsPreviouslyDisconnectedBlocks() {
		BlockPos anchor = new BlockPos(0, 64, 0);
		BlockPos a = new BlockPos(1, 64, 0);
		BlockPos c = new BlockPos(3, 64, 0);
		BlockPos bridge = new BlockPos(2, 64, 0);

		ConnectivityManager manager = new ConnectivityManager();
		manager.recalculate(anchor, Set.of(a, c));
		assertFalse(manager.isConnected(c));

		manager.recalculate(anchor, Set.of(a, c, bridge));

		assertTrue(manager.isConnected(c));
		assertTrue(manager.canPlaceNextTo(new BlockPos(4, 64, 0), anchor));
	}

	@Test
	void connectedBlocksCanGrowFromMultipleAnchors() {
		BlockPos firstAnchor = new BlockPos(0, 64, 0);
		BlockPos secondAnchor = new BlockPos(10, 64, 0);
		BlockPos firstBlock = new BlockPos(1, 64, 0);
		BlockPos secondBlock = new BlockPos(9, 64, 0);
		ConnectivityManager manager = new ConnectivityManager();

		manager.recalculate(Set.of(firstAnchor, secondAnchor), Set.of(firstBlock, secondBlock));

		assertTrue(manager.isConnected(firstBlock));
		assertTrue(manager.isConnected(secondBlock));
		assertTrue(manager.canPlaceNextTo(new BlockPos(2, 64, 0), Set.of(firstAnchor, secondAnchor)));
		assertFalse(manager.canPlaceNextTo(firstAnchor, Set.of(firstAnchor, secondAnchor)));
	}

	@Test
	void diagonalBlockDoesNotCount() {
		BlockPos anchor = new BlockPos(0, 64, 0);
		BlockPos diagonal = new BlockPos(1, 65, 1);

		ConnectivityManager manager = new ConnectivityManager();
		manager.recalculate(anchor, Set.of(diagonal));

		assertFalse(manager.isConnected(diagonal));
		assertFalse(manager.canPlaceNextTo(diagonal, anchor));
	}
}
