package com.mealuet.create_originium_industry.gametest;

import com.simibubi.create.AllBlocks;
import com.simibubi.create.content.kinetics.motor.CreativeMotorBlockEntity;
import com.simibubi.create.foundation.blockEntity.behaviour.scrollValue.ScrollValueBehaviour;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;

import static net.minecraft.world.level.block.state.properties.BlockStateProperties.FACING;

/** External drives for survival builds. Connect after the last moving part is placed. */
final class MachineDrive {
    private MachineDrive() {}

    static void power(GameTestHelper helper, BlockPos pos, Direction facing, int rpm) {
        helper.setBlock(pos, AllBlocks.CREATIVE_MOTOR.getDefaultState().setValue(FACING, facing));
        CreativeMotorBlockEntity motor = helper.getBlockEntity(pos);
        motor.getBehaviour(ScrollValueBehaviour.TYPE).setValue(rpm);
    }
}
