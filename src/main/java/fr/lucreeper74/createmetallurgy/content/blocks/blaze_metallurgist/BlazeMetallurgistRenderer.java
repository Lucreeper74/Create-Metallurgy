package fr.lucreeper74.createmetallurgy.content.blocks.blaze_metallurgist;

import com.mojang.blaze3d.vertex.PoseStack;
import com.simibubi.create.content.processing.burner.BlazeBurnerBlock;
import com.simibubi.create.content.processing.burner.BlazeBurnerRenderer;
import com.simibubi.create.foundation.blockEntity.renderer.SafeBlockEntityRenderer;
import fr.lucreeper74.createmetallurgy.registries.CMPartialModels;
import net.createmod.catnip.math.AngleHelper;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;

public class BlazeMetallurgistRenderer extends SafeBlockEntityRenderer<BlazeMetallurgistBlockEntity> {
    public BlazeMetallurgistRenderer(BlockEntityRendererProvider.Context context) {
    }

    @Override
    protected void renderSafe(BlazeMetallurgistBlockEntity be, float partialTicks, PoseStack ms,
                              MultiBufferSource buffer, int light, int overlay) {
        BlazeBurnerBlock.HeatLevel heat = be.getBlockState().getValue(BlazeMetallurgistBlock.HEAT_LEVEL);
        if (heat == BlazeBurnerBlock.HeatLevel.NONE)
            return;

        BlazeBurnerRenderer.renderShared(ms, null, buffer, be.getLevel(), be.getBlockState(), heat,
                be.headAnimation.getValue(partialTicks) * .175f,
                AngleHelper.rad(be.headAngle.getValue(partialTicks)),
                false, false, CMPartialModels.METALLURGIST_HAT, be.hashCode());
    }
}
