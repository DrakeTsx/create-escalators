package de.draketsx.escalators.content;

import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
import de.draketsx.escalators.EscalatorConfig;
import de.draketsx.escalators.client.ClientMover;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;

import java.util.List;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.ItemHandlerHelper;

/**
 * Herzstueck der Mod. Pro Rolltreppe/Laufband genau EINE Block-Entity.
 *
 * Servertauglichkeit:
 *  - Spieler werden ausschliesslich auf ihrem eigenen Client bewegt (Client ist bei Spielerbewegung
 *    autoritativ) -> kein Rubber-Banding, keine Korrektur-Pakete, keine eigenen Netzwerkpakete.
 *  - Mobs werden auf dem Server bewegt, Items auf beiden Seiten (flüssige Darstellung).
 *  - Eine einzige Entity-Abfrage pro Tick und Antrieb, nur wenn er laeuft.
 *  - Die Strecke wird nur alle {@code rescanInterval} Ticks neu gescannt.
 */
public class EscalatorDriveBlockEntity extends KineticBlockEntity {
    private EscalatorPath path;
    private int rescanTimer;
    /** 0..1: Anteil der Nenngeschwindigkeit (sanftes An- und Abfahren). */
    private float factor = 0f, prevFactor = 0f;
    /** Jemand auf oder direkt vor der Strecke (Server berechnet, an Clients synchronisiert). */
    private boolean occupied;
    /** Mitfahrende fuer den Comparator. */
    private int riders;
    private int sensorTimer;
    /** Clientseitig aufsummierter Weg fuer die Stufen-Animation. */
    private double travel, prevTravel;
    private static final float RAMP_PER_TICK = 0.05f;

    public EscalatorDriveBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    public EscalatorPath getPath() {
        if (path == null) rescan();
        return path;
    }

    /** Fuer Vorschau-Welten (Ponder): Strecke sofort neu bestimmen. Guenstig, max. maxSegments Abfragen. */
    public void refreshPath() {
        rescan();
    }

    public Direction getDirection() {
        return getBlockState().getValue(EscalatorDriveBlock.FACING);
    }

    /** Geschwindigkeit in Bloecken pro Tick, positiv = in FACING-Richtung. */
    public double getLinearSpeed() {
        float rpm = getSpeed();
        if (rpm == 0) return 0;
        double div = EscalatorConfig.get(EscalatorConfig.RPM_PER_BLOCK_PER_TICK, 320.0);
        double max = EscalatorConfig.get(EscalatorConfig.MAX_SPEED, 0.25);
        double v = rpm / div;
        return Math.max(-max, Math.min(max, v));
    }

    /** Tatsaechliche Geschwindigkeit inkl. Automatik und Not-Halt. */
    public double getEffectiveSpeed() {
        return getLinearSpeed() * factor;
    }

    private float targetFactor() {
        BlockState state = getBlockState();
        if (state.getValue(EscalatorDriveBlock.POWERED)) return 0;
        if (state.getValue(EscalatorDriveBlock.AUTO) && !occupied) return 0;
        return 1;
    }

    public double getRenderTravel(float partialTicks) {
        return prevTravel + (travel - prevTravel) * partialTicks;
    }

    public int getRiderSignal() {
        return Math.min(15, riders);
    }

    /** Sensor: alle 10 Ticks Mitfahrende zaehlen und pruefen, ob jemand in der Naehe ist. */
    private void updateSensor() {
        if (--sensorTimer > 0) return;
        sensorTimer = 10;
        int count = 0;
        boolean near = false;
        if (!path.isEmpty()) {
            AABB detect = path.bounds.inflate(1.5, 0, 1.5);
            for (Entity e : level.getEntities((Entity) null, detect, e -> e.isAlive() && !e.isSpectator()
                    && (e instanceof LivingEntity || e instanceof ItemEntity))) {
                if (e instanceof ItemEntity) {
                    if (path.find(e) != null) { near = true; count++; }
                    continue;
                }
                near = true;
                if (path.find(e) != null) count++;
            }
        }
        if (count != riders) {
            riders = count;
            level.updateNeighbourForOutputSignal(worldPosition, getBlockState().getBlock());
        }
        if (near != occupied) {
            occupied = near;
            sendData();
        }
    }

    /**
     * Leuchtsaeulen neben beiden Enden schalten: Einstieg gruen, Ausstieg rot, Stillstand aus.
     * Pro Ende werden nur 5 Positionen geprueft.
     */
    private void updateIndicators() {
        if (path.isEmpty()) return;
        double v = getLinearSpeed();
        boolean running = v != 0 && !getBlockState().getValue(EscalatorDriveBlock.POWERED);
        EscalatorPath.Segment first = path.segments.get(0), last = path.segments.get(path.size() - 1);
        Direction d = path.direction;
        IndicatorSignal atFirst = !running ? IndicatorSignal.OFF : v > 0 ? IndicatorSignal.GO : IndicatorSignal.STOP;
        IndicatorSignal atLast = !running ? IndicatorSignal.OFF : v > 0 ? IndicatorSignal.STOP : IndicatorSignal.GO;
        setIndicators(first.pos(), d.getOpposite(), atFirst);
        setIndicators(last.pos(), d, atLast);
    }

