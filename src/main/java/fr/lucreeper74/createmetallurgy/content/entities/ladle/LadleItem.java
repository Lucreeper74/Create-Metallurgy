package fr.lucreeper74.createmetallurgy.content.entities.ladle;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.simibubi.create.AllDataComponents;
import com.simibubi.create.AllEntityTypes;
import com.simibubi.create.content.logistics.box.PackageItem;
import com.simibubi.create.content.logistics.box.PackageStyles;
import com.simibubi.create.content.logistics.box.PackageStyles.PackageStyle;
import com.simibubi.create.foundation.item.render.SimpleCustomRenderer;
import com.simibubi.create.foundation.utility.CreateLang;
import fr.lucreeper74.createmetallurgy.CreateMetallurgy;
import fr.lucreeper74.createmetallurgy.config.CMConfig;
import fr.lucreeper74.createmetallurgy.content.blocks.fluid_link.FluidLinkBlockEntity;
import fr.lucreeper74.createmetallurgy.registries.CMDataComponents;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.Stats;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BucketPickup;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.client.extensions.common.IClientItemExtensions;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.FluidUtil;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.fluids.capability.IFluidHandlerItem;
import org.jetbrains.annotations.NotNull;

import java.lang.ref.WeakReference;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

public class LadleItem extends PackageItem {

    public LadleItem(Properties properties, PackageStyle style) {
        super(properties, style);

        LadleStyles.ALL_LADLES.add(this);
        PackageStyles.ALL_BOXES.remove(this); // Avoid touching Create's packages list

        if (style.rare()) {
            LadleStyles.RARE_LADLES.add(this);
            PackageStyles.RARE_BOXES.remove(this);
        } else {
            LadleStyles.STANDARD_LADLES.add(this);
            PackageStyles.STANDARD_BOXES.remove(this);
        }
    }

    public static int getMaxCapacity() {
        return CMConfig.server().ladleCapacity.get();
    }

    public static int getMaxAddrCount() {
        return CMConfig.server().ladleMaxAddr.get();
    }

    public static boolean isLadle(ItemStack stack) {
        return stack.getItem() instanceof LadleItem;
    }

    public static void clearRemainAddrs(ItemStack ladle) {
        ladle.remove(CMDataComponents.LADLE_REMAIN_ADDRESSES);
    }

    public static void addRemainAddrs(ItemStack ladle, List<String> remainAddrs) {
        List<String> addresses = remainAddrs.subList(0, Math.min(remainAddrs.size(), getMaxAddrCount()));
        if (!addresses.isEmpty())
            ladle.set(CMDataComponents.LADLE_REMAIN_ADDRESSES, addresses);
        else
            ladle.remove(CMDataComponents.LADLE_REMAIN_ADDRESSES);
    }

    public static void consumeReservation(ItemStack ladle, int amount, Level level) {
        LadleFillData data = ladle.get(CMDataComponents.LADLE_ORDER_DATA);
        if (data != null && level.getBlockEntity(data.sourceLink()) instanceof FluidLinkBlockEntity link) {
                link.consumeReservation(data.fluid(), amount);
        }
    }

    public static void setNextAddrs(ItemStack ladle) {
        if (!ladle.has(CMDataComponents.LADLE_REMAIN_ADDRESSES))
            return;

        List<String> remainAddrs = new ArrayList<>(ladle.get(CMDataComponents.LADLE_REMAIN_ADDRESSES));
        if (!remainAddrs.isEmpty()) {
            addAddress(ladle, remainAddrs.removeFirst());
            addRemainAddrs(ladle, remainAddrs);
        }
    }

    public static void setFluidOrderData(ItemStack box, int requestId, FluidStack fluid, BlockPos sourceLink) {
        box.set(CMDataComponents.LADLE_ORDER_DATA, new LadleFillData(requestId, fluid, sourceLink));
    }

    public static void clearFluidOrderData(ItemStack box) {
        box.remove(CMDataComponents.LADLE_ORDER_DATA);
        box.remove(AllDataComponents.PACKAGE_ORDER_DATA);
        box.remove(AllDataComponents.PACKAGE_ORDER_CONTEXT);
    }

    public static void clearAllData(ItemStack box) {
        box.remove(AllDataComponents.PACKAGE_ADDRESS);
        box.remove(CMDataComponents.LADLE_REMAIN_ADDRESSES);
        clearFluidOrderData(box);
    }

    public static int getCapacity(ItemStack ladle) {
        LadleFillData data = ladle.get(CMDataComponents.LADLE_ORDER_DATA);
        return data != null ? data.fluid().getAmount() : getMaxCapacity();
    }

