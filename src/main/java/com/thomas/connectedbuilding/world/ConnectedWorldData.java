package com.thomas.connectedbuilding.world;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.thomas.connectedbuilding.ConnectedBuildingMod;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;

import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

public final class ConnectedWorldData extends SavedData {
	static final Codec<ConnectedWorldData> CODEC = RecordCodecBuilder.create(instance -> instance.group(
			BlockPos.CODEC.optionalFieldOf("anchor").forGetter(data -> Optional.ofNullable(data.anchor)),
			BlockPos.CODEC.listOf().optionalFieldOf("playerPlaced", List.of()).forGetter(data -> data.playerPlaced.stream().toList()),
			BlockPos.CODEC.listOf().optionalFieldOf("playerPlacedFluidSources", List.of()).forGetter(data -> data.playerPlacedFluidSources.stream().toList())
	).apply(instance, ConnectedWorldData::new));

	private static final SavedDataType<ConnectedWorldData> TYPE = new SavedDataType<>(
			ConnectedBuildingMod.id("connected_world_data"),
			ConnectedWorldData::new,
			CODEC,
			null
	);

	private BlockPos anchor;
	private final Set<BlockPos> playerPlaced = new HashSet<>();
	private final Set<BlockPos> playerPlacedFluidSources = new HashSet<>();

	ConnectedWorldData() {
	}

	private ConnectedWorldData(Optional<BlockPos> anchor, List<BlockPos> playerPlaced, List<BlockPos> playerPlacedFluidSources) {
		this.anchor = anchor.map(BlockPos::immutable).orElse(null);
		playerPlaced.forEach(pos -> this.playerPlaced.add(pos.immutable()));
		playerPlacedFluidSources.forEach(pos -> {
			BlockPos immutablePos = pos.immutable();
			this.playerPlaced.add(immutablePos);
			this.playerPlacedFluidSources.add(immutablePos);
		});
	}

	public static ConnectedWorldData get(MinecraftServer server) {
		return server.getDataStorage().computeIfAbsent(TYPE);
	}

	public Optional<BlockPos> getAnchor() {
		return Optional.ofNullable(anchor);
	}

	public void setAnchor(BlockPos anchor) {
		this.anchor = anchor.immutable();
		setDirty();
	}

	public Set<BlockPos> getPlayerPlaced() {
		return Set.copyOf(playerPlaced);
	}

	public Set<BlockPos> getPlayerPlacedFluidSources() {
		return Set.copyOf(playerPlacedFluidSources);
	}

	public void addPlayerPlaced(BlockPos pos) {
		BlockPos immutablePos = pos.immutable();
		boolean changed = playerPlaced.add(immutablePos);
		changed |= playerPlacedFluidSources.remove(immutablePos);
		if (changed) {
			setDirty();
		}
	}

	public void addPlayerPlacedFluidSource(BlockPos pos) {
		BlockPos immutablePos = pos.immutable();
		boolean changed = playerPlaced.add(immutablePos);
		changed |= playerPlacedFluidSources.add(immutablePos);
		if (changed) {
			setDirty();
		}
	}

	public void removePlayerPlaced(BlockPos pos) {
		boolean changed = playerPlaced.remove(pos);
		changed |= playerPlacedFluidSources.remove(pos);
		if (changed) {
			setDirty();
		}
	}

	public void replacePlayerPlaced(Set<BlockPos> positions) {
		HashSet<BlockPos> immutablePositions = new HashSet<>();
		positions.forEach(pos -> immutablePositions.add(pos.immutable()));
		if (!playerPlaced.equals(immutablePositions)) {
			playerPlaced.clear();
			playerPlaced.addAll(immutablePositions);
			setDirty();
		}
		if (playerPlacedFluidSources.retainAll(immutablePositions)) {
			setDirty();
		}
	}
}
