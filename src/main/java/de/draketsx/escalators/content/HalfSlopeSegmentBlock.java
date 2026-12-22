package de.draketsx.escalators.content;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import org.jetbrains.annotations.Nullable;

/**
 * Segment mit halber Steigung (1 Block hoch auf 2 Bloecke). Wird wie ein Bett als Paar gesetzt:
 * untere Haelfte an der Klickstelle, obere Haelfte bergauf davor.
 */
public class HalfSlopeSegmentBlock extends EscalatorSegmentBlock {
    public static final EnumProperty<SlopeHalf> HALF = EnumProperty.create("half", SlopeHalf.class);

    public HalfSlopeSegmentBlock(Properties props, SegmentType type, SegmentMaterial material) {
        super(props, type, material);
        registerDefaultState(defaultBlockState().setValue(HALF, SlopeHalf.LOWER));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(HALF);
    }

    @Override
    public SlopeHalf getHalf(BlockState state) {
        return state.getValue(HALF);
    }

    /** Richtung von dieser Haelfte zur anderen. */
    private static Direction toOther(BlockState state) {
        Direction f = state.getValue(FACING);
        return state.getValue(HALF) == SlopeHalf.LOWER ? f : f.getOpposite();
    }

    @Nullable
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext ctx) {
        BlockState state = super.getStateForPlacement(ctx);
        if (state == null) return null;
        Direction facing = state.getValue(FACING);
        Player player = ctx.getPlayer();
        boolean descending = player != null && player.isShiftKeyDown();
        // Bergab gesetzt: die Klickstelle ist die obere Haelfte, die untere kommt davor (in Blickrichtung)
        SlopeHalf half = descending ? SlopeHalf.UPPER : SlopeHalf.LOWER;
        state = state.setValue(HALF, half);
        BlockPos other = ctx.getClickedPos().relative(toOther(state));
        if (!ctx.getLevel().getBlockState(other).canBeReplaced(ctx) || !ctx.getLevel().getWorldBorder().isWithinBounds(other))
            return null;
        return state;
    }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack stack) {
        super.setPlacedBy(level, pos, state, placer, stack);
        if (level.isClientSide) return;
        SlopeHalf otherHalf = state.getValue(HALF) == SlopeHalf.LOWER ? SlopeHalf.UPPER : SlopeHalf.LOWER;
        level.setBlock(pos.relative(toOther(state)), state.setValue(HALF, otherHalf), Block.UPDATE_ALL);
    }

    @Override
    @SuppressWarnings("deprecation")
    public BlockState updateShape(BlockState state, Direction dir, BlockState neighbor, LevelAccessor level, BlockPos pos, BlockPos neighborPos) {
        if (dir == toOther(state)) {
            boolean partner = neighbor.is(this) && neighbor.getValue(HALF) != state.getValue(HALF)
                    && neighbor.getValue(FACING) == state.getValue(FACING);
            if (!partner) return Blocks.AIR.defaultBlockState();
        }
        return super.updateShape(state, dir, neighbor, level, pos, neighborPos);
    }

    @Override
    public void playerWillDestroy(Level level, BlockPos pos, BlockState state, Player player) {
        // Im Kreativmodus die andere Haelfte ohne Drop entfernen (wie beim Bett)
        if (!level.isClientSide && player.isCreative()) {
            BlockPos other = pos.relative(toOther(state));
            if (level.getBlockState(other).is(this))
                level.setBlock(other, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL | Block.UPDATE_SUPPRESS_DROPS);
        }
        super.playerWillDestroy(level, pos, state, player);
    }
}
