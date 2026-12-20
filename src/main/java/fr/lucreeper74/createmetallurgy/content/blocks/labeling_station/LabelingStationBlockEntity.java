package fr.lucreeper74.createmetallurgy.content.blocks.labeling_station;

import com.simibubi.create.AllDataComponents;
import com.simibubi.create.AllSoundEvents;
import com.simibubi.create.content.equipment.clipboard.ClipboardBlockEntity;
import com.simibubi.create.content.equipment.clipboard.ClipboardEntry;
import com.simibubi.create.content.logistics.BigItemStack;
import com.simibubi.create.content.logistics.packager.InventorySummary;
import com.simibubi.create.content.logistics.packagerLink.LogisticallyLinkedBehaviour;
import com.simibubi.create.content.logistics.packagerLink.LogisticsManager;
import com.simibubi.create.content.logistics.packagerLink.PackagerLinkBlock;
import com.simibubi.create.content.logistics.stockTicker.PackageOrderWithCrafts;
import com.simibubi.create.foundation.blockEntity.SmartBlockEntity;
import com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour;
import com.simibubi.create.foundation.item.ItemHelper;
import fr.lucreeper74.createmetallurgy.content.blocks.fluid_link.FluidLinkBlockEntity;
import fr.lucreeper74.createmetallurgy.content.blocks.fluid_link.FluidLogisticsManager;
import fr.lucreeper74.createmetallurgy.content.blocks.fluid_link.FluidOrder;
import fr.lucreeper74.createmetallurgy.content.entities.ladle.LadleItem;
import fr.lucreeper74.createmetallurgy.registries.CMBlockEntityTypes;
import fr.lucreeper74.createmetallurgy.registries.CMBlocks;
import fr.lucreeper74.createmetallurgy.registries.CMTags;
import net.createmod.catnip.data.Iterate;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.Clearable;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.common.util.Lazy;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.items.IItemHandler;

import javax.annotation.Nullable;
import java.util.*;

import static com.simibubi.create.content.logistics.packagerLink.LogisticsManager.broadcastPackageRequest;

public class LabelingStationBlockEntity extends SmartBlockEntity implements Clearable {
    public boolean redstonePowered;
    public ArrayList<String> addressesList;

    public LadleItemHandler ladleInv;
    public ItemStack heldBox;
    private final Lazy<IItemHandler> ladleProvider;

    public Map<Integer, List<FluidOrder>> queuedFluidOrders;
    public static final int RETRY_COOLDOWN = 20;
    public static final int MAX_PENDING_LADLES = 50;
    public int outOfStockTicks;
    public long lastSendSince;
    public int pendingLadles;

    public static final int CYCLE = 20;
    public int animationTicks;

    public LabelingStationBlockEntity(BlockEntityType<?> typeIn, BlockPos pos, BlockState state) {
        super(typeIn, pos, state);
        addressesList = new ArrayList<>();
        ladleInv = new LadleItemHandler(this);
        heldBox = ItemStack.EMPTY;
        ladleProvider = Lazy.of(() -> ladleInv);
        queuedFluidOrders = new LinkedHashMap<>();
    }

    public static void registerCapabilities(RegisterCapabilitiesEvent event) {
        event.registerBlockEntity(
                Capabilities.ItemHandler.BLOCK,
                CMBlockEntityTypes.LABELLING_STATION.get(),
                (be, side) -> {
                    Direction facing = be.getBlockState().getValue(LabelingStationBlock.FACING);
                    if (side != null && (side.equals(facing) || side.equals(facing.getOpposite())))
                        return be.ladleProvider.get();
                    return null;
                });
    }

    @Override
    public void addBehaviours(List<BlockEntityBehaviour> behaviours) {
    }

    @Override
    protected void read(CompoundTag compound, HolderLookup.Provider registries, boolean clientPacket) {
        super.read(compound, registries, clientPacket);
        animationTicks = compound.getInt("AnimationTicks");
        outOfStockTicks = compound.getInt("OutOfStockTicks");
        pendingLadles = compound.getInt("PendingLadles");
        heldBox = ItemStack.parseOptional(registries, compound.getCompound("HeldBox"));

        ListTag list = compound.getList("AddrsList", Tag.TAG_COMPOUND);
        if (!list.isEmpty()) {
            addressesList.clear();
            for (int i = 0; i < list.size(); i++) {
                CompoundTag item = list.getCompound(i);
                if (item.contains("Address", Tag.TAG_STRING))
                    addressesList.add(i, item.getString("Address"));
            }
        }
    }

    @Override
    protected void write(CompoundTag compound, HolderLookup.Provider registries, boolean clientPacket) {
        super.write(compound, registries, clientPacket);
        compound.putInt("AnimationTicks", animationTicks);
        compound.putInt("OutOfStockTicks", outOfStockTicks);
        compound.putInt("PendingLadles", pendingLadles);
        compound.put("HeldBox", heldBox.saveOptional(registries));

        ListTag list = new ListTag();
        for (String address : addressesList) {
            if (address != null) {
                CompoundTag addressTag = new CompoundTag();
                addressTag.putString("Address", address);
                list.add(addressTag);
            }
        }
        if (!list.isEmpty())
            compound.put("AddrsList", list);
    }

