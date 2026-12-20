package fr.lucreeper74.createmetallurgy.content.entities.ladle;

import fr.lucreeper74.createmetallurgy.registries.CMDataComponents;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.templates.FluidHandlerItemStack;

public class LadleFluidHandler extends FluidHandlerItemStack {

    public LadleFluidHandler(ItemStack container) {
        super(CMDataComponents.LADLE_FLUID_CONTENT, container, LadleItem.getMaxCapacity());
    }

    @Override
    public int getTankCapacity(int tank) {
        return LadleItem.getCapacity(container);
    }

    @Override
    public boolean isFluidValid(int tank, FluidStack fluid) {
        return canFillFluidType(fluid);
    }

    @Override
    public boolean canFillFluidType(FluidStack fluid) {
        return LadleItem.acceptFluid(container, fluid);
    }

    @Override
    public int fill(FluidStack resource, FluidAction doFill) {
        boolean hasOrderData = container.has(CMDataComponents.LADLE_ORDER_DATA);
        if (hasOrderData && getFluid().getAmount() >= LadleItem.getCapacity(container))
            return 0;

        int filled = super.fill(resource, doFill);
        if (doFill == FluidAction.EXECUTE && hasOrderData) {
            FluidStack order = container.get(CMDataComponents.LADLE_ORDER_DATA).fluid();
            FluidStack contained = getFluid();

            if (order.getFluid() == contained.getFluid()
                    && order.getAmount() == contained.getAmount())
                LadleItem.setNextAddrs(container);
        }
        return filled;
    }

    @Override
    public FluidStack drain(int maxDrain, FluidAction action) {
        FluidStack drained = super.drain(maxDrain, action);
        if (action == FluidAction.EXECUTE
                && container.has(CMDataComponents.LADLE_ORDER_DATA)
                && getFluid().isEmpty())
            LadleItem.setNextAddrs(container);
        return drained;
    }
}