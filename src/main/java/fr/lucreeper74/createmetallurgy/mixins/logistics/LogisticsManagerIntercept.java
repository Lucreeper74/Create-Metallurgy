package fr.lucreeper74.createmetallurgy.mixins.logistics;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.simibubi.create.content.logistics.BigItemStack;
import com.simibubi.create.content.logistics.packager.IdentifiedInventory;
import com.simibubi.create.content.logistics.packagerLink.LogisticallyLinkedBehaviour;
import com.simibubi.create.content.logistics.packagerLink.LogisticsManager;
import com.simibubi.create.content.logistics.stockTicker.PackageOrderWithCrafts;
import fr.lucreeper74.createmetallurgy.content.blocks.fluid_link.FluidLogisticsManager;
import fr.lucreeper74.createmetallurgy.content.blocks.fluid_link.FluidRequest;
import fr.lucreeper74.createmetallurgy.content.items.FluidTokenItem;
import fr.lucreeper74.createmetallurgy.registries.CMDataComponents;
import org.spongepowered.asm.mixin.Mixin;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Mixin(LogisticsManager.class)
public class LogisticsManagerIntercept {

    @WrapMethod(method = "broadcastPackageRequest")
    private static boolean cm$broadcast(UUID freqId, LogisticallyLinkedBehaviour.RequestType type, PackageOrderWithCrafts order,
                                        @Nullable IdentifiedInventory ignoredHandler, String address, Operation<Boolean> original) {

        // Handle fluid and items in a single request separately (should not happen normally)
        List<BigItemStack> fluids = new ArrayList<>();
        List<BigItemStack> items = new ArrayList<>();
        for (BigItemStack s : order.stacks()) {
            s.stack.remove(CMDataComponents.EMITTED_FROM_FLUIDLINK);
            (s.stack.getItem() instanceof FluidTokenItem ? fluids : items).add(s);
        }

        if (fluids.isEmpty())
            return original.call(freqId, type, order, ignoredHandler, address); // only items

        FluidRequest fluidOrder = FluidLogisticsManager.tryReserve(freqId, order, address, type, false);
        if (fluidOrder == null)
            return false;

        FluidLogisticsManager.sendToStation(freqId, fluidOrder);
        return true;
    }
}
