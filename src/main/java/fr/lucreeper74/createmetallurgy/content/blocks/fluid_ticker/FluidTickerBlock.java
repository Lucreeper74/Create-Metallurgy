package fr.lucreeper74.createmetallurgy.content.blocks.fluid_ticker;

import com.simibubi.create.content.logistics.stockTicker.StockTickerBlock;
import com.simibubi.create.content.logistics.stockTicker.StockTickerBlockEntity;
import dev.engine_room.flywheel.lib.model.baked.PartialModel;
import fr.lucreeper74.createmetallurgy.registries.CMBlockEntityTypes;
import fr.lucreeper74.createmetallurgy.registries.CMPartialModels;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;

public class FluidTickerBlock extends StockTickerBlock {

    public FluidTickerBlock(Properties pProperties) {
        super(pProperties);
    }


    // todo: make a interface to have getHat method for further use of metallurgist blaze
    @OnlyIn(Dist.CLIENT)
    public PartialModel getHat(LevelAccessor level, BlockPos pos, LivingEntity keeper) {
        return CMPartialModels.METALLURGIST_HAT;
    }

    @Override
    public BlockEntityType<? extends StockTickerBlockEntity> getBlockEntityType() {
        return CMBlockEntityTypes.FLUID_TICKER.get();
    }
}
