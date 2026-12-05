package fr.lucreeper74.createmetallurgy.content.blocks.fluid_link;

import com.simibubi.create.content.contraptions.actors.psi.PortableFluidInterfaceBlockEntity;
import com.simibubi.create.content.logistics.BigItemStack;
import com.simibubi.create.content.logistics.packager.IdentifiedInventory;
import com.simibubi.create.content.logistics.packager.InventorySummary;
import com.simibubi.create.content.logistics.packager.PackagerBlockEntity;
import com.simibubi.create.content.logistics.packager.PackagingRequest;
import com.simibubi.create.content.logistics.packagerLink.LogisticallyLinkedBehaviour;
import com.simibubi.create.content.logistics.packagerLink.PackagerLinkBlockEntity;
import com.simibubi.create.content.logistics.stockTicker.PackageOrderWithCrafts;
import com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour;
import com.simibubi.create.foundation.blockEntity.behaviour.inventory.CapManipulationBehaviourBase;
import com.simibubi.create.foundation.blockEntity.behaviour.inventory.TankManipulationBehaviour;
import fr.lucreeper74.createmetallurgy.content.items.FluidTokenItem;
import fr.lucreeper74.createmetallurgy.registries.CMDataComponents;
import fr.lucreeper74.createmetallurgy.registries.CMTags;
import net.createmod.catnip.data.Pair;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import org.apache.commons.lang3.mutable.MutableBoolean;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

public class FluidLinkBlockEntity extends PackagerLinkBlockEntity {

    public TankManipulationBehaviour linkedTank;

    public FluidLinkBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    @Override
    public void addBehaviours(List<BlockEntityBehaviour> behaviours) {
        behaviours.add(linkedTank = new TankManipulationBehaviour(this, CapManipulationBehaviourBase.InterfaceProvider.oppositeOfBlockFacing())
                .withFilter(this::fluidTargetValid));
        super.addBehaviours(behaviours);
    }

    private boolean fluidTargetValid(@Nullable BlockEntity target) {
        return !(target instanceof PortableFluidInterfaceBlockEntity);
    }


    private boolean isTargetingSameTank() {
        if (!linkedTank.hasInventory())
            return false;
        for (LogisticallyLinkedBehaviour other : LogisticallyLinkedBehaviour.getAllPresent(behaviour.freqId, false)) {
            if (other == behaviour)
                continue;
            if (!(other.blockEntity instanceof FluidLinkBlockEntity fluidLink))
                continue;
            if (!fluidLink.linkedTank.hasInventory())
                continue;
            boolean sameTank = fluidLink.linkedTank.getInventory() == linkedTank.getInventory();
            if (sameTank && fluidLink.getBlockPos().compareTo(getBlockPos()) < 0)
                return true;
        }
        return false;
    }

    @Override
    public InventorySummary fetchSummaryFromPackager(@Nullable IdentifiedInventory ignoredHandler) {
        if (isTargetingSameTank())
            return InventorySummary.EMPTY;

        List<BigItemStack> stacks = new ArrayList<>(getAvailableFluids());

        PackagerBlockEntity packager = getPackager();
        if (packager != null)
            stacks.addAll(packager.getAvailableItems().getStacks());

        InventorySummary summary = new InventorySummary();
        stacks.forEach(bigStack -> {
            if (bigStack.stack.is(CMTags.CMItemTags.SEND_TO_FLUID_NETWORK.tag)) {
                ItemStack copy = bigStack.stack.copy();
                copy.set(CMDataComponents.EMITTED_FROM_FLUIDLINK, true);
                summary.add(copy, bigStack.count);
            } else {
                summary.add(bigStack.stack, bigStack.count);
            }
        });

        return summary;
    }

    public List<BigItemStack> getAvailableFluids() {
        if (!linkedTank.hasInventory())
            return List.of();

        IFluidHandler handler = linkedTank.getInventory();
        List<BigItemStack> fluids = new ArrayList<>();
        for (int i = 0; i < handler.getTanks(); i++) {
            FluidStack fluid = handler.getFluidInTank(i);
            if (fluid.isEmpty())
                continue;

            fluids.add(new BigItemStack(FluidTokenItem.of(fluid), fluid.getAmount()));
        }
        return fluids;
    }

    @Override
    public Pair<PackagerBlockEntity, PackagingRequest> processRequest(ItemStack stack, int amount, String address, int linkIndex, MutableBoolean finalLink, int orderId, @Nullable PackageOrderWithCrafts context, @Nullable IdentifiedInventory ignoredHandler) {
        if (Boolean.TRUE.equals(stack.get(CMDataComponents.EMITTED_FROM_FLUIDLINK)))
            stack.remove(CMDataComponents.EMITTED_FROM_FLUIDLINK);
        return super.processRequest(stack, amount, address, linkIndex, finalLink, orderId, context, ignoredHandler);
    }
}
