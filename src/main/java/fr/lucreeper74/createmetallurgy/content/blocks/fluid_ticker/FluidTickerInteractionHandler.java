package fr.lucreeper74.createmetallurgy.content.blocks.fluid_ticker;

import com.simibubi.create.Create;
import com.simibubi.create.content.contraptions.actors.seat.SeatEntity;
import com.simibubi.create.content.logistics.stockTicker.StockTickerInteractionHandler;
import com.simibubi.create.foundation.utility.CreateLang;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;

@EventBusSubscriber
public class FluidTickerInteractionHandler {

    @SubscribeEvent
    public static void interactWithFluidTicker(PlayerInteractEvent.EntityInteractSpecific event) {
        Entity entity = event.getTarget();
        Player player = event.getEntity();
        if (player.isSpectator())
            return;

        Level level = event.getLevel();
        BlockPos targetPos = StockTickerInteractionHandler.getStockTickerPosition(entity);
        if (targetPos == null)
            return;

        BlockPos keeperPos = entity.getVehicle() instanceof SeatEntity seat ? seat.blockPosition() : null;
        if (keeperPos == null)
            return;

        if (interactWith(player, level, targetPos, keeperPos)) {
            event.setCancellationResult(InteractionResult.SUCCESS);
            event.setCanceled(true);
        }
    }

    public static boolean interactWith(Player player, Level level, BlockPos targetPos, BlockPos keeperPos) {
        ItemStack mainHandItem = player.getMainHandItem();

        if (level.isClientSide())
            return true;
        if (!(level.getBlockEntity(targetPos) instanceof FluidTickerBlockEntity ftbe))
            return false;
        if (keeperPos == null)
            return false;

        if (!ftbe.behaviour.mayInteract(player)) {
            player.displayClientMessage(CreateLang.translate("stock_keeper.locked")
                    .style(ChatFormatting.RED)
                    .component(), true);
            return true;
        }

        if (player instanceof ServerPlayer sp) {
            boolean showLockOption =
                    ftbe.behaviour.mayAdministrate(player) && Create.LOGISTICS.isLockable(ftbe.behaviour.freqId);
            boolean isCurrentlyLocked = Create.LOGISTICS.isLocked(ftbe.behaviour.freqId);

            sp.openMenu(ftbe.new RequestMenuProvider(), buf -> {
                buf.writeBoolean(showLockOption);
                buf.writeBoolean(isCurrentlyLocked);
                buf.writeBlockPos(keeperPos); // Warn: Same order for read in FluidKeeperRequestMenu
                buf.writeBlockPos(targetPos);
            });
            ftbe.getRecentSummary()
                    .divideAndSendTo(sp, targetPos);
        }

        return true;
    }
}