    private void setIndicators(BlockPos end, Direction outward, IndicatorSignal signal) {
        Direction side = outward.getClockWise();
        BlockPos ahead = end.relative(outward);
        for (BlockPos p : new BlockPos[]{end.relative(side), end.relative(side, -1),
                ahead.relative(side), ahead.relative(side, -1), ahead.relative(side, 2), ahead.relative(side, -2)}) {
            BlockState s = level.getBlockState(p);
            if (s.getBlock() instanceof EscalatorIndicatorBlock && s.getValue(EscalatorIndicatorBlock.SIGNAL) != signal)
                level.setBlock(p, s.setValue(EscalatorIndicatorBlock.SIGNAL, signal), Block.UPDATE_CLIENTS);
        }
    }

    private void rescan() {
        if (level == null) {
            path = EscalatorPath.EMPTY;
            return;
        }
        int max = EscalatorConfig.get(EscalatorConfig.MAX_SEGMENTS, 64);
        EscalatorPath fresh = EscalatorPath.scan(level, worldPosition, getDirection(), max);
        boolean changed = path == null || !fresh.sameAs(path);
        int oldFlats = path == null ? -1 : path.flatCount, oldIncl = path == null ? -1 : path.inclineCount;
        path = fresh;
        if (changed && !level.isClientSide && (oldFlats != fresh.flatCount || oldIncl != fresh.inclineCount)) {
            // Stress-Last an die Laenge anpassen
            if (hasNetwork())
                getOrCreateNetwork().updateStressFor(this, calculateStressApplied());
        }
    }

    @Override
    public void tick() {
        super.tick();
        if (level == null) return;
        if (path == null || --rescanTimer <= 0) {
            rescan();
            rescanTimer = EscalatorConfig.get(EscalatorConfig.RESCAN_INTERVAL, 20);
            if (!level.isClientSide)
                updateIndicators();
        }
        if (!level.isClientSide)
            updateSensor();

        prevFactor = factor;
        float target = targetFactor();
        if (getBlockState().getValue(EscalatorDriveBlock.POWERED)) factor = 0; // Not-Halt: sofort
        else if (factor < target) factor = Math.min(target, factor + RAMP_PER_TICK);
        else if (factor > target) factor = Math.max(target, factor - RAMP_PER_TICK);
        double v = getEffectiveSpeed();
        prevTravel = travel;
        travel = (travel + v) % 1024.0;
        if (Math.abs(travel - prevTravel) > 512) prevTravel = travel - v;

        if (path.isEmpty() || v == 0) return;

        if (level.isClientSide) {
            DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientMover.tickLocalPlayer(this, v));
            if (EscalatorConfig.get(EscalatorConfig.MOVE_ITEMS, true))
                for (ItemEntity item : level.getEntitiesOfClass(ItemEntity.class, path.bounds))
                    moveEntity(item, v);
            return;
        }