    public boolean isTooBusyFor(LogisticallyLinkedBehaviour.RequestType type) {
        return queuedFluidOrders.size() >= switch (type) {
            case PLAYER -> 50;
            case REDSTONE -> 20;
            case RESTOCK -> 10;
        };
    }

    @Override
    public void tick() {
        super.tick();

        if (level.isClientSide) {
            if (animationTicks == CYCLE - 1)
                AllSoundEvents.PACKAGER.playAt(level, worldPosition, 1, 1, true);
            if (animationTicks == 10)
                AllSoundEvents.STOCK_TICKER_TRADE.playAt(level, worldPosition, .6f, 1, true);
            if (animationTicks == 5)
                level.playLocalSound(worldPosition, SoundEvents.IRON_TRAPDOOR_CLOSE, SoundSource.BLOCKS, 0.25f, 0.75f,
                        true);
        }

        if (animationTicks > 0)
            animationTicks--;

        if (level.isClientSide())
            return;

        if (animationTicks == 0 && !heldBox.isEmpty() && !redstonePowered)
            tryLabelingCurrent();

        if (heldBox.isEmpty() && !queuedFluidOrders.isEmpty()) {
            if (outOfStockTicks > 0)
                outOfStockTicks--;

            if (outOfStockTicks <= 0 && getBlockState().getValue(LabelingStationBlock.LINKED)) {
                Map.Entry<Integer, List<FluidOrder>> current = queuedFluidOrders.entrySet().iterator().next();
                int needed = current.getValue().getFirst().remainingLadle - pendingLadles;
                // todo: fix stuck when ghost order (empty ones)
                if (needed > 0)
                    requestNextLadle();
                setChanged();
            }
        }
    }

    @Override
    public void lazyTick() {
        if (level.isClientSide())
            return;
        recheckIfLinksPresent();

        if (!redstonePowered)
            return;
        redstonePowered = getBlockState().getOptionalValue(LabelingStationBlock.POWERED)
                .orElse(false);
        setChanged();
        if (!redstoneModeActive())
            return;
        updateClipBoardAddresses();
    }

    public void recheckIfLinksPresent() {
        if (level.isClientSide())
            return;
        BlockState blockState = getBlockState();
        if (!blockState.hasProperty(LabelingStationBlock.LINKED))
            return;
        boolean shouldBeLinked = getLinkPos() != null;
        boolean isLinked = blockState.getValue(LabelingStationBlock.LINKED);
        if (shouldBeLinked == isLinked)
            return;
        level.setBlockAndUpdate(worldPosition, blockState.cycle(LabelingStationBlock.LINKED));
    }

    private BlockPos getLinkPos() {
        for (Direction d : Iterate.directions) {
            BlockState adjacentState = level.getBlockState(worldPosition.relative(d));
            if (!CMBlocks.FLUID_LINK.has(adjacentState))
                continue;
            if (PackagerLinkBlock.getConnectedDirection(adjacentState) != d)
                continue;
            return worldPosition.relative(d);
        }
        return null;
    }

    public FluidLinkBlockEntity getAttachedLink() {
        if (getLinkPos() == null || level == null)
            return null;

        return ((FluidLinkBlockEntity) level.getBlockEntity(getLinkPos()));
    }

    public void requestNextLadle() {
        if (pendingLadles >= MAX_PENDING_LADLES)
            return;

        FluidLinkBlockEntity link = getAttachedLink();
        UUID freqId = link.behaviour.freqId;
        ItemStack emptyLadle = findEmptyLadle(freqId);

        if (emptyLadle == null) {
            outOfStockTicks = RETRY_COOLDOWN; // start cooldown
            System.out.println("Out of Stock!");
            return;
        }

        // todo: awaitingSince gameTickStamp
        broadcastPackageRequest(freqId, LogisticallyLinkedBehaviour.RequestType.REDSTONE,
                PackageOrderWithCrafts.simple(List.of(new BigItemStack(emptyLadle, 1))),
                null, link.configuredAddress);
        lastSendSince = level.getGameTime();
        pendingLadles++;
        System.out.println("Send! Pending: " + pendingLadles);
        outOfStockTicks = 0; // making sure cooldown is disabled
    }

    private @Nullable ItemStack findEmptyLadle(UUID freqId) {
        if (level == null)
            return null;

        InventorySummary summary = LogisticsManager.getSummaryOfNetwork(freqId, true);
        for (BigItemStack big : summary.getStacks()) {
            ItemStack stack = big.stack;
            if (stack.is(CMTags.CMItemTags.LADLE.tag) && big.count > 0)
                return stack.copyWithCount(1);
        }
        return null;
    }

    public void activate() {
        redstonePowered = true;
        setChanged();

        if (!redstoneModeActive())
            return;

        updateClipBoardAddresses();
    }

    public boolean redstoneModeActive() {
        return !getBlockState().getOptionalValue(LabelingStationBlock.LINKED)
                .orElse(false);
    }

