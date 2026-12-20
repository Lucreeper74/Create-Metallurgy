package fr.lucreeper74.createmetallurgy.mixins;

import com.simibubi.create.content.logistics.packager.PackagerBlock;
import com.simibubi.create.content.logistics.packager.PackagerBlockEntity;
import fr.lucreeper74.createmetallurgy.content.entities.ladle.LadleItem;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemHandlerHelper;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(PackagerBlockEntity.class)
public class PackagerBlockEntityMixin {
    @Shadow public int animationTicks;
    @Shadow public boolean animationInward;
    @Shadow public ItemStack previouslyUnwrapped;

    @Inject(method = "unwrapBox", at = @At("HEAD"), cancellable = true)
    private void cm$unwrapLadle(ItemStack box, boolean simulate, CallbackInfoReturnable<Boolean> cir) {
        if (!(box.getItem() instanceof LadleItem))
            return; // for normal items, default behavior

        PackagerBlockEntity self = (PackagerBlockEntity) (Object) this;
        Level level = self.getLevel();
        if (level == null || animationTicks > 0) {
            cir.setReturnValue(false);
            return;
        }

        Direction facing = self.getBlockState()
                .getOptionalValue(PackagerBlock.FACING).orElse(Direction.UP);
        BlockPos target = self.getBlockPos().relative(facing.getOpposite());

        IItemHandler handler = level.getCapability(Capabilities.ItemHandler.BLOCK, target, facing);
        if (handler == null) {
            cir.setReturnValue(false);
            return;
        }

        ItemStack cleaned = box.copyWithCount(1);
        LadleItem.clearAllData(cleaned);

        ItemStack remainder = ItemHandlerHelper.insertItem(handler, cleaned, simulate);
        if (!remainder.isEmpty()) {
            cir.setReturnValue(false);
            return;
        }

        if (!simulate) {
            previouslyUnwrapped = box;
            animationInward = true;
            animationTicks = PackagerBlockEntity.CYCLE;
            self.notifyUpdate();
        }
        cir.setReturnValue(true);
    }
}