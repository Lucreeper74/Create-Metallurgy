package fr.lucreeper74.createmetallurgy.content.blocks.fluid_link;

import com.google.common.collect.ArrayListMultimap;
import com.google.common.collect.Multimap;
import com.simibubi.create.api.packager.InventoryIdentifier;
import com.simibubi.create.content.logistics.BigItemStack;
import com.simibubi.create.content.logistics.packagerLink.LogisticallyLinkedBehaviour;
import com.simibubi.create.content.logistics.stockTicker.PackageOrderWithCrafts;
import fr.lucreeper74.createmetallurgy.content.blocks.labeling_station.LabelingStationBlockEntity;
import net.createmod.catnip.data.Pair;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.fluids.FluidStack;
import org.jetbrains.annotations.Nullable;

import java.util.*;


public class FluidLogisticsManager {

    private static Random r = new Random();

    public static LabelingStationBlockEntity getLabelingStation(UUID freqId, LogisticallyLinkedBehaviour.RequestType type) {
        List<LabelingStationBlockEntity> stations = LogisticallyLinkedBehaviour.getAllPresent(freqId, true).stream()
                .filter(b -> b.blockEntity instanceof FluidLinkBlockEntity fl
                        && fl.getLabelingStation() != null)
                .map(b -> ((FluidLinkBlockEntity) b.blockEntity).getLabelingStation())
                .distinct()
                .sorted(Comparator.comparingInt(s -> s.queuedFluidOrders.size()))
                .toList();

        if (stations.isEmpty())
            return null;

        return stations.getFirst();
    }

    public static void sendToStation(UUID freqId, FluidRequest request) {
        LabelingStationBlockEntity station = getLabelingStation(freqId, request.type());
        boolean abort = station == null || station.isTooBusyFor(request.type());

        List<FluidOrder> fluidOrders = new ArrayList<>();
        for (var entry : request.fluids().entries()) {
            FluidLinkBlockEntity link = entry.getKey();
            FluidStack fluid = entry.getValue();


            if (abort) {
                link.releaseReservation(request.requestId());
            } else {
                fluidOrders.add(new FluidOrder(fluid, link.configuredAddress, link.getBlockPos(), request.destination()));
            }
        }

        if (!abort && !fluidOrders.isEmpty())
            station.queuedFluidOrders.put(request.requestId(), fluidOrders);
    }

    public static FluidRequest tryReserve(UUID freqId, PackageOrderWithCrafts tokenOrder, String destination,
                                          LogisticallyLinkedBehaviour.RequestType type, boolean allOrNothing) {
        List<BigItemStack> tokens = new ArrayList<>();
        for (BigItemStack token : tokenOrder.stacks())
            if (!token.stack.isEmpty() && token.count > 0)
                tokens.add(token);

        // Fetch all fluid links attached to fluid tanks on the network
        Iterable<LogisticallyLinkedBehaviour> allAvailableLinks = LogisticallyLinkedBehaviour.getAllPresent(freqId,
                        true).stream().filter(link ->
                        link.blockEntity instanceof FluidLinkBlockEntity)
                .toList();

        // Group links by InventoryIdentifier and randomly select one from each group
        Map<InventoryIdentifier, List<LogisticallyLinkedBehaviour>> linksByInventory = new HashMap<>();
        List<LogisticallyLinkedBehaviour> availableLinks = new ArrayList<>();

        // Group links by their inventory identifier
        for (LogisticallyLinkedBehaviour link : allAvailableLinks) {
            InventoryIdentifier inventoryId = getTankIdentifierFromLink(link);
            if (inventoryId != null)
                linksByInventory.computeIfAbsent(inventoryId, k -> new ArrayList<>()).add(link);
            else
                // Links without inventory identifier are added directly
                availableLinks.add(link);
        }

        // Randomly select one link from each inventory group
        for (List<LogisticallyLinkedBehaviour> linkGroup : linksByInventory.values()) {
            if (!linkGroup.isEmpty()) {
                LogisticallyLinkedBehaviour selectedLink = linkGroup.get(r.nextInt(linkGroup.size()));
                availableLinks.add(selectedLink);
            }
        }

        Multimap<FluidLinkBlockEntity, FluidStack> fluidRequests = ArrayListMultimap.create();
        int orderId = r.nextInt();

        // Retrieve all sources here and build fluid Order entries
        for (BigItemStack token : tokens) {
            ItemStack requestedToken = token.stack;
            int remaining = token.count;

            for (LogisticallyLinkedBehaviour link : availableLinks) {
                if (!(link.blockEntity instanceof FluidLinkBlockEntity fluidLink))
                    continue;

                Pair<FluidLinkBlockEntity, FluidStack> request = fluidLink.processFluidRequest(requestedToken, remaining);
                if (request == null)
                    continue;

                int available = fluidLink.getFreeAmount(request.getSecond());
                int taken = Math.min(available, remaining);
                if (taken <= 0)
                    continue;

                fluidLink.addReservation(orderId, request.getSecond().copyWithAmount(taken), taken);
                fluidRequests.put(request.getFirst(), request.getSecond());
                remaining -= taken;
                if (remaining == 0)
                    break;
            }

            if (remaining > 0 && allOrNothing) {
                fluidRequests.forEach((link, fluid) -> {
                    link.releaseReservation(orderId);
                });
                return null;
            }
        }
        if (fluidRequests.isEmpty())
            return null;

        return new FluidRequest(orderId, destination, type, fluidRequests);
    }

    @Nullable
    private static InventoryIdentifier getTankIdentifierFromLink(LogisticallyLinkedBehaviour link) {
        if (!(link.blockEntity instanceof FluidLinkBlockEntity fluidLink))
            return null;

        if (!fluidLink.linkedTank.hasInventory())
            return null;

        IdentifiedTank identifiedTank = fluidLink.getIdentifiedTank();
        return identifiedTank != null ? identifiedTank.identifier() : null;
    }

    @Nullable
    public static FluidLinkBlockEntity pickLadleStockLink(UUID freqId) {
        List<LogisticallyLinkedBehaviour> allStorageFluidLink = LogisticallyLinkedBehaviour.getAllPresent(freqId,
                        true).stream().filter(link ->
                        link.blockEntity instanceof FluidLinkBlockEntity flbe && flbe.getPackager() != null)
                .sorted(Comparator.comparingInt(s -> ((FluidLinkBlockEntity) s.blockEntity).getPackager().getAvailableItems().getTotalCount())) // emptiest first
                .toList();
        return allStorageFluidLink.isEmpty() ? null : (FluidLinkBlockEntity) allStorageFluidLink.getFirst().blockEntity;
    }
}
