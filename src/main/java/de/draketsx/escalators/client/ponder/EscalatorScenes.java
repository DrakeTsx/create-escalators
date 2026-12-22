package de.draketsx.escalators.client.ponder;

import com.simibubi.create.AllItems;
import com.simibubi.create.foundation.ponder.CreateSceneBuilder;
import de.draketsx.escalators.content.EscalatorSegmentBlock;
import de.draketsx.escalators.content.Rails;
import net.createmod.catnip.math.Pointing;
import net.createmod.ponder.api.PonderPalette;
import net.createmod.ponder.api.scene.SceneBuilder;
import net.createmod.ponder.api.scene.SceneBuildingUtil;
import net.createmod.ponder.api.scene.Selection;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/**
 * Ponder-Szenen. Die Texte hier sind die englischen Standardtexte; die deutschen
 * stehen in de_de.json unter create_escalators.ponder.&lt;szene&gt;.text_N (Reihenfolge beachten!).
 */
public final class EscalatorScenes {

    /** Aufbau einer Rolltreppe: Antrieb, Podeste, Rolltreppen, Antrieb, Richtung. */
    public static void building(SceneBuilder builder, SceneBuildingUtil util) {
        CreateSceneBuilder scene = new CreateSceneBuilder(builder);
        scene.title("escalator_building", "Building Escalators");
        scene.configureBasePlate(0, 0, 8);
        scene.scaleSceneView(0.8f);
        scene.showBasePlate();
        scene.idle(10);

        BlockPos drive = util.grid().at(1, 1, 3);
        Selection power = util.select().fromTo(1, 1, 1, 1, 1, 3);
        // Segmente erst entfernen, damit der Antrieb sie nicht schon vor dem Einblenden zeichnet
        Selection segments = util.select().position(1, 2, 3).add(util.select().position(2, 2, 3))
                .add(util.select().position(3, 3, 3)).add(util.select().position(4, 4, 3))
                .add(util.select().fromTo(5, 5, 3, 6, 5, 3));
        scene.world().setBlocks(segments, Blocks.AIR.defaultBlockState(), false);

        scene.world().showSection(util.select().position(drive), Direction.DOWN);
        scene.idle(10);
        scene.overlay().showText(80) // text_1
                .text("The Escalator Drive goes below the lower landing. The direction you face while placing it is the direction of the line")
                .pointAt(util.vector().blockSurface(drive, Direction.WEST))
                .placeNearTarget()
                .attachKeyFrame();
        scene.idle(90);

        scene.world().restoreBlocks(util.select().position(1, 2, 3));
        scene.world().showSection(util.select().position(1, 2, 3), Direction.DOWN);
        scene.idle(10);
        scene.overlay().showText(70) // text_2
                .text("Directly above it goes the first segment, usually a Moving Walkway as boarding landing")
                .pointAt(util.vector().topOf(1, 2, 3).subtract(0, 0.75, 0))
                .placeNearTarget()
                .attachKeyFrame();
        scene.idle(80);

        scene.world().restoreBlocks(util.select().position(2, 2, 3));
        scene.world().showSection(util.select().position(2, 2, 3), Direction.DOWN);
        scene.idle(6);
        scene.world().restoreBlocks(util.select().position(3, 3, 3));
        scene.world().showSection(util.select().position(3, 3, 3), Direction.DOWN);
        scene.idle(6);
        scene.world().restoreBlocks(util.select().position(4, 4, 3));
        scene.world().showSection(util.select().position(4, 4, 3), Direction.DOWN);
        scene.idle(10);
        scene.overlay().showText(80) // text_3
                .text("Escalator segments are placed diagonally. They face uphill when placed, sneak while placing to flip them")
                .pointAt(util.vector().centerOf(3, 3, 3))
                .placeNearTarget()
                .attachKeyFrame();
        scene.idle(90);

        scene.world().restoreBlocks(util.select().fromTo(5, 5, 3, 6, 5, 3));
        scene.world().showSection(util.select().fromTo(5, 1, 3, 6, 5, 3), Direction.DOWN);
        scene.idle(10);
        scene.overlay().showText(60) // text_4
                .text("At the top, Moving Walkways form the exit landing")
                .pointAt(util.vector().topOf(6, 5, 3).subtract(0, 0.75, 0))
                .placeNearTarget();
        scene.idle(70);

        scene.world().showSection(util.select().fromTo(1, 1, 1, 1, 1, 2), Direction.SOUTH);
        scene.idle(10);
        scene.world().setKineticSpeed(power, 32);
        scene.overlay().showText(80) // text_5
                .text("Connect a shaft to the side of the drive. Faster rotation means a faster escalator")
                .pointAt(util.vector().blockSurface(drive, Direction.NORTH))
                .placeNearTarget()
                .attachKeyFrame();
        scene.idle(60);

        scene.world().createItemEntity(util.vector().centerOf(1, 2, 3), Vec3.ZERO, new ItemStack(Items.IRON_INGOT));
        scene.idle(20);
        scene.overlay().showText(70) // text_6
                .text("Players, mobs and items standing on it ride along")
                .pointAt(util.vector().centerOf(3, 3, 3))
                .placeNearTarget();
        scene.idle(80);

        scene.world().setKineticSpeed(power, -32);
        scene.overlay().showText(80) // text_7
                .colored(PonderPalette.BLUE)
                .text("Reversing the rotation makes it run downwards")
                .pointAt(util.vector().blockSurface(drive, Direction.NORTH))
                .placeNearTarget()
                .attachKeyFrame();
        scene.idle(90);
        scene.markAsFinished();
    }

