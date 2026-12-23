package com.thomas.connectedbuilding.world;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.thomas.connectedbuilding.ConnectedBuildingMod;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

public final class ConnectedDimensionData extends SavedData implements PlayerPlacedData {
	private static final Codec<ConnectedDimensionData> CODEC = RecordCodecBuilder.create(instance -> instance.group(
			BlockPos.CODEC.listOf().optionalFieldOf("playerPlaced", List.of())
					.forGetter(data -> data.playerPlaced.stream().toList()),
			BlockPos.CODEC.listOf().optionalFieldOf("playerPlacedFluidSources", List.of())
					.forGetter(data -> data.playerPlacedFluidSources.stream().toList()),
			NetherPortalLink.CODEC.listOf().optionalFieldOf("netherPortalLinks", List.of())
					.forGetter(data -> data.netherPortalLinks)
	).apply(instance, ConnectedDimensionData::new));

	private static final SavedDataType<ConnectedDimensionData> TYPE = new SavedDataType<>(
			ConnectedBuildingMod.id("connected_dimension_data"),
			ConnectedDimensionData::new,
			CODEC,
			null
	);

	private final Set<BlockPos> playerPlaced = new HashSet<>();
	private final Set<BlockPos> playerPlacedFluidSources = new HashSet<>();
	private final List<NetherPortalLink> netherPortalLinks = new java.util.ArrayList<>();

	private ConnectedDimensionData() {
	}

	private ConnectedDimensionData(
			List<BlockPos> playerPlaced,
			List<BlockPos> playerPlacedFluidSources,
			List<NetherPortalLink> netherPortalLinks
	) {
		playerPlaced.forEach(pos -> this.playerPlaced.add(pos.immutable()));
		playerPlacedFluidSources.forEach(pos -> {
			BlockPos immutablePos = pos.immutable();
			this.playerPlaced.add(immutablePos);
			this.playerPlacedFluidSources.add(immutablePos);
		});
		this.netherPortalLinks.addAll(netherPortalLinks);
	}

	public static ConnectedDimensionData get(ServerLevel level) {
		return level.getDataStorage().computeIfAbsent(TYPE);
	}

	@Override
	public Set<BlockPos> getPlayerPlaced() {
		return Set.copyOf(playerPlaced);
	}

	@Override
	public Set<BlockPos> getPlayerPlacedFluidSources() {
		return Set.copyOf(playerPlacedFluidSources);
	}

	@Override
	public void addPlayerPlaced(BlockPos pos) {
		BlockPos immutablePos = pos.immutable();
		boolean changed = playerPlaced.add(immutablePos);
		changed |= playerPlacedFluidSources.remove(immutablePos);
		if (changed) {
			setDirty();
		}
	}

	@Override
	public void addPlayerPlacedFluidSource(BlockPos pos) {
		BlockPos immutablePos = pos.immutable();
		boolean changed = playerPlaced.add(immutablePos);
		changed |= playerPlacedFluidSources.add(immutablePos);
		if (changed) {
			setDirty();
		}
	}

	@Override
	public void removePlayerPlaced(BlockPos pos) {
		boolean changed = playerPlaced.remove(pos);
		changed |= playerPlacedFluidSources.remove(pos);
		if (changed) {
			setDirty();
		}
	}

	@Override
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

	public List<NetherPortalLink> getNetherPortalLinks() {
		return List.copyOf(netherPortalLinks);
	}

	public void setNetherPortalLinks(List<NetherPortalLink> links) {
		if (!netherPortalLinks.equals(links)) {
			netherPortalLinks.clear();
			netherPortalLinks.addAll(links);
			setDirty();
		}
	}
}
