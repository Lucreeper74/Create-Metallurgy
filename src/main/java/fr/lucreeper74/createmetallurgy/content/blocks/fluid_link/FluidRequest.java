package fr.lucreeper74.createmetallurgy.content.blocks.fluid_link;

import com.google.common.collect.Multimap;
import com.simibubi.create.content.logistics.packagerLink.LogisticallyLinkedBehaviour;
import net.neoforged.neoforge.fluids.FluidStack;

public record FluidRequest(int requestId,
                           String destination,
                           LogisticallyLinkedBehaviour.RequestType type,
                           Multimap<FluidLinkBlockEntity, FluidStack> fluids) {

    public boolean isEmpty() {
        return fluids.isEmpty();
    }
}