    /** Breite Rolltreppen, Balustraden per Schraubenschluessel, Brille. */
    public static void rails(SceneBuilder builder, SceneBuildingUtil util) {
        CreateSceneBuilder scene = new CreateSceneBuilder(builder);
        scene.title("escalator_rails", "Balustrades and Side-by-Side Escalators");
        scene.configureBasePlate(0, 0, 8);
        scene.scaleSceneView(0.8f);
        scene.showBasePlate();
        scene.idle(5);

        Selection power = util.select().fromTo(1, 1, 2, 1, 1, 4);
        scene.world().showSection(util.select().fromTo(0, 1, 2, 7, 6, 4), Direction.DOWN);
        scene.world().setKineticSpeed(power, 32);
        scene.idle(15);

        scene.overlay().showText(70) // text_1
                .text("Escalators can be built side by side. Drives next to each other pass the rotation on")
                .pointAt(util.vector().blockSurface(util.grid().at(1, 1, 4), Direction.WEST))
                .placeNearTarget()
                .attachKeyFrame();
        scene.idle(80);

        Selection north = util.select().fromTo(1, 2, 3, 6, 5, 3);
        Selection south = util.select().fromTo(1, 2, 4, 6, 5, 4);
        Vec3 click = util.vector().topOf(3, 3, 3);
        scene.overlay().showControls(click, Pointing.DOWN, 40).rightClick().withItem(AllItems.WRENCH.asStack());
        scene.idle(10);
        scene.world().modifyBlocks(north, s -> s.hasProperty(EscalatorSegmentBlock.RAILS) ? s.setValue(EscalatorSegmentBlock.RAILS, Rails.LEFT) : s, false);
        scene.world().modifyBlocks(south, s -> s.hasProperty(EscalatorSegmentBlock.RAILS) ? s.setValue(EscalatorSegmentBlock.RAILS, Rails.RIGHT) : s, false);
        scene.idle(10);
        scene.overlay().showText(90) // text_2
                .text("Right-click a segment with a Wrench to cycle its balustrades: both, left, right or none")
                .pointAt(click)
                .placeNearTarget()
                .attachKeyFrame();
        scene.idle(100);

        BlockPos drive = util.grid().at(1, 1, 3);
        scene.overlay().showControls(util.vector().blockSurface(drive, Direction.WEST), Pointing.LEFT, 50).withItem(AllItems.GOGGLES.asStack());
        scene.overlay().showText(80) // text_3
                .text("With Engineer's Goggles, the drive shows how many segments it has detected")
                .pointAt(util.vector().blockSurface(drive, Direction.WEST))
                .placeNearTarget()
                .attachKeyFrame();
        scene.idle(90);
        scene.markAsFinished();
    }

