package com.mealuet.create_originium_industry.network;

import com.mealuet.create_originium_industry.CreateOriginiumIndustry;
import com.mealuet.create_originium_industry.item.WatchlightItem;
import com.mealuet.create_originium_industry.item.WatchlightLoading;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** The client only requests an action. The server owns the inventory, aim, cooldown and projectile. */
public record WatchlightInputPayload(int slot, boolean offhand, boolean reload) implements CustomPacketPayload {
    public static final Type<WatchlightInputPayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(
            CreateOriginiumIndustry.MODID, "watchlight_input"));
    public static final StreamCodec<RegistryFriendlyByteBuf, WatchlightInputPayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, WatchlightInputPayload::slot, ByteBufCodecs.BOOL, WatchlightInputPayload::offhand,
            ByteBufCodecs.BOOL, WatchlightInputPayload::reload, WatchlightInputPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(WatchlightInputPayload packet, IPayloadContext context) {
        context.enqueueWork(() -> packet.apply(context.player()));
    }

    public void apply(Player player) {
        if (slot != player.getInventory().selected || player.containerMenu != player.inventoryMenu) return;
        var hand = offhand ? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND;
        if (reload) WatchlightLoading.request(player, hand);
        else WatchlightItem.fire(player, hand);
    }
}
