package fr.lucreeper74.createmetallurgy.content.blocks.fluid_ticker;

import com.simibubi.create.content.contraptions.actors.seat.SeatEntity;
import com.simibubi.create.content.logistics.BigItemStack;
import com.simibubi.create.content.logistics.packager.InventorySummary;
import com.simibubi.create.content.logistics.stockTicker.StockTickerBlockEntity;
import fr.lucreeper74.createmetallurgy.registries.CMBlockEntityTypes;
import fr.lucreeper74.createmetallurgy.registries.CMDataComponents;
import net.createmod.catnip.data.Iterate;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

import java.util.List;
import java.util.Map;
import java.util.UUID;

public class FluidTickerBlockEntity extends StockTickerBlockEntity implements ShowsFluidNetwork {
    public FluidTickerBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    protected void clearClientSnapshot() {
        lastClientsideStockSnapshot = null;
    }

    protected void setTicksSinceLastUpdate(int ticks) {
        ticksSinceLastUpdate = ticks;
    }

    protected List<ItemStack> getCategories() {
        return categories;
    }

    protected Map<UUID, List<Integer>> getHiddenCategoriesByPlayer() {
        return hiddenCategoriesByPlayer;
    }

    protected int getActiveLinks() {
        return activeLinks;
    }

    protected String getPreviouslyUsedAddress() {
        return previouslyUsedAddress;
    }

    @Override
    public InventorySummary getRecentSummary() {
        return filteredContent(super.getRecentSummary());
    }

    @Override
    public InventorySummary getAccurateSummary() {
        return filteredContent(super.getAccurateSummary());
    }

    private static InventorySummary filteredContent(InventorySummary original) {
        InventorySummary filtered = new InventorySummary();
        filtered.contributingLinks = original.contributingLinks;
        for (BigItemStack entry : original.getStacks())
            if (Boolean.TRUE.equals(entry.stack.get(CMDataComponents.EMITTED_FROM_FLUIDLINK))) // entry.stack.is(CMTags.CMItemTags.SEND_TO_FLUID_NETWORK.tag)
                filtered.add(entry.stack, entry.count);
        return filtered;
    }

    @Override
    public boolean isKeeperPresent() {
        for (int yOffset : Iterate.zeroAndOne) {
            for (Direction side : Iterate.horizontalDirections) {
                BlockPos seatPos = worldPosition.below(yOffset)
                        .relative(side);
                for (SeatEntity seatEntity : level.getEntitiesOfClass(SeatEntity.class, new AABB(seatPos)))
                    if (seatEntity.isVehicle())
                        return true;
                if (yOffset == 0 && CMBlockEntityTypes.BLAZE_METALLURGIST.is(level.getBlockEntity(seatPos)))
                    return true;
            }
        }
        return false;
    }

    public class RequestMenuProvider implements MenuProvider {
        @Override
        public AbstractContainerMenu createMenu(int pContainerId, Inventory pPlayerInventory, Player pPlayer) {
            return FluidKeeperRequestMenu.create(pContainerId, pPlayerInventory, FluidTickerBlockEntity.this);
        }

        @Override
        public Component getDisplayName() {
            return Component.empty();
        }
    }
}