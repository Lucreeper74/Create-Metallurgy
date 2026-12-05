package fr.lucreeper74.createmetallurgy.content.blocks.fluid_link;

import com.mojang.serialization.MapCodec;
import com.simibubi.create.content.logistics.packagerLink.PackagerLinkBlock;
import com.simibubi.create.foundation.block.IBE;
import fr.lucreeper74.createmetallurgy.registries.CMBlockEntityTypes;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.FaceAttachedHorizontalDirectionalBlock;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;

public class FluidLinkBlock extends PackagerLinkBlock {
    public static final MapCodec<FluidLinkBlock> CODEC = simpleCodec(FluidLinkBlock::new);

    public static final BooleanProperty POWERED = BlockStateProperties.POWERED;

    public FluidLinkBlock(Properties properties) {
        super(properties);
        registerDefaultState(defaultBlockState().setValue(POWERED, false)
                .setValue(WATERLOGGED, false));
    }

    @Override
    public BlockEntityType<? extends FluidLinkBlockEntity> getBlockEntityType() {
        return CMBlockEntityTypes.FLUID_LINK.get();
    }

    @Override
    public void onRemove(BlockState pState, Level pLevel, BlockPos pPos, BlockState pNewState, boolean pMovedByPiston) {
        IBE.onRemove(pState, pLevel, pPos, pNewState);
    }

    @Override
    protected MapCodec<? extends FaceAttachedHorizontalDirectionalBlock> codec() {
        return CODEC;
    }
}