    /** Materialien, Handlauf-Farbe, Glas und Licht. */
    public static void styles(SceneBuilder builder, SceneBuildingUtil util) {
        CreateSceneBuilder scene = new CreateSceneBuilder(builder);
        scene.title("escalator_styles", "Escalator Styles");
        scene.configureBasePlate(0, 0, 8);
        scene.scaleSceneView(0.8f);
        scene.showBasePlate();
        scene.idle(5);
        scene.world().showSection(util.select().fromTo(0, 1, 1, 7, 6, 5), Direction.DOWN);
        scene.world().setKineticSpeed(util.select().fromTo(1, 1, 1, 1, 1, 5), 24);
        scene.idle(15);

        scene.overlay().showText(70) // text_1
                .text("Escalators and Walkways come in Steel, Andesite, Brass and Copper")
                .pointAt(util.vector().topOf(3, 3, 3))
                .placeNearTarget()
                .attachKeyFrame();
        scene.idle(80);

        style(scene, util, 4, new ItemStack(Items.RED_DYE),
                s -> s.setValue(EscalatorSegmentBlock.HANDRAIL, net.minecraft.world.item.DyeColor.RED),
                "Right-click with a Dye to colour the handrail of the whole line"); // text_2
        style(scene, util, 2, new ItemStack(Items.GLASS_PANE),
                s -> s.setValue(EscalatorSegmentBlock.GLASS, true),
                "A Glass Pane switches the whole line to glass balustrades and back"); // text_3
        style(scene, util, 5, new ItemStack(Items.GLOWSTONE_DUST),
                s -> s.setValue(EscalatorSegmentBlock.LIT, true),
                "Glowstone Dust switches the lighting below the handrail on and off"); // text_4
        scene.markAsFinished();
    }

    private static void style(CreateSceneBuilder scene, SceneBuildingUtil util, int z, ItemStack item,
                              java.util.function.UnaryOperator<net.minecraft.world.level.block.state.BlockState> change, String text) {
        Vec3 click = util.vector().topOf(3, 3, z);
        scene.overlay().showControls(click, Pointing.DOWN, 40).rightClick().withItem(item);
        scene.idle(10);
        scene.world().modifyBlocks(util.select().fromTo(1, 2, z, 6, 5, z),
                s -> s.getBlock() instanceof EscalatorSegmentBlock ? change.apply(s) : s, false);
        scene.overlay().showText(70).text(text).pointAt(click).placeNearTarget().attachKeyFrame();
        scene.idle(80);
    }

    /** Flache Rolltreppe und schraeges Laufband. */
    public static void shapes(SceneBuilder builder, SceneBuildingUtil util) {
        CreateSceneBuilder scene = new CreateSceneBuilder(builder);
        scene.title("escalator_shapes", "Gentle Escalators and Inclined Walkways");
        scene.configureBasePlate(0, 0, 8);
        scene.scaleSceneView(0.8f);
        scene.showBasePlate();
        scene.idle(5);
        scene.world().showSection(util.select().fromTo(0, 1, 0, 7, 5, 7), Direction.DOWN);
        scene.world().setKineticSpeed(util.select().fromTo(1, 1, 1, 1, 1, 5), 32);
        scene.idle(15);
        scene.overlay().showText(80) // text_1
                .text("Gentle Escalators and Inclined Walkways rise one block over two blocks")
                .pointAt(util.vector().topOf(3, 2, 2))
                .placeNearTarget()
                .attachKeyFrame();
        scene.idle(90);
        scene.overlay().showOutline(PonderPalette.GREEN, "pair", util.select().fromTo(2, 2, 5, 3, 2, 5), 70);
        scene.overlay().showText(70) // text_2
                .text("Each item places a pair of two blocks. Sneak while placing to build downhill")
                .pointAt(util.vector().topOf(2, 2, 5))
                .placeNearTarget()
                .attachKeyFrame();
        scene.idle(80);
        scene.overlay().showText(80) // text_3
                .text("All shapes can be combined freely in one line, as long as the heights connect")
                .pointAt(util.vector().topOf(6, 4, 2))
                .placeNearTarget();
        scene.idle(90);
        scene.markAsFinished();
    }

