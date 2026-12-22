package de.draketsx.escalators.content;

import com.simibubi.create.content.equipment.wrench.IWrenchable;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.DyeItem;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraftforge.common.Tags;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.UnaryOperator;

/**
 * Laufband- oder Rolltreppen-Segment. Bewusst OHNE Block-Entity: die ganze Logik
 * sitzt im Antrieb, die Segmente sind reine (guenstige) Bloecke.
 * FACING zeigt bei der Rolltreppe immer bergauf.
 */
public class EscalatorSegmentBlock extends HorizontalDirectionalBlock implements IWrenchable {
    public static final EnumProperty<Rails> RAILS = EnumProperty.create("rails", Rails.class);
    /** Glas- statt Metall-Balustrade. */
    public static final BooleanProperty GLASS = BooleanProperty.create("glass");
    /** Beleuchtung unter dem Handlauf. */
    public static final BooleanProperty LIT = BooleanProperty.create("lit");
    /** Farbe des Handlaufs (wird per Tint eingefaerbt, daher nur ein Modell). */
    public static final EnumProperty<DyeColor> HANDRAIL = EnumProperty.create("handrail", DyeColor.class);
    private static final int MAX_LINE = 128;

    private final SegmentType type;
    private final SegmentMaterial material;

    public EscalatorSegmentBlock(Properties props, SegmentType type, SegmentMaterial material) {
        super(props.lightLevel(s -> s.getValue(LIT) ? 10 : 0));
        this.type = type;
        this.material = material;
        registerDefaultState(defaultBlockState().setValue(FACING, Direction.SOUTH).setValue(RAILS, Rails.BOTH)
                .setValue(GLASS, false).setValue(LIT, false).setValue(HANDRAIL, DyeColor.BLACK));
    }

    public SegmentMaterial getMaterial() {
        return material;
    }

    public SegmentType getSegmentType() {
        return type;
    }

    /** Untere/obere Haelfte (nur bei halber Steigung, sonst LOWER). */
    public SlopeHalf getHalf(BlockState state) {
        return SlopeHalf.LOWER;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, RAILS, GLASS, LIT, HANDRAIL);
    }

    @Nullable
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext ctx) {
        Direction facing = ctx.getHorizontalDirection();
        Player player = ctx.getPlayer();
        if (player != null && player.isShiftKeyDown())
            facing = facing.getOpposite();
        return defaultBlockState().setValue(FACING, facing);
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        return SegmentShapes.get(state.getValue(FACING), type, getHalf(state), state.getValue(RAILS));
    }

    @Override
    public boolean isPathfindable(BlockState state, BlockGetter level, BlockPos pos, PathComputationType type) {
        return false;
    }

    @Override
    public BlockState rotate(BlockState state, Rotation rot) {
        return state.setValue(FACING, rot.rotate(state.getValue(FACING)));
    }

    @Override
    @SuppressWarnings("deprecation")
    public BlockState mirror(BlockState state, Mirror mirror) {
        return state.rotate(mirror.getRotation(state.getValue(FACING)));
    }

    /**
     * Gestalten mit der Hand: Farbstoff = Handlauf faerben, Glasscheibe = Glas/Metall umschalten,
     * Glowstone-Staub = Beleuchtung an/aus. Wirkt auf die ganze zusammenhaengende Strecke.
     */
    @Override
    @SuppressWarnings("deprecation")
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        ItemStack stack = player.getItemInHand(hand);
        UnaryOperator<BlockState> change;
        boolean consume = false;
        if (stack.getItem() instanceof DyeItem dye) {
            DyeColor color = dye.getDyeColor();
            if (state.getValue(HANDRAIL) == color) return InteractionResult.PASS;
            change = s -> s.setValue(HANDRAIL, color);
            consume = true;
        } else if (stack.is(Tags.Items.GLASS_PANES)) {
            boolean glass = !state.getValue(GLASS);
            change = s -> s.setValue(GLASS, glass);
        } else if (stack.is(Items.GLOWSTONE_DUST)) {
            boolean lit = !state.getValue(LIT);
            change = s -> s.setValue(LIT, lit);
        } else {
            return InteractionResult.PASS;
        }
        if (level.isClientSide) return InteractionResult.SUCCESS;
        for (BlockPos p : collectLine(level, pos, state))
            level.setBlock(p, change.apply(level.getBlockState(p)), Block.UPDATE_ALL);
        if (consume && !player.getAbilities().instabuild) stack.shrink(1);
        level.playSound(null, pos, consume ? SoundEvents.DYE_USE : SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.BLOCKS, 1f, 1f);
        return InteractionResult.CONSUME;
    }

    /** Alle Segmente, die in Laufrichtung zusammenhaengen (nicht die Nachbar-Rolltreppe daneben). */
    private static List<BlockPos> collectLine(Level level, BlockPos start, BlockState startState) {
        Direction.Axis axis = startState.getValue(FACING).getAxis();
        Direction a = Direction.fromAxisAndDirection(axis, Direction.AxisDirection.POSITIVE);
        List<BlockPos> result = new ArrayList<>();
        Set<BlockPos> seen = new HashSet<>();
        ArrayDeque<BlockPos> queue = new ArrayDeque<>();
        queue.add(start);
        seen.add(start);
        while (!queue.isEmpty() && result.size() < MAX_LINE) {
            BlockPos p = queue.poll();
            result.add(p);
            for (Direction d : new Direction[]{a, a.getOpposite()})
                for (int dy = -1; dy <= 1; dy++) {
                    BlockPos n = p.relative(d).above(dy);
                    if (seen.contains(n)) continue;
                    BlockState ns = level.getBlockState(n);
                    if (ns.getBlock() instanceof EscalatorSegmentBlock && ns.getValue(FACING).getAxis() == axis) {
                        seen.add(n);
                        queue.add(n);
                    }
                }
        }
        return result;
    }

    /** Schraubenschluessel: Balustraden durchschalten (beide -> links -> rechts -> keine). */
    @Override
    public InteractionResult onWrenched(BlockState state, UseOnContext context) {
        Level level = context.getLevel();
        if (!level.isClientSide) {
            level.setBlock(context.getClickedPos(), state.setValue(RAILS, state.getValue(RAILS).next()), Block.UPDATE_ALL);
            IWrenchable.playRotateSound(level, context.getClickedPos());
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable BlockGetter level, List<Component> tooltip, TooltipFlag flag) {
        String key = "block.create_escalators." + type.id + ".tooltip";
        tooltip.add(Component.translatable(key).withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable("tooltip.create_escalators.wrench_rails").withStyle(ChatFormatting.DARK_GRAY));
        tooltip.add(Component.translatable("tooltip.create_escalators.styling").withStyle(ChatFormatting.DARK_GRAY));
    }
}