    public static boolean acceptFluid(ItemStack ladle, FluidStack fluid) {
        LadleFillData data = ladle.get(CMDataComponents.LADLE_ORDER_DATA);
        return data != null ? data.fluid.getFluid().isSame(fluid.getFluid()) : true;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext tooltipContext, List<Component> tooltipComponents, TooltipFlag tooltipFlag) {
        super.appendHoverText(stack, tooltipContext, tooltipComponents, tooltipFlag);

        /* Remaining Addresses tooltips */
        if (stack.has(CMDataComponents.LADLE_REMAIN_ADDRESSES)) {
            List<String> remainAddresses = stack.get(CMDataComponents.LADLE_REMAIN_ADDRESSES);
            int skipped = 0;

            if (!remainAddresses.isEmpty()) {
                for (int i = 0; i < remainAddresses.size(); i++) {
                    if (i > 0) {
                        skipped++;
                        continue;
                    }
                    if (!remainAddresses.get(i).isEmpty())
                        tooltipComponents.add(Component.literal("\u00BB " + remainAddresses.get(i)).withStyle(ChatFormatting.GRAY));
                }
                if (skipped > 0)
                    tooltipComponents.add(Component.translatable("container.shulkerBox.more", skipped).withStyle(ChatFormatting.DARK_GRAY, ChatFormatting.ITALIC));
            }
        }

        /* Fluid tooltips */
        FluidStack fluid = FluidUtil.getFluidContained(stack).orElse(FluidStack.EMPTY);
        if (!fluid.isEmpty()) {
            tooltipComponents.add(Component.empty()); // Space
            tooltipComponents.add(fluid.getHoverName().copy().append(" ").append(String.valueOf(fluid.getAmount())).append(CreateLang.translateDirect("generic.unit.millibuckets")).withStyle(ChatFormatting.GRAY));
        }
    }

