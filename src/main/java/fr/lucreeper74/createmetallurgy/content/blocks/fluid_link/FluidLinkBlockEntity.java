package fr.lucreeper74.createmetallurgy.content.blocks.fluid_link;

import com.simibubi.create.api.equipment.goggles.IHaveGoggleInformation;
import com.simibubi.create.api.packager.InventoryIdentifier;
import com.simibubi.create.content.contraptions.actors.psi.PortableFluidInterfaceBlockEntity;
import com.simibubi.create.content.logistics.BigItemStack;
import com.simibubi.create.content.logistics.packager.IdentifiedInventory;
import com.simibubi.create.content.logistics.packager.InventorySummary;
import com.simibubi.create.content.logistics.packager.PackagerBlockEntity;
import com.simibubi.create.content.logistics.packagerLink.LogisticallyLinkedBehaviour;
import com.simibubi.create.content.logistics.packagerLink.PackagerLinkBlockEntity;
import com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour;
import com.simibubi.create.foundation.blockEntity.behaviour.inventory.CapManipulationBehaviourBase;
import com.simibubi.create.foundation.blockEntity.behaviour.inventory.TankManipulationBehaviour;
import fr.lucreeper74.createmetallurgy.content.blocks.labeling_station.LabelingStationBlockEntity;
import fr.lucreeper74.createmetallurgy.content.items.FluidTokenItem;
import fr.lucreeper74.createmetallurgy.registries.CMDataComponents;
import fr.lucreeper74.createmetallurgy.registries.CMTags;
import fr.lucreeper74.createmetallurgy.utils.CMLang;
import net.createmod.catnip.data.Pair;
import net.createmod.catnip.math.BlockFace;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import org.jetbrains.annotations.Nullable;

import java.util.*;

public class FluidLinkBlockEntity extends PackagerLinkBlockEntity implements IHaveGoggleInformation {

    public static class Reservation {
        public final int orderId;
        public final FluidStack fluid;
        public final long createdAt;
        public int remaining;

        public Reservation(int orderId, FluidStack fluid, int remaining, long createdAt) {
            this.orderId = orderId;
            this.fluid = fluid.copyWithAmount(1);
            this.remaining = remaining;
            this.createdAt = createdAt;
        }
    }

    public final int RESERVATION_TIMEOUT = 20 * 30; // Todo: add config entry
    List<Reservation> reservations = new LinkedList<>();
    public boolean reservationsOutdated;

    public TankManipulationBehaviour linkedTank;
    public String configuredAddress;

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

    @Override
    protected void write(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
        super.write(tag, registries, clientPacket);
        if (configuredAddress != null)
            tag.putString("ConfiguredAddress", configuredAddress);

//        if (clientPacket)
//            return;
        ListTag list = new ListTag();
        reservations.forEach(r -> {
            CompoundTag t = new CompoundTag();
            t.putInt("OrderId", r.orderId);
            t.put("Fluid", r.fluid.saveOptional(registries));
            t.putInt("Amount", r.remaining);
            t.putLong("CreatedAt", r.createdAt);
            list.add(t);
        });
        tag.put("Reservations", list);
    }

    @Override
    protected void read(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
        super.read(tag, registries, clientPacket);
        configuredAddress = tag.getString("ConfiguredAddress");

//        if (clientPacket)
//            return;
        reservations.clear();
        for (Tag e : tag.getList("Reservations", Tag.TAG_COMPOUND)) {
            CompoundTag t = (CompoundTag) e;
            reservations.add(new Reservation(t.getInt("OrderId"), FluidStack.parseOptional(registries,
                    t.getCompound("Fluid")), t.getInt("Amount"), t.getLong("CreatedAt")));
        }
    }

    @Override
    public void lazyTick() {
        super.lazyTick();
        if (level.isClientSide())
            return;

        if (reservationsOutdated) {
            reservationsOutdated = false;
            notifyUpdate();
        }

        if (reservations.removeIf(r -> level.getGameTime() - r.createdAt > RESERVATION_TIMEOUT)) {
            setChanged();
            notifyUpdate();
        }
    }

    @Nullable
    public IdentifiedTank getIdentifiedTank() {
        IFluidHandler tank = linkedTank.getInventory();
        if (tank == null)
            return null;

        Direction toTank = FluidLinkBlock.getConnectedDirection(getBlockState()).getOpposite();
        BlockPos tankPos = getBlockPos().relative(toTank);
        BlockFace face = new BlockFace(tankPos, toTank.getOpposite());

        InventoryIdentifier identifier = InventoryIdentifier.get(getLevel(), face);
        if (identifier == null) // fallback
            identifier = new InventoryIdentifier.Single(face.getPos());

        return new IdentifiedTank(identifier, tank);
    }

