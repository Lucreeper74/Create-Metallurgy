package fr.lucreeper74.createmetallurgy.mixins;

import com.simibubi.create.content.logistics.packager.PackagerBlockEntity;
import fr.lucreeper74.createmetallurgy.content.entities.ladle.LadleItem;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(PackagerBlockEntity.class)
public class PackagerBlockEntityMixin {

    @Inject(method = "unwrapBox", at = @At("HEAD"), cancellable = true)
    private void createmetallurgy$noUnwrap(ItemStack box, boolean simulate, CallbackInfoReturnable<Boolean> cir) {
        if (box.getItem() instanceof LadleItem)
            cir.setReturnValue(false);
    }
}