package de.draketsx.escalators.test;

import com.simibubi.create.AllBlocks;
import com.simibubi.create.content.kinetics.base.DirectionalKineticBlock;
import com.simibubi.create.content.kinetics.motor.CreativeMotorBlockEntity;
import de.draketsx.escalators.CreateEscalators;
import de.draketsx.escalators.ModRegistry;
import de.draketsx.escalators.content.EscalatorDriveBlock;
import de.draketsx.escalators.content.EscalatorDriveBlockEntity;
import de.draketsx.escalators.content.EscalatorSegmentBlock;
import de.draketsx.escalators.content.HalfSlopeSegmentBlock;
import de.draketsx.escalators.content.SegmentMaterial;
import de.draketsx.escalators.content.SegmentType;
import net.minecraft.world.level.block.Block;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/** Automatische Tests (nur im GameTest-Server aktiv, im normalen Spiel ohne Wirkung). */
@GameTestHolder(CreateEscalators.MOD_ID)
@PrefixGameTestTemplate(false)
public class EscalatorGameTests {

    private static BlockState walkway(Direction d) {
        return ModRegistry.WALKWAY.get().defaultBlockState().setValue(EscalatorSegmentBlock.FACING, d);
    }

    private static BlockState step(Direction uphill) {
        return ModRegistry.ESCALATOR.get().defaultBlockState().setValue(EscalatorSegmentBlock.FACING, uphill);
    }

    /** Strecke: Podest (1,2) -> 3 Rolltreppen -> Podest oben (5,5),(6,5). */
    private static void buildLine(GameTestHelper h) {
        h.setBlock(new BlockPos(1, 2, 2), walkway(Direction.EAST));
        h.setBlock(new BlockPos(2, 2, 2), step(Direction.EAST));
        h.setBlock(new BlockPos(3, 3, 2), step(Direction.EAST));
        h.setBlock(new BlockPos(4, 4, 2), step(Direction.EAST));
        h.setBlock(new BlockPos(5, 5, 2), walkway(Direction.EAST));
        h.setBlock(new BlockPos(6, 5, 2), walkway(Direction.EAST));
    }

    private static void drive(GameTestHelper h, BlockPos pos, Direction facing, int rpm) {
        h.setBlock(pos, ModRegistry.ESCALATOR_DRIVE.get().defaultBlockState().setValue(EscalatorDriveBlock.FACING, facing));
        BlockPos motor = pos.north();
        h.setBlock(motor, AllBlocks.CREATIVE_MOTOR.getDefaultState().setValue(DirectionalKineticBlock.FACING, Direction.SOUTH));
        if (h.getBlockEntity(motor) instanceof CreativeMotorBlockEntity m)
            m.generatedSpeed.setValue(rpm);
    }

    private static Vec3 rel(GameTestHelper h, Entity e) {
        BlockPos o = h.absolutePos(BlockPos.ZERO);
        return e.position().subtract(o.getX(), o.getY(), o.getZ());
    }

    @GameTest(template = "empty", timeoutTicks = 200)
    public static void pathDetection(GameTestHelper h) {
        buildLine(h);
        drive(h, new BlockPos(1, 1, 2), Direction.EAST, 32);
        h.runAfterDelay(5, () -> {
            if (!(h.getBlockEntity(new BlockPos(1, 1, 2)) instanceof EscalatorDriveBlockEntity be))
                throw new IllegalStateException("Kein Antrieb");
            var p = be.getPath();
            h.assertTrue(p.size() == 6, "Erwartet 6 Segmente, gefunden " + p.size());
            h.assertTrue(p.inclineCount == 3, "Erwartet 3 Rolltreppen, gefunden " + p.inclineCount);
            h.assertTrue(be.getSpeed() != 0, "Antrieb dreht sich nicht");
            h.succeed();
        });
    }

    @GameTest(template = "empty", timeoutTicks = 200)
    public static void carriesUp(GameTestHelper h) {
        buildLine(h);
        drive(h, new BlockPos(1, 1, 2), Direction.EAST, 64);
        Entity stand = h.spawn(EntityType.ARMOR_STAND, new Vec3(1.5, 2.3, 2.5));
        h.succeedWhen(() -> {
            Vec3 r = rel(h, stand);
            h.assertTrue(r.y > 5.2 && r.x > 5.0, "noch unterwegs: " + r);
        });
    }

    @GameTest(template = "empty", timeoutTicks = 200)
    public static void carriesDownReversed(GameTestHelper h) {
        buildLine(h);
        drive(h, new BlockPos(1, 1, 2), Direction.EAST, -64);
        Entity stand = h.spawn(EntityType.ARMOR_STAND, new Vec3(6.5, 5.3, 2.5));
        h.succeedWhen(() -> {
            Vec3 r = rel(h, stand);
            h.assertTrue(r.y < 2.5 && r.x < 2.0, "noch unterwegs: " + r);
        });
    }

