package com.mealuet.create_originium_industry.item;

import com.mealuet.create_originium_industry.core.oridust.DustLevel;
import com.mealuet.create_originium_industry.core.oridust.OriginiumDustManager;
import com.mealuet.create_originium_industry.core.oridust.PlayerExposure;
import com.mealuet.create_originium_industry.compat.WorldSpace;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;

import java.util.List;

/**
 * Debug tool for originium dust and player exposure inspection.
 * <ul>
 *   <li>Right-click air: shows player exposure info and current chunk dust</li>
 *   <li>Shift + Right-click block: shows that block's chunk dust info</li>
 * </ul>
 * Only performs logic on the server side.
 */
public class OriginiumDebugWandItem extends Item {

    public OriginiumDebugWandItem(Properties properties) {
        super(properties.stacksTo(1));
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        if (level.isClientSide) return InteractionResultHolder.success(player.getItemInHand(hand));
        if (!(player instanceof ServerPlayer serverPlayer)) {
            return InteractionResultHolder.pass(player.getItemInHand(hand));
        }

        ToolImpacts.scan(serverPlayer.serverLevel(), player.getEyePosition().add(player.getLookAngle().scale(1.35)));
        // Right-click air: show player exposure info
        ChunkPos chunkPos = WorldSpace.toDustChunk(serverPlayer);
        int dust = OriginiumDustManager.getDust(serverPlayer.serverLevel(), chunkPos);
        DustLevel dustLevel = DustLevel.fromDust(dust);

        int exposure = PlayerExposure.getExposure(serverPlayer);
        int infection = PlayerExposure.getInfection(serverPlayer);

        serverPlayer.sendSystemMessage(Component.translatable(
                "item.create_originium_industry.originium_debug_wand.player_info",
                exposure, infection, dust
        ).append(" ").append(Component.translatable(dustLevel.getLangKey())));
        serverPlayer.sendSystemMessage(Component.translatable(
                "item.create_originium_industry.originium_debug_wand.infection_stage",
                Component.translatable(PlayerExposure.getStage(serverPlayer).getLangKey())
        ));

        return InteractionResultHolder.success(player.getItemInHand(hand));
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Level level = context.getLevel();
        Player player = context.getPlayer();

        if (level.isClientSide && player != null && player.isShiftKeyDown()) return InteractionResult.SUCCESS;
        if (!(player instanceof ServerPlayer serverPlayer)) {
            return InteractionResult.PASS;
        }

        if (player.isShiftKeyDown()) {
            ToolImpacts.scan(serverPlayer.serverLevel(), context.getClickLocation());
            // Shift + Right-click block: show block's chunk dust info
            ChunkPos chunkPos = WorldSpace.toDustChunk(level, context.getClickedPos());
            int dust = OriginiumDustManager.getDust(serverPlayer.serverLevel(), chunkPos);
            DustLevel dustLevel = DustLevel.fromDust(dust);

            serverPlayer.sendSystemMessage(Component.translatable(
                    "item.create_originium_industry.originium_debug_wand.chunk_info",
                    String.valueOf(chunkPos.x), String.valueOf(chunkPos.z), dust
            ).append(" ").append(Component.translatable(dustLevel.getLangKey())));

            return InteractionResult.SUCCESS;
        }

        return InteractionResult.PASS;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltipComponents, TooltipFlag tooltipFlag) {
        super.appendHoverText(stack, context, tooltipComponents, tooltipFlag);
        tooltipComponents.add(Component.translatable("item.create_originium_industry.originium_debug_wand.tooltip"));
        tooltipComponents.add(Component.translatable("item.create_originium_industry.originium_debug_wand.tooltip2"));
    }
}