    /** Betriebsarten, Not-Halt, Comparator, Item-Uebergabe. */
    public static void functions(SceneBuilder builder, SceneBuildingUtil util) {
        CreateSceneBuilder scene = new CreateSceneBuilder(builder);
        scene.title("escalator_functions", "Operating Modes, Redstone and Comparators");
        scene.configureBasePlate(0, 0, 8);
        scene.scaleSceneView(0.8f);
        scene.showBasePlate();
        scene.idle(5);
        BlockPos drive = util.grid().at(1, 1, 3);
        Selection power = util.select().fromTo(1, 1, 1, 1, 1, 3);
        scene.world().showSection(util.select().fromTo(0, 1, 0, 7, 6, 7), Direction.DOWN);
        scene.world().setKineticSpeed(power, 32);
        scene.idle(15);

        Vec3 driveSide = util.vector().blockSurface(drive, Direction.WEST);
        scene.overlay().showControls(driveSide, Pointing.LEFT, 40).rightClick().withItem(AllItems.WRENCH.asStack());
        scene.idle(10);
        scene.world().modifyBlock(drive, s -> s.setValue(de.draketsx.escalators.content.EscalatorDriveBlock.AUTO, true), false);
        scene.overlay().showText(70) // text_1
                .text("Use a Wrench on the drive to switch between continuous and automatic mode")
                .pointAt(driveSide).placeNearTarget().attachKeyFrame();
        scene.idle(80);
        scene.overlay().showText(70) // text_2
                .text("In automatic mode it only runs while someone stands on or next to the line")
                .pointAt(util.vector().topOf(1, 2, 3)).placeNearTarget();
        scene.idle(80);
        scene.world().modifyBlock(drive, s -> s.setValue(de.draketsx.escalators.content.EscalatorDriveBlock.AUTO, false), false);

        BlockPos lever = util.grid().at(0, 1, 3);
        scene.world().setBlock(lever, Blocks.LEVER.defaultBlockState()
                .setValue(net.minecraft.world.level.block.LeverBlock.FACE, net.minecraft.world.level.block.state.properties.AttachFace.FLOOR)
                .setValue(net.minecraft.world.level.block.LeverBlock.FACING, Direction.EAST), false);
        scene.world().showSection(util.select().position(lever), Direction.DOWN);
        scene.idle(15);
        scene.world().toggleRedstonePower(util.select().position(lever));
        scene.world().modifyBlock(drive, s -> s.setValue(de.draketsx.escalators.content.EscalatorDriveBlock.POWERED, true), false);
        scene.effects().indicateRedstone(lever);
        scene.overlay().showText(70) // text_3
                .colored(PonderPalette.RED)
                .text("A redstone signal at the drive stops the escalator immediately")
                .pointAt(util.vector().centerOf(lever)).placeNearTarget().attachKeyFrame();
        scene.idle(80);
        scene.world().toggleRedstonePower(util.select().position(lever));
        scene.world().modifyBlock(drive, s -> s.setValue(de.draketsx.escalators.content.EscalatorDriveBlock.POWERED, false), false);
        scene.idle(10);

        BlockPos comparator = util.grid().at(1, 1, 4);
        scene.world().setBlock(comparator, Blocks.COMPARATOR.defaultBlockState()
                .setValue(net.minecraft.world.level.block.ComparatorBlock.FACING, Direction.NORTH), false);
        scene.world().showSection(util.select().position(comparator), Direction.DOWN);
        scene.idle(10);
        scene.world().toggleRedstonePower(util.select().position(comparator));
        scene.overlay().showText(70) // text_4
                .text("A Comparator reads how many are riding at the moment")
                .pointAt(util.vector().topOf(comparator)).placeNearTarget().attachKeyFrame();
        scene.idle(80);

        scene.overlay().showText(80) // text_5
                .text("Items arriving at the end are passed into inventories such as chests, chutes or belts")
                .pointAt(util.vector().topOf(6, 5, 3).subtract(0, 0.75, 0)).placeNearTarget().attachKeyFrame();
        scene.idle(90);
        scene.markAsFinished();
    }