    @GameTest(template = "empty", timeoutTicks = 200)
    public static void driveAtTopGoesDown(GameTestHelper h) {
        buildLine(h);
        drive(h, new BlockPos(6, 4, 2), Direction.WEST, 64);
        Entity stand = h.spawn(EntityType.ARMOR_STAND, new Vec3(6.5, 5.3, 2.5));
        h.succeedWhen(() -> {
            Vec3 r = rel(h, stand);
            h.assertTrue(r.y < 2.5 && r.x < 2.0, "noch unterwegs: " + r);
        });
    }

    private static BlockState half(SegmentType type, de.draketsx.escalators.content.SlopeHalf half) {
        Block b = ModRegistry.ALL_SEGMENT_BLOCKS.stream().map(r -> (Block) r.get())
                .filter(x -> x instanceof EscalatorSegmentBlock s && s.getSegmentType() == type && s.getMaterial() == SegmentMaterial.STEEL)
                .findFirst().orElseThrow();
        return b.defaultBlockState().setValue(EscalatorSegmentBlock.FACING, Direction.EAST).setValue(HalfSlopeSegmentBlock.HALF, half);
    }

    /** Flache Steigung: Podest -> 2 Paare (2 Bloecke hoch) -> Podest. */
    private static void buildHalfLine(GameTestHelper h, SegmentType type) {
        var L = de.draketsx.escalators.content.SlopeHalf.LOWER;
        var U = de.draketsx.escalators.content.SlopeHalf.UPPER;
        h.setBlock(new BlockPos(1, 2, 2), walkway(Direction.EAST));
        h.setBlock(new BlockPos(2, 2, 2), half(type, L));
        h.setBlock(new BlockPos(3, 2, 2), half(type, U));
        h.setBlock(new BlockPos(4, 3, 2), half(type, L));
        h.setBlock(new BlockPos(5, 3, 2), half(type, U));
        h.setBlock(new BlockPos(6, 4, 2), walkway(Direction.EAST));
    }

    @GameTest(template = "empty", timeoutTicks = 200)
    public static void gentleEscalatorCarriesUp(GameTestHelper h) {
        buildHalfLine(h, SegmentType.GENTLE_ESCALATOR);
        drive(h, new BlockPos(1, 1, 2), Direction.EAST, 64);
        Entity stand = h.spawn(EntityType.ARMOR_STAND, new Vec3(1.5, 2.3, 2.5));
        h.succeedWhen(() -> {
            Vec3 r = rel(h, stand);
            h.assertTrue(r.y > 4.2 && r.x > 6.0, "noch unterwegs: " + r);
        });
    }

    @GameTest(template = "empty", timeoutTicks = 200)
    public static void rampCarriesDown(GameTestHelper h) {
        buildHalfLine(h, SegmentType.RAMP);
        drive(h, new BlockPos(1, 1, 2), Direction.EAST, -64);
        Entity stand = h.spawn(EntityType.ARMOR_STAND, new Vec3(6.5, 4.3, 2.5));
        h.succeedWhen(() -> {
            Vec3 r = rel(h, stand);
            h.assertTrue(r.y < 2.5 && r.x < 2.0, "noch unterwegs: " + r);
        });
    }

    @GameTest(template = "empty", timeoutTicks = 120)
    public static void redstoneStops(GameTestHelper h) {
        buildLine(h);
        drive(h, new BlockPos(1, 1, 2), Direction.EAST, 64);
        h.setBlock(new BlockPos(0, 1, 2), net.minecraft.world.level.block.Blocks.REDSTONE_BLOCK);
        Entity stand = h.spawn(EntityType.ARMOR_STAND, new Vec3(1.5, 2.3, 2.5));
        h.runAfterDelay(100, () -> {
            Vec3 r = rel(h, stand);
            h.assertTrue(r.x < 2.0, "trotz Not-Halt bewegt: " + r);
            h.succeed();
        });
    }

    @GameTest(template = "empty", timeoutTicks = 200)
    public static void autoModeStartsWithRider(GameTestHelper h) {
        buildLine(h);
        drive(h, new BlockPos(1, 1, 2), Direction.EAST, 64);
        h.setBlock(new BlockPos(1, 1, 2), h.getBlockState(new BlockPos(1, 1, 2)).setValue(EscalatorDriveBlock.AUTO, true));
        Entity stand = h.spawn(EntityType.ARMOR_STAND, new Vec3(1.5, 2.3, 2.5));
        h.runAfterDelay(15, () -> {
            int signal = h.getBlockState(new BlockPos(1, 1, 2)).getAnalogOutputSignal(h.getLevel(), h.absolutePos(new BlockPos(1, 1, 2)));
            h.assertTrue(signal >= 1, "Comparator-Signal fehlt: " + signal);
        });
        h.succeedWhen(() -> {
            Vec3 r = rel(h, stand);
            h.assertTrue(r.y > 5.2 && r.x > 5.0, "noch unterwegs: " + r);
        });
    }