        boolean mobs = EscalatorConfig.get(EscalatorConfig.MOVE_MOBS, true);
        boolean items = EscalatorConfig.get(EscalatorConfig.MOVE_ITEMS, true);
        if (!mobs && !items) return;
        List<Entity> entities = level.getEntities((Entity) null, path.bounds, e ->
                !(e instanceof Player) && e.isAlive() && !e.isPassenger() && !e.isSpectator()
                        && ((mobs && e instanceof LivingEntity) || (items && e instanceof ItemEntity)));
        for (Entity e : entities) {
            moveEntity(e, v);
            if (e instanceof ItemEntity item && item.isAlive())
                tryHandOver(item, v);
        }
    }

    /**
     * Items, die am Ende der Strecke ankommen, an ein Inventar dahinter uebergeben
     * (Trichter, Rutsche, Depot, Foerderband, Kiste ...). Erst auf Hoehe des Ausstiegs, dann einen Block tiefer.
     */
    private void tryHandOver(ItemEntity item, double v) {
        EscalatorPath.Segment end = v > 0 ? path.segments.get(path.size() - 1) : path.segments.get(0);
        EscalatorPath.Segment seg = path.find(item);
        if (seg == null || !seg.pos().equals(end.pos())) return;
        Direction out = v > 0 ? path.direction : path.direction.getOpposite();
        double along = (item.getX() - (end.pos().getX() + 0.5)) * out.getStepX() + (item.getZ() - (end.pos().getZ() + 0.5)) * out.getStepZ();
        if (along < 0.2) return;
        for (BlockPos target : new BlockPos[]{end.pos().relative(out), end.pos().relative(out).below()}) {
            BlockEntity be = level.getBlockEntity(target);
            if (be == null) continue;
            IItemHandler handler = be.getCapability(ForgeCapabilities.ITEM_HANDLER, out.getOpposite()).orElse(null);
            if (handler == null) handler = be.getCapability(ForgeCapabilities.ITEM_HANDLER, Direction.UP).orElse(null);
            if (handler == null) continue;
            ItemStack rest = ItemHandlerHelper.insertItemStacked(handler, item.getItem().copy(), false);
            if (rest.isEmpty()) item.discard();
            else item.setItem(rest);
            return;
        }
    }

    /** Bewegt eine Entity, wenn sie auf einem Segment dieser Strecke steht. */
    public boolean moveEntity(Entity e, double v) {
        if (!e.onGround() || e.noPhysics) return false;
        EscalatorPath.Segment seg = path.find(e);
        if (seg == null) return false;
        Direction d = path.direction;
        Vec3 horizontal = new Vec3(d.getStepX() * v, 0, d.getStepZ() * v);
        double vertical = v * seg.slope();
        if (vertical > 0) {
            // erst anheben, dann vorwaerts: gleitet sauber die Stufen hoch statt dagegen zu laufen
            e.move(MoverType.SELF, new Vec3(0, vertical, 0));
            moveHorizontal(e, horizontal);
        } else {
            moveHorizontal(e, horizontal);
            if (vertical < 0)
                e.move(MoverType.SELF, new Vec3(0, vertical, 0));
        }
        e.setOnGround(true);
        e.resetFallDistance();
        return true;
    }

    /**
     * Horizontal bewegen; stoesst die Entity an eine Stufenkante (Uebergang Podest -> Rolltreppe),
     * wird sie selbst um max. eine Stufe angehoben. Funktioniert so auch fuer Entities ohne Step-Height (Items).
     */
    private static void moveHorizontal(Entity e, Vec3 horizontal) {
        Vec3 before = e.position();
        e.move(MoverType.SELF, horizontal);
        if (!e.horizontalCollision) return;
        Vec3 blocked = e.position();
        e.setPos(before);
        e.move(MoverType.SELF, new Vec3(0, STEP_LIFT, 0));
        double lifted = e.getY() - before.y;
        e.move(MoverType.SELF, horizontal);
        if (e.horizontalCollision && e.position().subtract(before).horizontalDistanceSqr() <= blocked.subtract(before).horizontalDistanceSqr()) {
            e.setPos(blocked); // Anheben bringt nichts (echte Wand) -> wie vorher
            return;
        }
        e.move(MoverType.SELF, new Vec3(0, -lifted, 0));
    }

    private static final double STEP_LIFT = 0.3;

    @Override
    protected void write(CompoundTag tag, boolean clientPacket) {
        super.write(tag, clientPacket);
        tag.putBoolean("Occupied", occupied);
        tag.putInt("Riders", riders);
    }

    @Override
    protected void read(CompoundTag tag, boolean clientPacket) {
        super.read(tag, clientPacket);
        occupied = tag.getBoolean("Occupied");
        riders = tag.getInt("Riders");
    }

    @Override
    public float calculateStressApplied() {
        EscalatorPath p = level == null ? EscalatorPath.EMPTY : getPath();
        double impact = EscalatorConfig.get(EscalatorConfig.STRESS_BASE, 1.0)
                + p.flatCount * EscalatorConfig.get(EscalatorConfig.STRESS_PER_WALKWAY, 0.125)
                + p.inclineCount * EscalatorConfig.get(EscalatorConfig.STRESS_PER_STEP, 0.25);
        this.lastStressApplied = (float) impact;
        return (float) impact;
    }

    @Override
    public boolean addToGoggleTooltip(List<Component> tooltip, boolean isPlayerSneaking) {
        boolean added = super.addToGoggleTooltip(tooltip, isPlayerSneaking);
        EscalatorPath p = getPath();
        tooltip.add(Component.literal("    ").append(Component.translatable("tooltip.create_escalators.segments",
                p.inclineCount, p.flatCount)).withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.literal("    ").append(Component.translatable(getBlockState().getValue(EscalatorDriveBlock.AUTO)
                ? "message.create_escalators.mode_auto" : "message.create_escalators.mode_continuous")).withStyle(ChatFormatting.GRAY));
        if (getBlockState().getValue(EscalatorDriveBlock.POWERED))
            tooltip.add(Component.literal("    ").append(Component.translatable("tooltip.create_escalators.stopped"))
                    .withStyle(ChatFormatting.RED));
        if (p.isEmpty())
            tooltip.add(Component.literal("    ").append(Component.translatable("tooltip.create_escalators.no_path"))
                    .withStyle(ChatFormatting.GOLD));
        return true;
    }

    @Override
    public AABB getRenderBoundingBox() {
        EscalatorPath p = path;
        AABB own = new AABB(worldPosition);
        return p == null || p.isEmpty() ? own : own.minmax(p.bounds);
    }
}
