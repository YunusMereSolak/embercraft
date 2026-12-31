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
		PayloadTypeRegistry.playS2C().register(AegisParryPayload.TYPE, AegisParryPayload.STREAM_CODEC);
		PayloadTypeRegistry.playS2C().register(HearthstoneChannelPayload.TYPE, HearthstoneChannelPayload.STREAM_CODEC);
		PayloadTypeRegistry.playS2C().register(SalamanderShoulderPayload.TYPE, SalamanderShoulderPayload.STREAM_CODEC);
		PayloadTypeRegistry.playC2S().register(SkiffBoostPayload.TYPE, SkiffBoostPayload.STREAM_CODEC);
		ServerPlayNetworking.registerGlobalReceiver(SkiffBoostPayload.TYPE, (payload, context) ->
			context.server().execute(() -> {
				if (context.player().getVehicle() instanceof com.embercraft.entity.EmberSkiffEntity skiff
					&& skiff.getFirstPassenger() == context.player()) {
					skiff.triggerBoost();
				}
			})
		);
	}

	public static void sendAegisParry(ServerPlayer player, int heat) {
		if (ServerPlayNetworking.canSend(player, AegisParryPayload.TYPE)) {
			ServerPlayNetworking.send(player, new AegisParryPayload(heat));
		}
	}

	public static void sendHearthstoneChannel(ServerPlayer player, int ticks, int maxTicks) {
		if (ServerPlayNetworking.canSend(player, HearthstoneChannelPayload.TYPE)) {
			ServerPlayNetworking.send(player, new HearthstoneChannelPayload(ticks, maxTicks));
		}
	}

	public static void sendSalamanderShoulder(ServerLevel level, int playerId, boolean perched) {
		SalamanderShoulderPayload payload = new SalamanderShoulderPayload(playerId, perched);
		for (ServerPlayer player : level.players()) {
			if (ServerPlayNetworking.canSend(player, SalamanderShoulderPayload.TYPE)) {
				ServerPlayNetworking.send(player, payload);
			}
		}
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

	public record AegisParryPayload(int heat) implements CustomPacketPayload {
		public static final CustomPacketPayload.Type<AegisParryPayload> TYPE =
			new CustomPacketPayload.Type<>(EmbercraftMod.id("aegis_parry"));

		public static final StreamCodec<RegistryFriendlyByteBuf, AegisParryPayload> STREAM_CODEC =
			StreamCodec.composite(ByteBufCodecs.VAR_INT, AegisParryPayload::heat, AegisParryPayload::new);

		@Override
		public Type<? extends CustomPacketPayload> type() {
			return TYPE;
		}
	}

	public record HearthstoneChannelPayload(int ticks, int maxTicks) implements CustomPacketPayload {
		public static final CustomPacketPayload.Type<HearthstoneChannelPayload> TYPE =
			new CustomPacketPayload.Type<>(EmbercraftMod.id("hearthstone_channel"));

		public static final StreamCodec<RegistryFriendlyByteBuf, HearthstoneChannelPayload> STREAM_CODEC =
			StreamCodec.composite(
				ByteBufCodecs.VAR_INT, HearthstoneChannelPayload::ticks,
				ByteBufCodecs.VAR_INT, HearthstoneChannelPayload::maxTicks,
				HearthstoneChannelPayload::new
			);

		@Override
		public Type<? extends CustomPacketPayload> type() {
			return TYPE;
		}
	}

	public record SalamanderShoulderPayload(int playerId, boolean perched) implements CustomPacketPayload {
		public static final CustomPacketPayload.Type<SalamanderShoulderPayload> TYPE =
			new CustomPacketPayload.Type<>(EmbercraftMod.id("salamander_shoulder"));

		public static final StreamCodec<RegistryFriendlyByteBuf, SalamanderShoulderPayload> STREAM_CODEC =
			StreamCodec.composite(
				ByteBufCodecs.VAR_INT, SalamanderShoulderPayload::playerId,
				ByteBufCodecs.BOOL, SalamanderShoulderPayload::perched,
				SalamanderShoulderPayload::new
			);

		@Override
		public Type<? extends CustomPacketPayload> type() {
			return TYPE;
		}
	}

	public record SkiffBoostPayload() implements CustomPacketPayload {
		public static final CustomPacketPayload.Type<SkiffBoostPayload> TYPE =
			new CustomPacketPayload.Type<>(EmbercraftMod.id("skiff_boost"));

		public static final StreamCodec<RegistryFriendlyByteBuf, SkiffBoostPayload> STREAM_CODEC =
			StreamCodec.unit(new SkiffBoostPayload());

		@Override
		public Type<? extends CustomPacketPayload> type() {
			return TYPE;
		}
	}
}