    /** Bau-Assistent, Kammplatten und Fahrtrichtungsanzeige. */
    public static void tools(SceneBuilder builder, SceneBuildingUtil util) {
        CreateSceneBuilder scene = new CreateSceneBuilder(builder);
        scene.title("escalator_tools", "Planner, Comb Plates and Indicators");
        scene.configureBasePlate(0, 0, 8);
        scene.scaleSceneView(0.8f);
        scene.showBasePlate();
        scene.idle(5);
        Selection line = util.select().position(1, 2, 3).add(util.select().position(2, 2, 3))
                .add(util.select().position(3, 3, 3)).add(util.select().position(4, 4, 3))
                .add(util.select().fromTo(5, 5, 3, 6, 5, 3));
        scene.world().setBlocks(line, Blocks.AIR.defaultBlockState(), false);
        scene.world().showSection(util.select().fromTo(0, 1, 0, 7, 4, 7), Direction.DOWN);
        scene.idle(15);

        ItemStack planner = new ItemStack(de.draketsx.escalators.ModRegistry.PLANNER.get());
        scene.overlay().showControls(util.vector().topOf(1, 1, 3), Pointing.DOWN, 30).rightClick().withItem(planner);
        scene.idle(35);
        scene.overlay().showControls(util.vector().topOf(6, 4, 3), Pointing.DOWN, 30).rightClick().withItem(planner);
        scene.idle(15);
        scene.world().restoreBlocks(line);
        scene.world().modifyBlock(util.grid().at(1, 2, 3), s -> de.draketsx.escalators.ModRegistry.ALL_SEGMENT_BLOCKS.stream()
                .map(r -> r.get()).filter(b -> b.getSegmentType() == de.draketsx.escalators.content.SegmentType.LANDING
                        && b.getMaterial() == de.draketsx.escalators.content.SegmentMaterial.STEEL)
                .findFirst().map(b -> b.defaultBlockState().setValue(EscalatorSegmentBlock.FACING, Direction.EAST)).orElse(s), false);
        scene.world().modifyBlock(util.grid().at(5, 5, 3), s -> de.draketsx.escalators.ModRegistry.ALL_SEGMENT_BLOCKS.stream()
                .map(r -> r.get()).filter(b -> b.getSegmentType() == de.draketsx.escalators.content.SegmentType.LANDING
                        && b.getMaterial() == de.draketsx.escalators.content.SegmentMaterial.STEEL)
                .findFirst().map(b -> b.defaultBlockState().setValue(EscalatorSegmentBlock.FACING, Direction.WEST)).orElse(s), false);
        scene.world().showSection(line, Direction.DOWN);
        scene.world().setKineticSpeed(util.select().fromTo(1, 1, 1, 1, 1, 3), 32);
        scene.overlay().showText(80) // text_1
                .text("With the Escalator Planner, right-click the ground at both ends to build the whole line at once")
                .pointAt(util.vector().centerOf(3, 3, 3)).placeNearTarget().attachKeyFrame();
        scene.idle(90);
        scene.overlay().showText(80) // text_2
                .text("Comb Plate Landings stay still. The steps disappear below them like on a real escalator")
                .pointAt(util.vector().topOf(1, 2, 3).subtract(0, 0.75, 0)).placeNearTarget().attachKeyFrame();
        scene.idle(90);
        BlockPos indicator = util.grid().at(1, 2, 2);
        scene.world().setBlock(indicator, de.draketsx.escalators.ModRegistry.INDICATOR.get().defaultBlockState()
                .setValue(de.draketsx.escalators.content.EscalatorIndicatorBlock.FACING, Direction.WEST)
                .setValue(de.draketsx.escalators.content.EscalatorIndicatorBlock.SIGNAL, de.draketsx.escalators.content.IndicatorSignal.GO), false);
        scene.world().showSection(util.select().position(indicator), Direction.DOWN);
        scene.idle(10);
        scene.overlay().showText(80) // text_3
                .colored(PonderPalette.GREEN)
                .text("Direction Indicators next to the ends show an arrow at the entry and a no-entry sign at the exit")
                .pointAt(util.vector().centerOf(indicator)).placeNearTarget().attachKeyFrame();
        scene.idle(90);
        scene.markAsFinished();
    }

    private EscalatorScenes() {}
}