    public InteractionResultHolder<ItemStack> useAsBucket(Level world, Player player, InteractionHand hand) {

        ItemStack ladle = player.getItemInHand(hand);
        IFluidHandlerItem fluidContainer = ladle.getCapability(Capabilities.FluidHandler.ITEM);

        if (fluidContainer == null)
            return InteractionResultHolder.pass(ladle);

        FluidStack contained = fluidContainer.drain(1000, IFluidHandler.FluidAction.SIMULATE);
        // todo: remove orderData on player use

        // Fill the ladle
        if (contained.isEmpty() || (LadleItem.getCapacity(ladle) - fluidContainer.getFluidInTank(0).getAmount() >= 1000)) {
            BlockHitResult hit = getPlayerPOVHitResult(world, player, ClipContext.Fluid.SOURCE_ONLY);
            if (hit.getType() == HitResult.Type.BLOCK) {

                BlockPos pos = hit.getBlockPos();
                BlockState state = world.getBlockState(pos);
                if (state.getBlock() instanceof BucketPickup pickup) {

                    FluidState fluidState = world.getFluidState(pos);
                    Fluid targetedFluid = fluidState.getType();
                    if (!contained.isEmpty() && !contained.getFluid().isSame(targetedFluid))
                        return InteractionResultHolder.pass(ladle);

                    ItemStack collectedFluidAsBucket = pickup.pickupBlock(player, world, pos, state);

                    if (!collectedFluidAsBucket.isEmpty()) {
                        IFluidHandlerItem bucketHandler = FluidUtil.getFluidHandler(collectedFluidAsBucket).orElse(null);
                        if (bucketHandler != null) {
                            FluidStack collectedFluid = bucketHandler.drain(1000, IFluidHandler.FluidAction.SIMULATE);
                            if (!collectedFluid.isEmpty())
                                fluidContainer.fill(collectedFluid, IFluidHandler.FluidAction.EXECUTE);
                        }

                        player.awardStat(Stats.ITEM_USED.get(this));
                        pickup.getPickupSound(state).ifPresent(sound ->
                                player.playSound(sound, 1.0F, 1.0F));
                        world.gameEvent(player, GameEvent.FLUID_PICKUP, pos);
                        return InteractionResultHolder.sidedSuccess(ladle, world.isClientSide());
                    }
                }
            }
        }

        // Empty the ladle
        BlockHitResult hit = getPlayerPOVHitResult(world, player, ClipContext.Fluid.NONE);
        if (hit.getType() != HitResult.Type.BLOCK)
            return InteractionResultHolder.pass(ladle);

        BlockPos placePos = hit.getBlockPos().relative(hit.getDirection());
        if (!world.isClientSide()) {
            FluidStack drained = fluidContainer.drain(1000, IFluidHandler.FluidAction.EXECUTE);

            if (drained.getAmount() < 1000)
                return InteractionResultHolder.fail(ladle);

            Fluid fluid = drained.getFluid();
            BlockState fluidState = fluid.defaultFluidState().createLegacyBlock();

            if (!world.getBlockState(placePos).canBeReplaced())
                return InteractionResultHolder.fail(ladle);

            world.setBlock(placePos, fluidState, 3); // place the fluid in world if possible

            player.awardStat(Stats.ITEM_USED.get(this));
            SoundEvent soundevent = drained.getFluidType().getSound(player, world, placePos, net.neoforged.neoforge.common.SoundActions.BUCKET_EMPTY);
            if (soundevent == null)
                soundevent = drained.is(FluidTags.LAVA) ? SoundEvents.BUCKET_EMPTY_LAVA : SoundEvents.BUCKET_EMPTY;
            world.playSound(null, placePos, soundevent, SoundSource.BLOCKS, 1.0F, 1.0F);
            world.gameEvent(player, GameEvent.FLUID_PLACE, placePos);
        }

        return InteractionResultHolder.sidedSuccess(ladle, world.isClientSide()
        );
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        if (context.getPlayer().isShiftKeyDown()) {
            return useAsBucket(context.getLevel(), context.getPlayer(), context.getHand()).getResult();
        } else {
            Vec3 point = context.getClickLocation();
            float h = style.height() / 16f;
            float r = style.width() / 2f / 16f;

            if (context.getClickedFace() == Direction.DOWN) point = point.subtract(0, h + .25f, 0);
            else if (context.getClickedFace().getAxis().isHorizontal())
                point = point.add(Vec3.atLowerCornerOf(context.getClickedFace().getNormal()).scale(r));

            AABB scanBB = new AABB(point, point).inflate(r, 0, r).expandTowards(0, h, 0);
            Level world = context.getLevel();
            if (!world.getEntities(AllEntityTypes.PACKAGE.get(), scanBB, e -> true).isEmpty())
                return super.useOn(context);

            LadleEntity ladleEntity = new LadleEntity(world, point.x, point.y, point.z);
            ItemStack itemInHand = context.getItemInHand();
            ladleEntity.setBox(itemInHand.copy());
            world.addFreshEntity(ladleEntity);
            itemInHand.shrink(1);
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level world, Player player, InteractionHand hand) {
        if (player.isShiftKeyDown())
            return useAsBucket(world, player, hand);
        ItemStack itemstack = player.getItemInHand(hand);
        player.startUsingItem(hand);
        return InteractionResultHolder.success(itemstack);
    }

    @Override
    public void releaseUsing(ItemStack stack, Level world, LivingEntity entity, int ticks) {
        if (!(entity instanceof Player player)) return;
        int i = this.getUseDuration(stack, entity) - ticks;
        if (i < 0) return;

        float f = getPackageVelocity(i);
        if (f < 0.1D) return;
        if (world.isClientSide) return;

        world.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.FISHING_BOBBER_THROW, SoundSource.NEUTRAL, 0.5F, 0.5F);

        ItemStack copy = stack.copy();
        if (!player.getAbilities().instabuild) stack.shrink(1);

        Vec3 vec = new Vec3(entity.getX(), entity.getY() + entity.getBoundingBox().getYsize() / 2f, entity.getZ());
        Vec3 motion = entity.getLookAngle().scale(f * 2);
        vec = vec.add(motion);

        LadleEntity ladleEntity = new LadleEntity(world, vec.x, vec.y, vec.z);
        ladleEntity.setBox(copy);
        ladleEntity.setDeltaMovement(motion);
        ladleEntity.tossedBy = new WeakReference<>(player);
        world.addFreshEntity(ladleEntity);
    }

    @Override
    public @NotNull String getDescriptionId() {
        return "item." + CreateMetallurgy.MOD_ID + (style.rare() ? ".rare_ladle" : ".ladle");
    }

    @Override
    public Entity createEntity(Level world, Entity location, ItemStack itemstack) {
        return LadleEntity.fromDroppedItem(world, location, itemstack);
    }

    @Override
    @OnlyIn(Dist.CLIENT)
    public void initializeClient(Consumer<IClientItemExtensions> consumer) {
        consumer.accept(SimpleCustomRenderer.create(this, new LadleItemRenderer()));
    }

    public record LadleFillData(int requestId, FluidStack fluid, BlockPos sourceLink) {
        public static final Codec<LadleFillData> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                Codec.INT.fieldOf("request_id").forGetter(LadleFillData::requestId),
                FluidStack.CODEC.fieldOf("fluid").forGetter(LadleFillData::fluid),
                BlockPos.CODEC.fieldOf("source_link").forGetter(LadleFillData::sourceLink)
        ).apply(instance, LadleFillData::new));

        public static final StreamCodec<RegistryFriendlyByteBuf, LadleFillData> STREAM_CODEC = StreamCodec.composite(
                ByteBufCodecs.INT, LadleFillData::requestId,
                FluidStack.STREAM_CODEC, LadleFillData::fluid,
                BlockPos.STREAM_CODEC, LadleFillData::sourceLink,
                LadleFillData::new
        );
    }
}