package com.mealuet.create_originium_industry.network;

import com.mealuet.create_originium_industry.CreateOriginiumIndustry;
import com.mealuet.create_originium_industry.client.WatchlightRenderer;
import com.mealuet.create_originium_industry.item.WatchlightCylinder;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.handling.IPayloadContext;

import java.util.UUID;

/** Observer hands cannot see a shooter's inventory or an aborted projectile spawn. */
public record WatchlightCyclePayload(int id, UUID uuid, boolean offhand, boolean firing,
                                     int elapsed, WatchlightCylinder cylinder) implements CustomPacketPayload {
    public static final Type<WatchlightCyclePayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(
            CreateOriginiumIndustry.MODID, "watchlight_cycle"));
    public static final StreamCodec<RegistryFriendlyByteBuf, WatchlightCyclePayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, WatchlightCyclePayload::id, UUIDUtil.STREAM_CODEC, WatchlightCyclePayload::uuid,
            ByteBufCodecs.BOOL, WatchlightCyclePayload::offhand, ByteBufCodecs.BOOL, WatchlightCyclePayload::firing,
            ByteBufCodecs.VAR_INT, WatchlightCyclePayload::elapsed,
            WatchlightCylinder.STREAM_CODEC, WatchlightCyclePayload::cylinder, WatchlightCyclePayload::new);

    public static void shot(Player player, InteractionHand hand, WatchlightCylinder cylinder) {
        new WatchlightCyclePayload(player.getId(), player.getUUID(), hand == InteractionHand.OFF_HAND,
                true, 0, cylinder).broadcast(player);
    }

    public static WatchlightCyclePayload loading(Player player, InteractionHand hand, int total, int elapsed) {
        return new WatchlightCyclePayload(player.getId(), player.getUUID(), hand == InteractionHand.OFF_HAND,
                false, elapsed, new WatchlightCylinder(total, 0));
    }

    public void broadcast(Player player) {
        PacketDistributor.sendToPlayersTrackingEntityAndSelf(player, this);
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(WatchlightCyclePayload packet, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (context.player().level().getEntity(packet.id) instanceof Player player
                    && player.getUUID().equals(packet.uuid)) {
                WatchlightRenderer.signal(player, packet);
            }
        });
    }
}
