package fr.lucreeper74.createmetallurgy.content.blocks.blaze_metallurgist;

import com.simibubi.create.content.processing.burner.BlazeBurnerBlock;
import com.simibubi.create.foundation.blockEntity.SmartBlockEntity;
import com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour;
import fr.lucreeper74.createmetallurgy.content.blocks.fluid_ticker.FluidTickerBlockEntity;
import fr.lucreeper74.createmetallurgy.registries.CMBlocks;
import net.createmod.catnip.animation.LerpedFloat;
import net.createmod.catnip.data.Iterate;
import net.createmod.catnip.math.AngleHelper;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import org.jetbrains.annotations.Nullable;

import java.util.List;

public class BlazeMetallurgistBlockEntity extends SmartBlockEntity {

    public boolean fluidKeeper;

    public final LerpedFloat headAngle = LerpedFloat.angular();
    public final LerpedFloat headAnimation = LerpedFloat.linear();

    public BlazeMetallurgistBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
        headAngle.startWithValue((AngleHelper.horizontalAngle(
                state.getOptionalValue(BlazeMetallurgistBlock.FACING).orElse(Direction.SOUTH)) + 180) % 360);

        fluidKeeper = false;
    }

    @Override
    public void addBehaviours(List<BlockEntityBehaviour> behaviours) {
    }

    @Override
    public void tick() {
        super.tick();
        if (level.isClientSide)
            tickAnimation();
    }

    @Override
    public void lazyTick() {
        super.lazyTick();
        fluidKeeper = getFluidTicker(level, worldPosition) != null;
    }

    public BlazeBurnerBlock.HeatLevel getHeatLevelForRender() {
        BlazeBurnerBlock.HeatLevel heatLevel = BlazeBurnerBlock.getHeatLevelOf(getBlockState());
        if (!heatLevel.isAtLeast(BlazeBurnerBlock.HeatLevel.FADING) && fluidKeeper)
            return BlazeBurnerBlock.HeatLevel.FADING;
        return heatLevel;
    }

    @Nullable
    public static FluidTickerBlockEntity getFluidTicker(LevelAccessor level, BlockPos pos) {
        for (Direction direction : Iterate.horizontalDirections) {
            if (level instanceof Level l && !l.isLoaded(pos))
                return null;
            BlockState blockState = level.getBlockState(pos.relative(direction));
            if (!CMBlocks.FLUID_TICKER.has(blockState))
                continue;
            if (level.getBlockEntity(pos.relative(direction)) instanceof FluidTickerBlockEntity ftbe)
                return ftbe;
        }
        return null;
    }

    @OnlyIn(Dist.CLIENT)
    private void tickAnimation() {
        float target = 0;
        LocalPlayer player = Minecraft.getInstance().player;
        if (player != null && !player.isInvisible()) {
            double dx = player.getX() - (getBlockPos().getX() + 0.5);
            double dz = player.getZ() - (getBlockPos().getZ() + 0.5);
            target = AngleHelper.deg(-Mth.atan2(dz, dx)) - 90;
        }
        target = headAngle.getValue() + AngleHelper.getShortestAngleDiff(headAngle.getValue(), target);
        headAngle.chase(target, .25f, LerpedFloat.Chaser.exp(5));
        headAngle.tickChaser();
        headAnimation.chase(0, .25f, LerpedFloat.Chaser.exp(.25f));
        headAnimation.tickChaser();
    }
}