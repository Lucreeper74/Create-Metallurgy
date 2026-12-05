package fr.lucreeper74.createmetallurgy.content.items;

import fr.lucreeper74.createmetallurgy.registries.CMDataComponents;
import fr.lucreeper74.createmetallurgy.registries.CMItems;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.SimpleFluidContent;

public class FluidTokenItem extends Item {
    public FluidTokenItem(Properties p) {
        super(p);
    }

    public static ItemStack of(FluidStack fluidStack) {
        ItemStack stack = new ItemStack(CMItems.FLUID_TOKEN.get());
        stack.set(CMDataComponents.FLUID_TOKEN_CONTENT, SimpleFluidContent.copyOf(fluidStack.copyWithAmount(1)));
        return stack;
    }

    public static FluidStack fluidOf(ItemStack stack) {
        SimpleFluidContent content = stack.get(CMDataComponents.FLUID_TOKEN_CONTENT);
        return content == null ? FluidStack.EMPTY : content.copy();
    }
}