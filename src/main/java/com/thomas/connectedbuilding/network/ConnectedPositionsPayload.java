package com.thomas.connectedbuilding.network;

import com.thomas.connectedbuilding.ConnectedBuildingMod;
import io.netty.handler.codec.DecoderException;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

import java.util.ArrayList;
import java.util.List;

public record ConnectedPositionsPayload(
		Identifier dimension,
		boolean replace,
		boolean remove,
		List<BlockPos> positions
) implements CustomPacketPayload {
	private static final int MAX_POSITIONS = 512;

	public static final Type<ConnectedPositionsPayload> TYPE =
			new Type<>(ConnectedBuildingMod.id("connected_positions"));

	public static final StreamCodec<RegistryFriendlyByteBuf, ConnectedPositionsPayload> STREAM_CODEC =
			StreamCodec.of(ConnectedPositionsPayload::write, ConnectedPositionsPayload::read);

	public ConnectedPositionsPayload {
		positions = List.copyOf(positions);
	}

	private static void write(RegistryFriendlyByteBuf buffer, ConnectedPositionsPayload payload) {
		buffer.writeIdentifier(payload.dimension());
		buffer.writeBoolean(payload.replace());
		buffer.writeBoolean(payload.remove());
		buffer.writeVarInt(payload.positions().size());
		for (BlockPos pos : payload.positions()) {
			buffer.writeLong(pos.asLong());
		}
	}

	private static ConnectedPositionsPayload read(RegistryFriendlyByteBuf buffer) {
		Identifier dimension = buffer.readIdentifier();
		boolean replace = buffer.readBoolean();
		boolean remove = buffer.readBoolean();
		int count = buffer.readVarInt();
		if (count < 0 || count > MAX_POSITIONS) {
			throw new DecoderException("Invalid connected position count: " + count);
		}

		List<BlockPos> positions = new ArrayList<>(count);
		for (int index = 0; index < count; index++) {
			positions.add(BlockPos.of(buffer.readLong()));
		}
		return new ConnectedPositionsPayload(dimension, replace, remove, positions);
	}

	@Override
	public Type<? extends CustomPacketPayload> type() {
		return TYPE;
	}
}
