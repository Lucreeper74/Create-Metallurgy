package fr.lucreeper74.createmetallurgy.content.blocks.fluid_link;


import com.simibubi.create.api.packager.InventoryIdentifier;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import org.jetbrains.annotations.Nullable;

/**
 * A Fluid Tank, possibly with an associated InventoryIdentifier.
 */
public record IdentifiedTank(@Nullable InventoryIdentifier identifier, IFluidHandler handler) {
}