    @GameTest(template = "empty", timeoutTicks = 200)
    public static void itemsHandedToChest(GameTestHelper h) {
        buildLine(h);
        drive(h, new BlockPos(1, 1, 2), Direction.EAST, 64);
        h.setBlock(new BlockPos(7, 5, 2), net.minecraft.world.level.block.Blocks.CHEST);
        Entity item = h.spawnItem(net.minecraft.world.item.Items.IRON_INGOT, 1.5f, 2.3f, 2.5f);
        item.setDeltaMovement(Vec3.ZERO);
        h.succeedWhen(() -> h.assertContainerContains(new BlockPos(7, 5, 2), net.minecraft.world.item.Items.IRON_INGOT));
    }

    @GameTest(template = "empty", timeoutTicks = 200)
    public static void plannerBuildsLineAndIndicatorsSwitch(GameTestHelper h) {
        var player = h.makeMockPlayer();
        player.getAbilities().instabuild = true;
        var err = de.draketsx.escalators.content.EscalatorPlannerItem.build(h.getLevel(), player,
                h.absolutePos(new BlockPos(1, 2, 2)), h.absolutePos(new BlockPos(7, 5, 2)));
        h.assertTrue(err == null, "Planer-Fehler: " + (err == null ? "" : err.getString()));
        h.assertBlockPresent(ModRegistry.ESCALATOR.get(), new BlockPos(2, 2, 2));
        h.assertBlockPresent(ModRegistry.ESCALATOR.get(), new BlockPos(4, 4, 2));
        drive(h, new BlockPos(1, 1, 2), Direction.EAST, 64);
        h.setBlock(new BlockPos(1, 2, 1), ModRegistry.INDICATOR.get());
        h.setBlock(new BlockPos(7, 5, 3), ModRegistry.INDICATOR.get());
        Entity stand = h.spawn(EntityType.ARMOR_STAND, new Vec3(1.5, 2.3, 2.5));
        h.runAfterDelay(30, () -> {
            var sig = de.draketsx.escalators.content.EscalatorIndicatorBlock.SIGNAL;
            h.assertTrue(h.getBlockState(new BlockPos(1, 2, 1)).getValue(sig) == de.draketsx.escalators.content.IndicatorSignal.GO, "Einstieg nicht gruen");
            h.assertTrue(h.getBlockState(new BlockPos(7, 5, 3)).getValue(sig) == de.draketsx.escalators.content.IndicatorSignal.STOP, "Ausstieg nicht rot");
        });
        h.succeedWhen(() -> {
            Vec3 r = rel(h, stand);
            h.assertTrue(r.y > 5.2 && r.x > 6.0, "noch unterwegs: " + r);
        });
    }

    @GameTest(template = "empty", timeoutTicks = 100)
    public static void dyeAndGlassApplyToWholeLine(GameTestHelper h) {
        buildLine(h);
        var player = h.makeMockPlayer();
        player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.RED_DYE));
        h.useBlock(new BlockPos(3, 3, 2), player);
        player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.GLASS_PANE));
        h.useBlock(new BlockPos(3, 3, 2), player);
        for (BlockPos p : new BlockPos[]{new BlockPos(1, 2, 2), new BlockPos(2, 2, 2), new BlockPos(4, 4, 2), new BlockPos(6, 5, 2)}) {
            BlockState s = h.getBlockState(p);
            h.assertTrue(s.getValue(EscalatorSegmentBlock.HANDRAIL) == net.minecraft.world.item.DyeColor.RED, "nicht gefaerbt: " + p);
            h.assertTrue(s.getValue(EscalatorSegmentBlock.GLASS), "kein Glas: " + p);
        }
        h.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 200)
    public static void itemsRide(GameTestHelper h) {
        buildLine(h);
        drive(h, new BlockPos(1, 1, 2), Direction.EAST, 64);
        Entity item = h.spawnItem(net.minecraft.world.item.Items.IRON_INGOT, 1.5f, 2.3f, 2.5f);
        item.setDeltaMovement(Vec3.ZERO);
        h.succeedWhen(() -> {
            Vec3 r = rel(h, item);
            h.assertTrue(r.y > 5.2 && r.x > 5.0, "Item noch unterwegs: " + r);
        });
    }
}
