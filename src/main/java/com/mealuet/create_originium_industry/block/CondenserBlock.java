package com.mealuet.create_originium_industry.block;

import com.mealuet.create_originium_industry.index.COIBlockEntityTypes;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/** A roof fitting, with just one pipe socket on top. */
public final class CondenserBlock extends Block implements EntityBlock {
    private static final MapCodec<CondenserBlock> CODEC = simpleCodec(CondenserBlock::new);
    private static final VoxelShape SHAPE = Shapes.or(
            box(0, 0, 0, 16, 3, 16), box(1, 3, 1, 15, 12, 15), box(3, 12, 3, 13, 16, 13));

    public CondenserBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected MapCodec<CondenserBlock> codec() {
        return CODEC;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return COIBlockEntityTypes.CONDENSER.create(pos, state);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!level.isClientSide && level.getBlockEntity(pos) instanceof CondenserBlockEntity outlet) {
            var core = outlet.core();
            player.displayClientMessage(core == null
                    ? Component.translatable("message.create_originium_industry.condenser.mount")
                    : Component.translatable("message.create_originium_industry.condenser.amount", core.condensate(), outlet.getTankCapacity(0)), true);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }
}
