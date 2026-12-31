package com.embercraft.network;

import com.embercraft.EmbercraftMod;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

public final class ModNetworking {
	private ModNetworking() {
	}

	public static void registerPayloads() {
		PayloadTypeRegistry.playS2C().register(CharmRescuePayload.TYPE, CharmRescuePayload.STREAM_CODEC);
		PayloadTypeRegistry.playS2C().register(PhoenixRebirthPayload.TYPE, PhoenixRebirthPayload.STREAM_CODEC);
	}

	public static void sendCharmRescue(ServerPlayer player, boolean eternal) {
		if (ServerPlayNetworking.canSend(player, CharmRescuePayload.TYPE)) {
			ServerPlayNetworking.send(player, new CharmRescuePayload(eternal));
		}
	}

	public static void sendPhoenixRebirthNearby(ServerLevel level, double x, double y, double z, int stage, double radius) {
		double rSq = radius * radius;
		PhoenixRebirthPayload payload = new PhoenixRebirthPayload(x, y, z, stage);
		for (ServerPlayer player : level.players()) {
			if (ServerPlayNetworking.canSend(player, PhoenixRebirthPayload.TYPE)
				&& player.distanceToSqr(x, y, z) <= rSq) {
				ServerPlayNetworking.send(player, payload);
			}
		}
	}

	public record CharmRescuePayload(boolean eternal) implements CustomPacketPayload {
		public static final CustomPacketPayload.Type<CharmRescuePayload> TYPE =
			new CustomPacketPayload.Type<>(EmbercraftMod.id("charm_rescue"));

		public static final StreamCodec<RegistryFriendlyByteBuf, CharmRescuePayload> STREAM_CODEC =
			StreamCodec.composite(
				ByteBufCodecs.BOOL,
				CharmRescuePayload::eternal,
				CharmRescuePayload::new
			);

		@Override
		public Type<? extends CustomPacketPayload> type() {
			return TYPE;
		}
	}

	public record PhoenixRebirthPayload(double x, double y, double z, int stage) implements CustomPacketPayload {
		public static final CustomPacketPayload.Type<PhoenixRebirthPayload> TYPE =
			new CustomPacketPayload.Type<>(EmbercraftMod.id("phoenix_rebirth"));

		public static final StreamCodec<RegistryFriendlyByteBuf, PhoenixRebirthPayload> STREAM_CODEC =
			StreamCodec.composite(
				ByteBufCodecs.DOUBLE,
				PhoenixRebirthPayload::x,
				ByteBufCodecs.DOUBLE,
				PhoenixRebirthPayload::y,
				ByteBufCodecs.DOUBLE,
				PhoenixRebirthPayload::z,
				ByteBufCodecs.VAR_INT,
				PhoenixRebirthPayload::stage,
				PhoenixRebirthPayload::new
			);

		@Override
		public Type<? extends CustomPacketPayload> type() {
			return TYPE;
		}
	}
}
