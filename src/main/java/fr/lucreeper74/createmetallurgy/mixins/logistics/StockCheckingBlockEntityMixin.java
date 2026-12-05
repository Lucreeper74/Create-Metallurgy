package fr.lucreeper74.createmetallurgy.mixins.logistics;

import com.simibubi.create.content.logistics.BigItemStack;
import com.simibubi.create.content.logistics.packager.InventorySummary;
import com.simibubi.create.content.logistics.stockTicker.StockCheckingBlockEntity;
import fr.lucreeper74.createmetallurgy.content.blocks.fluid_ticker.ShowsFluidNetwork;
import fr.lucreeper74.createmetallurgy.registries.CMDataComponents;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(StockCheckingBlockEntity.class)
public abstract class StockCheckingBlockEntityMixin {

    @Inject(method = "getRecentSummary", at = @At("RETURN"), cancellable = true)
    private void cm$hideRecent(CallbackInfoReturnable<InventorySummary> cir) {
        cir.setReturnValue(cm$filter(cir.getReturnValue()));
    }

    @Inject(method = "getAccurateSummary", at = @At("RETURN"), cancellable = true)
    private void cm$hideAccurate(CallbackInfoReturnable<InventorySummary> cir) {
        cir.setReturnValue(cm$filter(cir.getReturnValue()));
    }

    @Unique
    private InventorySummary cm$filter(InventorySummary original) {
        if (this instanceof ShowsFluidNetwork)
            return original;

        boolean anyHidden = false;
        for (BigItemStack entry : original.getStacks())
            if (Boolean.TRUE.equals(entry.stack.get(CMDataComponents.EMITTED_FROM_FLUIDLINK))) {
                anyHidden = true;
                break;
            }

        if (!anyHidden)
            return original;

        InventorySummary filtered = new InventorySummary();
        filtered.contributingLinks = original.contributingLinks;
        for (BigItemStack entry : original.getStacks())
            if (!Boolean.TRUE.equals(entry.stack.get(CMDataComponents.EMITTED_FROM_FLUIDLINK)))
                filtered.add(entry.stack, entry.count);
        return filtered;
    }
}