package com.mealuet.create_originium_industry.network;

import com.mealuet.create_originium_industry.CreateOriginiumIndustry;
import com.mealuet.create_originium_industry.client.WatchlightRenderer;
import com.mealuet.create_originium_industry.item.WatchlightCylinder;
import com.mealuet.create_originium_industry.item.RelicArt;
import org.jetbrains.annotations.Nullable;
import net.minecraft.network.RegistryFriendlyByteBuf;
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
                                     int elapsed, WatchlightCylinder cylinder, @Nullable RelicArt shotArt) implements CustomPacketPayload {
    public static final Type<WatchlightCyclePayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(
            CreateOriginiumIndustry.MODID, "watchlight_cycle"));
    public static final StreamCodec<RegistryFriendlyByteBuf, WatchlightCyclePayload> STREAM_CODEC =
            StreamCodec.ofMember(WatchlightCyclePayload::write, buf -> new WatchlightCyclePayload(
                    buf.readVarInt(), buf.readUUID(), buf.readBoolean(), buf.readBoolean(), buf.readVarInt(),
                    WatchlightCylinder.STREAM_CODEC.decode(buf), buf.readBoolean() ? buf.readEnum(RelicArt.class) : null));

    private void write(RegistryFriendlyByteBuf buf) {
        buf.writeVarInt(id);
        buf.writeUUID(uuid);
        buf.writeBoolean(offhand);
        buf.writeBoolean(firing);
        buf.writeVarInt(elapsed);
        WatchlightCylinder.STREAM_CODEC.encode(buf, cylinder);
        buf.writeBoolean(shotArt != null);
        if (shotArt != null) buf.writeEnum(shotArt);
    }

    public static void shot(Player player, InteractionHand hand, WatchlightCylinder cylinder) {
        shot(player, hand, cylinder, null);
    }

    public static void shot(Player player, InteractionHand hand, WatchlightCylinder cylinder, @Nullable RelicArt art) {
        new WatchlightCyclePayload(player.getId(), player.getUUID(), hand == InteractionHand.OFF_HAND,
                true, 0, cylinder, art).broadcast(player);
    }

    public static WatchlightCyclePayload loading(Player player, InteractionHand hand, int total, int elapsed) {
        return new WatchlightCyclePayload(player.getId(), player.getUUID(), hand == InteractionHand.OFF_HAND,
                false, elapsed, new WatchlightCylinder(total, 0), null);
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