    private boolean isTargetingSameTank() {
        if (!linkedTank.hasInventory())
            return false;

        IdentifiedTank targetTank = getIdentifiedTank();
        if (targetTank == null)
            return false;

        for (LogisticallyLinkedBehaviour other : LogisticallyLinkedBehaviour.getAllPresent(behaviour.freqId, false)) {
            if (!(other.blockEntity instanceof FluidLinkBlockEntity fl))
                continue;
            IdentifiedTank otherId = fl.getIdentifiedTank();
            if (otherId == null || !otherId.identifier().equals(targetTank.identifier()))
                continue;
            if (fl.getBlockPos().compareTo(getBlockPos()) < 0)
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
            } else
                summary.add(bigStack.stack, bigStack.count);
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
            int freeAmount = getFreeAmount(fluid);
            if (fluid.isEmpty() || freeAmount <= 0)
                continue;

            fluids.add(new BigItemStack(FluidTokenItem.of(fluid), freeAmount));
        }
        return fluids;
    }

    @Nullable
    public LabelingStationBlockEntity getLabelingStation() {
        BlockState blockState = getBlockState();
        if (behaviour.redstonePower == 15)
            return null;
        BlockPos source = worldPosition.relative(FluidLinkBlock.getConnectedDirection(blockState)
                .getOpposite());
        if (!(level.getBlockEntity(source) instanceof LabelingStationBlockEntity labelingStation))
            return null;
        return labelingStation;
    }

    public Pair<FluidLinkBlockEntity, FluidStack> processFluidRequest(ItemStack stack, int amount) {
        if (!linkedTank.hasInventory())
            return null;
        if (isTargetingSameTank())
            return null;
        ItemStack fluid = stack.copy();
        InventorySummary summary = new InventorySummary();
        summary.addAllBigItemStacks(getAvailableFluids());
        int availableCount = summary.getCountOf(fluid);
        if (availableCount == 0)
            return null;

        return Pair.of(this, FluidTokenItem.fluidOf(fluid).copyWithAmount(Math.min(amount, availableCount)));
    }

    public void addReservation(int orderId, FluidStack fluid, int amount) {
        reservations.add(new Reservation(orderId, fluid, amount, level.getGameTime()));
        setChanged();
        reservationsOutdated = true;
    }

    public void releaseReservation(int orderId) {
        if (reservations.removeIf(r -> r.orderId == orderId)) {
            setChanged();
            reservationsOutdated = true;
        }
    }

    public int getReserved(FluidStack fluid) {
        int sum = 0;
        for (Reservation r : reservations)
            if (FluidStack.isSameFluidSameComponents(r.fluid, fluid))
                sum += r.remaining;
        return sum;
    }

    public int consumeReservation(FluidStack fluid, int amount) {
        if (level == null || level.isClientSide() || amount <= 0)
            return 0;

        int left = amount;
        for (Iterator<Reservation> it = reservations.iterator(); it.hasNext() && left > 0; ) {
            Reservation r = it.next();
            if (!FluidStack.isSameFluidSameComponents(r.fluid, fluid))
                continue;

            int used = Math.min(r.remaining, left);
            r.remaining -= used;
            left -= used;

            if (r.remaining <= 0)
                it.remove();
        }

        int consumed = amount - left;
        if (consumed > 0) {
            setChanged();
            reservationsOutdated = true;
        }
        return consumed;
    }

    public int getTankReservation(FluidStack fluid) {
        IdentifiedTank targetIdentifier = getIdentifiedTank();
        if (targetIdentifier == null)
            return 0;

        int sum = 0;
        for (LogisticallyLinkedBehaviour other : LogisticallyLinkedBehaviour.getAllPresent(behaviour.freqId, false)) {
            if (!(other.blockEntity instanceof FluidLinkBlockEntity fl))
                continue;
            IdentifiedTank theirs = fl.getIdentifiedTank();
            if (theirs == null || !theirs.identifier().equals(targetIdentifier.identifier()))
                continue;
            sum += fl.getReserved(fluid);
        }
        return sum;
    }

    public int getFreeAmount(FluidStack fluid) {
        IdentifiedTank tank = getIdentifiedTank();
        if (tank == null) return 0;
        int content = 0;
        for (int i = 0; i < tank.handler().getTanks(); i++) {
            FluidStack f = tank.handler().getFluidInTank(i);
            if (FluidStack.isSameFluidSameComponents(f, fluid))
                content += f.getAmount();
        }
        return Math.max(0, content - getTankReservation(fluid));
    }

    @Override
    public boolean addToGoggleTooltip(List<Component> tooltip, boolean isPlayerSneaking) {
        if (configuredAddress == null || configuredAddress.isEmpty())
            return true;

        CMLang.translate("gui.goggles.fluidlink")
                .forGoggles(tooltip);

        CMLang.text("")
                .add(CMLang.translate("gui.goggles.fluidlink_address").style(ChatFormatting.DARK_GRAY))
                .space()
                .add(CMLang.text(configuredAddress).style(ChatFormatting.GOLD))
                .forGoggles(tooltip, 1);

        long now = level != null ? level.getGameTime() : 0;
        for (Reservation r : reservations) {
            long ticksLeft = Math.max(0, RESERVATION_TIMEOUT - (now - r.createdAt));
            String timeLeft = String.format("%.1fs", ticksLeft / 20f);

            CMLang.text("#" + r.orderId + " ")
                    .style(ChatFormatting.DARK_GRAY)
                    .add(CMLang.text(r.fluid.getHoverName().getString() + " ")
                            .style(ChatFormatting.AQUA))
                    .add(CMLang.number(r.remaining).add(CMLang.text("mb ")).style(ChatFormatting.GOLD))
                    .add(CMLang.text("(" + timeLeft + ")").style(ChatFormatting.GRAY))
                    .forGoggles(tooltip, 2);
        }

        return true;
    }
}
