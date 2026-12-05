package fr.lucreeper74.createmetallurgy.content.blocks.fluid_ticker;

import com.simibubi.create.content.logistics.stockTicker.StockKeeperRequestMenu;
import com.simibubi.create.content.logistics.stockTicker.StockTickerBlockEntity;
import com.simibubi.create.foundation.gui.menu.MenuBase;
import fr.lucreeper74.createmetallurgy.registries.CMMenuTypes;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.ItemStack;

import java.util.List;

public class FluidKeeperRequestMenu extends MenuBase<FluidTickerBlockEntity> {

	boolean isAdmin;
	boolean isLocked;
	BlockPos keeperPos;

	public Object screenReference;

	public FluidKeeperRequestMenu(MenuType<?> type, int id, Inventory inv, RegistryFriendlyByteBuf extraData) {
		super(type, id, inv, extraData);
	}

	public FluidKeeperRequestMenu(MenuType<?> type, int id, Inventory inv, FluidTickerBlockEntity contentHolder) {
		super(type, id, inv, contentHolder);
	}

	public static AbstractContainerMenu create(int pContainerId, Inventory pPlayerInventory,
		StockTickerBlockEntity stockTickerBlockEntity) {
		return new StockKeeperRequestMenu(CMMenuTypes.FLUID_KEEPER_REQUEST.get(), pContainerId, pPlayerInventory,
			stockTickerBlockEntity);
	}

	@Override
	protected FluidTickerBlockEntity createOnClient(RegistryFriendlyByteBuf extraData) {
		isAdmin = extraData.readBoolean();
		isLocked = extraData.readBoolean();
		keeperPos = extraData.readBlockPos(); // Warn: Same order for write in FluidTickerInteractionHandler

		if (Minecraft.getInstance().level
			.getBlockEntity(extraData.readBlockPos()) instanceof FluidTickerBlockEntity ftbe)
			return ftbe;
		return null;
	}

	@Override
	protected void initAndReadInventory(FluidTickerBlockEntity contentHolder) {}

	@Override
	public void initializeContents(int pStateId, List<ItemStack> pItems, ItemStack pCarried) {}

	@Override
	protected void addSlots() {
		addPlayerSlots(-1000, 0);
	}

	@Override
	protected void saveData(FluidTickerBlockEntity contentHolder) {}

	@Override
	public ItemStack quickMoveStack(Player pPlayer, int pIndex) {
		return ItemStack.EMPTY;
	}

}
