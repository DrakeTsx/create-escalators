package de.draketsx.escalators.content;

import de.draketsx.escalators.ModRegistry;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Bau-Assistent: Rechtsklick auf den Boden am einen Ende, dann am anderen Ende.
 * Die ganze Strecke (Podeste, Rolltreppe, Podeste) wird auf einmal gesetzt.
 * Bauform und Material kommen aus der Nebenhand bzw. dem Inventar. Schleichen + Rechtsklick in die Luft setzt zurueck.
 */
public class EscalatorPlannerItem extends Item {
    private static final String TAG = "FirstPoint";
    private static final int MAX_LENGTH = 64;

    public EscalatorPlannerItem(Properties props) {
        super(props);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (player.isShiftKeyDown() && stack.hasTag() && stack.getTag().contains(TAG)) {
            stack.removeTagKey(TAG);
            if (!level.isClientSide) player.displayClientMessage(Component.translatable("message.create_escalators.planner_reset"), true);
            return InteractionResultHolder.success(stack);
        }
        return InteractionResultHolder.pass(stack);
    }

    @Override
    public InteractionResult useOn(UseOnContext ctx) {
        Level level = ctx.getLevel();
        Player player = ctx.getPlayer();
        if (player == null) return InteractionResult.PASS;
        ItemStack stack = ctx.getItemInHand();
        // Zielpunkt = Zelle ueber dem angeklickten Boden (bzw. die angeklickte Zelle, wenn sie ersetzbar ist)
        BlockPos clicked = ctx.getClickedPos();
        BlockPos point = level.getBlockState(clicked).canBeReplaced() ? clicked : clicked.relative(ctx.getClickedFace());
        if (level.isClientSide) return InteractionResult.SUCCESS;

        CompoundTag tag = stack.getTag();
        if (tag == null || !tag.contains(TAG)) {
            stack.getOrCreateTag().put(TAG, NbtUtils.writeBlockPos(point));
            player.displayClientMessage(Component.translatable("message.create_escalators.planner_first",
                    point.getX(), point.getY(), point.getZ()), true);
            return InteractionResult.CONSUME;
        }
        BlockPos first = NbtUtils.readBlockPos(tag.getCompound(TAG));
        Component error = build(level, player, first, point);
        if (error != null) {
            player.displayClientMessage(error.copy().withStyle(ChatFormatting.RED), true);
            return InteractionResult.FAIL;
        }
        stack.removeTagKey(TAG);
        level.playSound(null, point, SoundEvents.NETHERITE_BLOCK_PLACE, SoundSource.BLOCKS, 1f, 1f);
        return InteractionResult.CONSUME;
    }