    protected boolean updateClipBoardAddresses() {
        addressesList.clear();
        boolean clipboardAttached = false;
        for (Direction side : Iterate.directions) {
            ArrayList<String> addresses = getClipBoardAddresses(side);
            if (addresses != null) {
                clipboardAttached = true;
                if (!addresses.isEmpty())
                    addressesList = addresses;
            }
        }
        return clipboardAttached;
    }

    protected ArrayList<String> getClipBoardAddresses(Direction side) {
        BlockEntity blockEntity = level.getBlockEntity(worldPosition.relative(side));
        if (!(blockEntity instanceof ClipboardBlockEntity cbe))
            return null;

        ArrayList<String> addresses = new ArrayList<>();
        List<List<ClipboardEntry>> pages = ClipboardEntry.readAll(cbe.components().get(AllDataComponents.CLIPBOARD_CONTENT));
        if (pages.isEmpty())
            return addresses;

        pages.forEach(page -> page.forEach(entry -> {
            String string = entry.text.getString();
            if (entry.checked)
                return;
            if (!string.startsWith("#") || string.length() == 1)
                return;
            String address = string.substring(1);
            if (address.isBlank())
                return;
            addresses.add(address.trim());
        }));
        if (!addresses.isEmpty())
            return addresses;
        return null;
    }

    public void tryLabelingCurrent() {
        if (heldBox.isEmpty() || animationTicks != 0)
            return;

        if (!getBlockState().getValue(LabelingStationBlock.LINKED)) {
            boolean clipboardAttached = updateClipBoardAddresses();
            if (clipboardAttached) {
                if (addressesList.isEmpty()) { // Blank clipboard -> Erase all addresses
                    LadleItem.clearAddress(heldBox);
                    LadleItem.clearRemainAddrs(heldBox);
                } else { // Filled clipboard -> Set the address list
                    ArrayList<String> addresses = addressesList;
                    LadleItem.addAddress(heldBox, addresses.removeFirst());
                    LadleItem.addRemainAddrs(heldBox, addresses);
                }
            } else { // When no clipboard attached -> Set the following address
                LadleItem.setNextAddrs(heldBox);
            }
        }

        animationTicks = 0;
        ladleInv.allowExtract();
    }

    public void boxArrived() {
        animationTicks = CYCLE;
        if (level == null || level.isClientSide())
            return;

        if (!getBlockState().getValue(LabelingStationBlock.LINKED))
            return;

        pendingLadles = Math.max(0, pendingLadles - 1);

        FluidLinkBlockEntity ladleStock = FluidLogisticsManager.pickLadleStockLink(getAttachedLink().behaviour.freqId);
        if (ladleStock == null || ladleStock.configuredAddress == null) {
            System.out.println("NO STOCK DETECTED!");
            return;
        }

        if (!queuedFluidOrders.isEmpty()) {
            // RequestId, Orders
            Map.Entry<Integer, List<FluidOrder>> current = queuedFluidOrders.entrySet().iterator().next();
            FluidOrder currentOrder = current.getValue().getFirst();

            // Label before remove empty orders
            int mb = Math.min(currentOrder.mbToAssign, LadleItem.getMaxCapacity());
            FluidStack fluidRequirement = currentOrder.fluid.copyWithAmount(mb);
            LadleItem.setFluidOrderData(heldBox, current.getKey(), fluidRequirement, currentOrder.sourceLink);
            LadleItem.addAddress(heldBox, currentOrder.fillingAddress);
            LadleItem.addRemainAddrs(heldBox, List.of(currentOrder.finalDestination, ladleStock.configuredAddress));

            currentOrder.mbToAssign -= mb;
            currentOrder.remainingLadle--;
            if (currentOrder.remainingLadle <= 0 || currentOrder.mbToAssign <= 0) {
                current.getValue().removeFirst();
                if (current.getValue().isEmpty())
                    queuedFluidOrders.remove(current.getKey());
            }

            System.out.println("Received! Pending: " + pendingLadles);
            notifyUpdate();
        } else
            LadleItem.addAddress(heldBox, ladleStock.configuredAddress);

        setChanged();
        notifyUpdate();
    }

    public float getLadleOffset(float partialTicks) {
        float tickCycle = animationTicks - partialTicks;
        float progress = Mth.clamp(tickCycle / (CYCLE - 5) * 2 - 1, -1, 1);
        progress = 1 - progress * progress;
        return progress * progress;
    }

    public ItemStack getRenderedBox() {
        return animationTicks >= (CYCLE / 1.2f) ? ItemStack.EMPTY : heldBox;
    }

    @Override
    public void invalidate() {
        super.invalidate();
        ladleProvider.invalidate();
    }

    @Override
    public void destroy() {
        super.destroy();
        ItemHelper.dropContents(level, worldPosition, ladleInv);
    }

    @Override
    public void clearContent() {
        ladleInv.clearContent();
        queuedFluidOrders.clear();
        pendingLadles = 0;
        lastSendSince = 0;
    }
}