package fr.lucreeper74.createmetallurgy.content.blocks.fluid_link;

import com.mojang.serialization.MapCodec;
import com.simibubi.create.AllBlocks;
import com.simibubi.create.AllDataComponents;
import com.simibubi.create.content.equipment.clipboard.ClipboardEntry;
import com.simibubi.create.content.logistics.packagerLink.PackagerLinkBlock;
import com.simibubi.create.foundation.block.IBE;
import fr.lucreeper74.createmetallurgy.registries.CMBlockEntityTypes;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.FaceAttachedHorizontalDirectionalBlock;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.BlockHitResult;

import javax.annotation.Nullable;
import java.util.List;

public class FluidLinkBlock extends PackagerLinkBlock {
    public static final MapCodec<FluidLinkBlock> CODEC = simpleCodec(FluidLinkBlock::new);

    public static final BooleanProperty POWERED = BlockStateProperties.POWERED;

    public FluidLinkBlock(Properties properties) {
        super(properties);
        registerDefaultState(defaultBlockState().setValue(POWERED, false)
                .setValue(WATERLOGGED, false));
    }

    @Override
    public BlockEntityType<? extends FluidLinkBlockEntity> getBlockEntityType() {
        return CMBlockEntityTypes.FLUID_LINK.get();
    }

    @Override
    public void onRemove(BlockState pState, Level pLevel, BlockPos pPos, BlockState pNewState, boolean pMovedByPiston) {
        IBE.onRemove(pState, pLevel, pPos, pNewState);
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hitResult) {
        if (!AllBlocks.CLIPBOARD.isIn(stack))
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;

        if (level.isClientSide)
            return ItemInteractionResult.SUCCESS;

        if (!(level.getBlockEntity(pos) instanceof FluidLinkBlockEntity be))
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;

        String address = readFirstAddress(stack);
        if (address == null) {
            player.displayClientMessage(Component.literal("Aucune ligne commençant par #"), true);
            return ItemInteractionResult.CONSUME;
        }

        be.configuredAddress = address;
        be.setChanged();
        be.sendData();

        player.displayClientMessage(Component.literal("Adresse : " + address), true);
        return ItemInteractionResult.CONSUME;
    }

    @Nullable
    private static String readFirstAddress(ItemStack clipboard) {
        var content = clipboard.get(AllDataComponents.CLIPBOARD_CONTENT);
        if (content == null)
            return null;

        for (List<ClipboardEntry> page : ClipboardEntry.readAll(content)) {
            for (ClipboardEntry entry : page) {
                String text = entry.text.getString();
                if (!text.startsWith("#") || text.length() == 1)
                    continue;
                String address = text.substring(1).trim();
                if (!address.isBlank())
                    return address;
            }
        }
        return null;
    }

    @Override
    protected MapCodec<? extends FaceAttachedHorizontalDirectionalBlock> codec() {
        return CODEC;
    }
}
