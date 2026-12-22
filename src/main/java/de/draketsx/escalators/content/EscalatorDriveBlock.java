package de.draketsx.escalators.content;

import com.simibubi.create.content.kinetics.base.KineticBlock;
import com.simibubi.create.foundation.block.IBE;
import de.draketsx.escalators.ModRegistry;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import com.simibubi.create.content.equipment.wrench.IWrenchable;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * Antrieb: sitzt UNTER dem ersten Segment (Maschinenraum unter dem Podest).
 * FACING = Richtung, in die die Strecke verlaeuft. Welle seitlich (quer zur Laufrichtung).
 */
public class EscalatorDriveBlock extends KineticBlock implements IBE<EscalatorDriveBlockEntity> {
    public static final DirectionProperty FACING = HorizontalDirectionalBlock.FACING;
    /** Automatik: laeuft nur, wenn jemand in der Naehe ist. */
    public static final BooleanProperty AUTO = BooleanProperty.create("auto");
    /** Redstone-Signal = Not-Halt. */
    public static final BooleanProperty POWERED = BlockStateProperties.POWERED;

    public EscalatorDriveBlock(Properties props) {
        super(props);
        registerDefaultState(defaultBlockState().setValue(FACING, Direction.SOUTH).setValue(AUTO, false).setValue(POWERED, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(FACING, AUTO, POWERED);
    }

    @Override
    @SuppressWarnings("deprecation")
    public void neighborChanged(BlockState state, Level level, BlockPos pos, Block block, BlockPos fromPos, boolean moving) {
        super.neighborChanged(state, level, pos, block, fromPos, moving);
        if (level.isClientSide) return;
        boolean powered = level.hasNeighborSignal(pos);
        if (powered != state.getValue(POWERED))
            level.setBlock(pos, state.setValue(POWERED, powered), Block.UPDATE_CLIENTS);
    }

    /** Schraubenschluessel: Betriebsart umschalten (Dauerbetrieb / Automatik). */
    @Override
    public InteractionResult onWrenched(BlockState state, UseOnContext context) {
        Level level = context.getLevel();
        if (!level.isClientSide) {
            boolean auto = !state.getValue(AUTO);
            level.setBlock(context.getClickedPos(), state.setValue(AUTO, auto), Block.UPDATE_ALL);
            IWrenchable.playRotateSound(level, context.getClickedPos());
            if (context.getPlayer() != null)
                context.getPlayer().displayClientMessage(Component.translatable(auto
                        ? "message.create_escalators.mode_auto" : "message.create_escalators.mode_continuous"), true);
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    @SuppressWarnings("deprecation")
    public boolean hasAnalogOutputSignal(BlockState state) {
        return true;
    }

    /** Comparator: Anzahl der Mitfahrenden (max. 15). */
    @Override
    @SuppressWarnings("deprecation")
    public int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos) {
        return getBlockEntityOptional(level, pos).map(EscalatorDriveBlockEntity::getRiderSignal).orElse(0);
    }

    @Nullable
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext ctx) {
        Direction facing = ctx.getHorizontalDirection();
        Player player = ctx.getPlayer();
        if (player != null && player.isShiftKeyDown())
            facing = facing.getOpposite();
        return defaultBlockState().setValue(FACING, facing).setValue(POWERED, ctx.getLevel().hasNeighborSignal(ctx.getClickedPos()));
    }

    @Override
    public Direction.Axis getRotationAxis(BlockState state) {
        return state.getValue(FACING).getClockWise().getAxis();
    }

    @Override
    public boolean hasShaftTowards(LevelReader level, BlockPos pos, BlockState state, Direction face) {
        return face.getAxis() == getRotationAxis(state);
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

    @Override
    public Class<EscalatorDriveBlockEntity> getBlockEntityClass() {
        return EscalatorDriveBlockEntity.class;
    }

    @Override
    public BlockEntityType<? extends EscalatorDriveBlockEntity> getBlockEntityType() {
        return ModRegistry.ESCALATOR_DRIVE_BE.get();
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable BlockGetter level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("block.create_escalators.escalator_drive.tooltip").withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable("block.create_escalators.escalator_drive.tooltip2").withStyle(ChatFormatting.DARK_GRAY));
        tooltip.add(Component.translatable("block.create_escalators.escalator_drive.tooltip3").withStyle(ChatFormatting.DARK_GRAY));
    }
}
