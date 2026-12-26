package com.mealuet.create_originium_industry.block;

import com.mealuet.create_originium_industry.core.oridust.ProcessAttachments;
import com.mealuet.create_originium_industry.index.COIBlockEntityTypes;
import net.minecraft.world.level.block.entity.BlockEntityType;

/**
 * Basin attachment that enables supercooling recipes, and a reactor cooling
 * attachment when placed on an originium power core. No GUI.
 */
public class CoolingChamberBlock extends ProcessAttachmentBlock<CoolingChamberBlockEntity> {

    public CoolingChamberBlock(Properties properties) {
        super(properties, ProcessAttachments::isCoolingSupport, CoolingChamberBlockEntity::sendStatusMessage);
    }

    @Override
    public Class<CoolingChamberBlockEntity> getBlockEntityClass() {
        return CoolingChamberBlockEntity.class;
    }

    @Override
    public BlockEntityType<? extends CoolingChamberBlockEntity> getBlockEntityType() {
        return COIBlockEntityTypes.COOLING_CHAMBER.get();
    }
}
