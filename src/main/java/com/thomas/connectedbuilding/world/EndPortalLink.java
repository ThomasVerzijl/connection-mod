package com.thomas.connectedbuilding.world;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.BlockPos;

import java.util.Set;

public record EndPortalLink(BlockPos portal, Set<BlockPos> frames) {
	public static final Codec<EndPortalLink> CODEC = RecordCodecBuilder.create(instance -> instance.group(
			BlockPos.CODEC.fieldOf("portal").forGetter(EndPortalLink::portal),
			BlockPos.CODEC.listOf().fieldOf("frames").forGetter(link -> link.frames().stream().toList())
	).apply(instance, (portal, frames) -> new EndPortalLink(portal, Set.copyOf(frames))));

	public EndPortalLink {
		portal = portal.immutable();
		frames = frames.stream().map(BlockPos::immutable)
				.collect(java.util.stream.Collectors.toUnmodifiableSet());
	}
}
