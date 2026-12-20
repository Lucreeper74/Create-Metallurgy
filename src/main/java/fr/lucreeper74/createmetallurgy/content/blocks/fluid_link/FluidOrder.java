package fr.lucreeper74.createmetallurgy.content.blocks.fluid_link;

import fr.lucreeper74.createmetallurgy.content.entities.ladle.LadleItem;
import net.minecraft.core.BlockPos;
import net.neoforged.neoforge.fluids.FluidStack;

public class FluidOrder {
    public final FluidStack fluid;
    public final String fillingAddress;
    public final BlockPos sourceLink;
    public final String finalDestination;
    public final int ladleCount; // How many ladles needed to fulfill this order

    public int remainingLadle; // How many ladles that needs to be labeled
    public int mbToAssign;     // How many fluids pending for assignment

    public FluidOrder(FluidStack fluid, String fillingAddress, BlockPos sourceLink, String finalDestination) {
        this.fluid = fluid;
        this.fillingAddress = fillingAddress;
        this.finalDestination = finalDestination;
        this.sourceLink = sourceLink;
        this.ladleCount = (int) Math.ceil((double) fluid.getAmount() / LadleItem.getMaxCapacity());

        this.remainingLadle = ladleCount;
        this.mbToAssign = fluid.getAmount();
    }
}