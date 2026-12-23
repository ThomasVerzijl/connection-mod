package com.thomas.connectedbuilding.world;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.BlockPos;

import java.util.Set;

public record NetherPortalLink(
		BlockPos netherPortal,
		BlockPos overworldPortal,
		Set<BlockPos> anchors,
		Set<BlockPos> overworldFrame
) {
	public static final Codec<NetherPortalLink> CODEC = RecordCodecBuilder.create(instance -> instance.group(
			BlockPos.CODEC.fieldOf("netherPortal").forGetter(NetherPortalLink::netherPortal),
			BlockPos.CODEC.fieldOf("overworldPortal").forGetter(NetherPortalLink::overworldPortal),
			BlockPos.CODEC.listOf().fieldOf("anchors").forGetter(link -> link.anchors().stream().toList()),
			BlockPos.CODEC.listOf().fieldOf("overworldFrame")
					.forGetter(link -> link.overworldFrame().stream().toList())
	).apply(instance, (netherPortal, overworldPortal, anchors, overworldFrame) ->
			new NetherPortalLink(
					netherPortal,
					overworldPortal,
					Set.copyOf(anchors),
					Set.copyOf(overworldFrame)
			)));

	public NetherPortalLink {
		netherPortal = netherPortal.immutable();
		overworldPortal = overworldPortal.immutable();
		anchors = anchors.stream().map(BlockPos::immutable).collect(java.util.stream.Collectors.toUnmodifiableSet());
		overworldFrame = overworldFrame.stream()
				.map(BlockPos::immutable)
				.collect(java.util.stream.Collectors.toUnmodifiableSet());
	}
}
