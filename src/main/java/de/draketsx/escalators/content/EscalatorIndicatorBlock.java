package de.draketsx.escalators.content;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * Leuchtsaeule neben dem Ein-/Ausstieg. Wird vom Antrieb geschaltet:
 * gruener Pfeil am Einstieg, rotes Verbotszeichen am Ausstieg, aus bei Stillstand.
 */
public class EscalatorIndicatorBlock extends HorizontalDirectionalBlock {
    public static final EnumProperty<IndicatorSignal> SIGNAL = EnumProperty.create("signal", IndicatorSignal.class);
    private static final VoxelShape SHAPE = Shapes.or(Block.box(6.5, 0, 6.5, 9.5, 12, 9.5), Block.box(5, 12, 5, 11, 18, 11));

    public EscalatorIndicatorBlock(Properties props) {
        super(props.lightLevel(s -> s.getValue(SIGNAL) == IndicatorSignal.OFF ? 0 : 6));
        registerDefaultState(defaultBlockState().setValue(SIGNAL, IndicatorSignal.OFF));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, SIGNAL);
    }

    @Nullable
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext ctx) {
        return defaultBlockState().setValue(FACING, ctx.getHorizontalDirection().getOpposite());
    }

    @Override
    @SuppressWarnings("deprecation")
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        return SHAPE;
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable BlockGetter level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("block.create_escalators.escalator_indicator.tooltip").withStyle(ChatFormatting.GRAY));
    }
}
