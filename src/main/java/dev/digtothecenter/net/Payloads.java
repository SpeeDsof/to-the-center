package dev.digtothecenter.net;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;

import dev.digtothecenter.DigToTheCenter;
import dev.digtothecenter.game.Actions;

public final class Payloads {
	public record Action(String action, int arg) implements CustomPacketPayload {
		public static final CustomPacketPayload.Type<Action> TYPE = new CustomPacketPayload.Type<>(DigToTheCenter.id("action"));
		public static final StreamCodec<RegistryFriendlyByteBuf, Action> CODEC = StreamCodec.composite(
				ByteBufCodecs.STRING_UTF8, Action::action, ByteBufCodecs.VAR_INT, Action::arg, Action::new);

		@Override
		public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
			return TYPE;
		}
	}

	public record OpenShop() implements CustomPacketPayload {
		public static final CustomPacketPayload.Type<OpenShop> TYPE = new CustomPacketPayload.Type<>(DigToTheCenter.id("open_shop"));
		public static final StreamCodec<RegistryFriendlyByteBuf, OpenShop> CODEC = StreamCodec.unit(new OpenShop());

		@Override
		public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
			return TYPE;
		}
	}

	public record Notice(Component text) implements CustomPacketPayload {
		public static final CustomPacketPayload.Type<Notice> TYPE = new CustomPacketPayload.Type<>(DigToTheCenter.id("notice"));
		public static final StreamCodec<RegistryFriendlyByteBuf, Notice> CODEC = StreamCodec.composite(
				ComponentSerialization.TRUSTED_STREAM_CODEC, Notice::text, Notice::new);

		@Override
		public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
			return TYPE;
		}
	}

	public record Victory(long earned, long blocks, int seconds, int relics) implements CustomPacketPayload {
		public static final CustomPacketPayload.Type<Victory> TYPE = new CustomPacketPayload.Type<>(DigToTheCenter.id("victory"));
		public static final StreamCodec<RegistryFriendlyByteBuf, Victory> CODEC = StreamCodec.composite(
				ByteBufCodecs.VAR_LONG, Victory::earned, ByteBufCodecs.VAR_LONG, Victory::blocks,
				ByteBufCodecs.VAR_INT, Victory::seconds, ByteBufCodecs.VAR_INT, Victory::relics, Victory::new);

		@Override
		public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
			return TYPE;
		}
	}

	public record OpenWheel() implements CustomPacketPayload {
		public static final CustomPacketPayload.Type<OpenWheel> TYPE = new CustomPacketPayload.Type<>(DigToTheCenter.id("open_wheel"));
		public static final StreamCodec<RegistryFriendlyByteBuf, OpenWheel> CODEC = StreamCodec.unit(new OpenWheel());

		@Override
		public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
			return TYPE;
		}
	}

	public record WheelResult(int sector, long bet, long win, int prize, int extra) implements CustomPacketPayload {
		public static final CustomPacketPayload.Type<WheelResult> TYPE = new CustomPacketPayload.Type<>(DigToTheCenter.id("wheel_result"));
		public static final StreamCodec<RegistryFriendlyByteBuf, WheelResult> CODEC = StreamCodec.composite(
				ByteBufCodecs.VAR_INT, WheelResult::sector, ByteBufCodecs.VAR_LONG, WheelResult::bet,
				ByteBufCodecs.VAR_LONG, WheelResult::win, ByteBufCodecs.VAR_INT, WheelResult::prize,
				ByteBufCodecs.VAR_INT, WheelResult::extra, WheelResult::new);

		@Override
		public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
			return TYPE;
		}
	}

	/** Исход «удвоить или потерять»; again — можно ли рискнуть ещё. */
	public record GambleResult(boolean won, long amount, boolean again) implements CustomPacketPayload {
		public static final CustomPacketPayload.Type<GambleResult> TYPE = new CustomPacketPayload.Type<>(DigToTheCenter.id("gamble_result"));
		public static final StreamCodec<RegistryFriendlyByteBuf, GambleResult> CODEC = StreamCodec.composite(
				ByteBufCodecs.BOOL, GambleResult::won, ByteBufCodecs.VAR_LONG, GambleResult::amount,
				ByteBufCodecs.BOOL, GambleResult::again, GambleResult::new);

		@Override
		public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
			return TYPE;
		}
	}

	/** Уведомление о находке, событии или задании. */
	public record Toast(Component title, Component text, int color) implements CustomPacketPayload {
		public static final CustomPacketPayload.Type<Toast> TYPE = new CustomPacketPayload.Type<>(DigToTheCenter.id("toast"));
		public static final StreamCodec<RegistryFriendlyByteBuf, Toast> CODEC = StreamCodec.composite(
				ComponentSerialization.TRUSTED_STREAM_CODEC, Toast::title, ComponentSerialization.TRUSTED_STREAM_CODEC, Toast::text,
				ByteBufCodecs.INT, Toast::color, Toast::new);

		@Override
		public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
			return TYPE;
		}
	}

	private Payloads() {
	}

	public static void register() {
		PayloadTypeRegistry.playC2S().register(Action.TYPE, Action.CODEC);
		PayloadTypeRegistry.playS2C().register(OpenShop.TYPE, OpenShop.CODEC);
		PayloadTypeRegistry.playS2C().register(Notice.TYPE, Notice.CODEC);
		PayloadTypeRegistry.playS2C().register(Victory.TYPE, Victory.CODEC);
		PayloadTypeRegistry.playS2C().register(OpenWheel.TYPE, OpenWheel.CODEC);
		PayloadTypeRegistry.playS2C().register(WheelResult.TYPE, WheelResult.CODEC);
		PayloadTypeRegistry.playS2C().register(GambleResult.TYPE, GambleResult.CODEC);
		PayloadTypeRegistry.playS2C().register(Toast.TYPE, Toast.CODEC);
		ServerPlayNetworking.registerGlobalReceiver(Action.TYPE,
				(payload, context) -> Actions.handle(context.player(), payload.action(), payload.arg()));
	}
}