    /** Baut die Strecke. Liefert eine Fehlermeldung oder null bei Erfolg. */
    @Nullable
    public static Component build(Level level, Player player, BlockPos a, BlockPos b) {
        int dx = b.getX() - a.getX(), dz = b.getZ() - a.getZ();
        if (dx != 0 && dz != 0)
            return Component.translatable("message.create_escalators.planner_not_straight");
        // immer vom unteren Ende aus bauen
        BlockPos low = a.getY() <= b.getY() ? a : b, high = low == a ? b : a;
        int n = Math.abs(dx + dz);
        if (n == 0 || n > MAX_LENGTH)
            return Component.translatable("message.create_escalators.planner_length", MAX_LENGTH);
        Direction up = Direction.getNearest(high.getX() - low.getX(), 0, high.getZ() - low.getZ());
        int rise = high.getY() - low.getY();

        Choice choice = chooseType(player);
        int perRise = choice.type.half ? 2 : 1;
        if (n < rise * perRise + 1)
            return Component.translatable("message.create_escalators.planner_too_steep", rise * perRise + 1, n);

        // Plan erstellen: Position -> Zustand
        Map<BlockPos, BlockState> plan = new LinkedHashMap<>();
        Block walk = find(choice.material, SegmentType.WALKWAY), landing = find(choice.material, SegmentType.LANDING);
        Block slope = find(choice.material, choice.type);
        int inclineCells = rise * perRise;
        // Podest unten (x = 0), Steigung (x = 1 .. inclineCells), Podest oben (Rest)
        for (int x = 0; x <= n; x++) {
            BlockPos p;
            BlockState s;
            if (x == 0 || rise == 0) {
                p = low.relative(up, x);
                s = (x == 0 && rise > 0 ? landing : walk).defaultBlockState();
            } else if (x <= inclineCells) {
                int i = x - 1;
                p = low.relative(up, x).above(choice.type.half ? i / 2 : i);
                s = slope.defaultBlockState();
                if (choice.type.half)
                    s = s.setValue(HalfSlopeSegmentBlock.HALF, i % 2 == 0 ? SlopeHalf.LOWER : SlopeHalf.UPPER);
            } else {
                p = low.relative(up, x).above(rise);
                s = (x == inclineCells + 1 ? landing : walk).defaultBlockState();
            }
            plan.put(p, s.setValue(EscalatorSegmentBlock.FACING, up));
        }

        // Platz pruefen
        for (BlockPos p : plan.keySet())
            if (!level.getBlockState(p).canBeReplaced())
                return Component.translatable("message.create_escalators.planner_blocked", p.getX(), p.getY(), p.getZ());

        // Material pruefen und verbrauchen (Paare zaehlen einmal)
        Map<Item, Integer> needed = new LinkedHashMap<>();
        for (BlockState s : plan.values()) {
            if (s.hasProperty(HalfSlopeSegmentBlock.HALF) && s.getValue(HalfSlopeSegmentBlock.HALF) == SlopeHalf.UPPER) continue;
            needed.merge(s.getBlock().asItem(), 1, Integer::sum);
        }
        if (!player.getAbilities().instabuild) {
            List<Component> missing = new ArrayList<>();
            needed.forEach((item, count) -> {
                int have = player.getInventory().countItem(item);
                if (have < count) missing.add(Component.literal((count - have) + "x ").append(item.getDescription()));
            });
            if (!missing.isEmpty()) {
                Component list = missing.get(0);
                for (int i = 1; i < missing.size(); i++) list = list.copy().append(", ").append(missing.get(i));
                return Component.translatable("message.create_escalators.planner_missing", list);
            }
            needed.forEach((item, count) -> remove(player, item, count));
        }
        for (Map.Entry<BlockPos, BlockState> e : plan.entrySet())
            level.setBlock(e.getKey(), e.getValue(), Block.UPDATE_ALL);
        player.displayClientMessage(Component.translatable("message.create_escalators.planner_done", plan.size(),
                low.below().getX(), low.below().getY(), low.below().getZ()), true);
        return null;
    }

    private record Choice(SegmentType type, SegmentMaterial material) {}

    /** Bauform/Material: Nebenhand, sonst erstes passendes Item im Inventar, sonst Edelstahl-Rolltreppe. */
    private static Choice chooseType(Player player) {
        Choice c = choiceOf(player.getOffhandItem());
        if (c != null) return c;
        for (ItemStack s : player.getInventory().items) {
            c = choiceOf(s);
            if (c != null) return c;
        }
        return new Choice(SegmentType.ESCALATOR, SegmentMaterial.STEEL);
    }

    @Nullable
    private static Choice choiceOf(ItemStack stack) {
        if (stack.getItem() instanceof BlockItem bi && bi.getBlock() instanceof EscalatorSegmentBlock seg
                && !seg.getSegmentType().flat)
            return new Choice(seg.getSegmentType(), seg.getMaterial());
        return null;
    }

    private static Block find(SegmentMaterial m, SegmentType t) {
        return ModRegistry.ALL_SEGMENT_BLOCKS.stream().map(r -> (Block) r.get())
                .filter(b -> b instanceof EscalatorSegmentBlock s && s.getMaterial() == m && s.getSegmentType() == t)
                .findFirst().orElseThrow();
    }

    private static void remove(Player player, Item item, int count) {
        var inv = player.getInventory();
        for (int i = 0; i < inv.getContainerSize() && count > 0; i++) {
            ItemStack s = inv.getItem(i);
            if (s.is(item)) {
                int take = Math.min(count, s.getCount());
                s.shrink(take);
                count -= take;
            }
        }
    }

    @Override
    public boolean isFoil(ItemStack stack) {
        return stack.hasTag() && stack.getTag().contains(TAG);
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("item.create_escalators.escalator_planner.tooltip").withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable("item.create_escalators.escalator_planner.tooltip2").withStyle(ChatFormatting.DARK_GRAY));
    }
}
