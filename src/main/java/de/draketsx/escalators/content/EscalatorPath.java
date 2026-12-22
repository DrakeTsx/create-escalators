package de.draketsx.escalators.content;

import it.unimi.dsi.fastutil.longs.Long2IntOpenHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Die vom Antrieb erkannte Strecke. Wird nur alle paar Sekunden neu aufgebaut,
 * dazwischen sind alle Abfragen O(1) ueber eine Hash-Tabelle.
 */
public final class EscalatorPath {
    public enum Kind { FLAT, UP, DOWN }

    /**
     * @param inH   Hoehe der Laufflaeche am Eintritt (in Bloecken, relativ zur Zelle)
     * @param outH  Hoehe am Austritt
     * @param steps Stufen (Rolltreppe) statt Lamellen (Laufband/Rampe)
     */
    public record Segment(BlockPos pos, Kind kind, BlockState state, double inH, double outH, boolean steps, boolean moving) {
        /** Hoehenaenderung pro Block Weg in Laufrichtung. */
        public double slope() {
            return outH - inH;
        }
    }

    private record Info(Kind kind, double inH, double outH, boolean steps, boolean moving) {}

    public static final EscalatorPath EMPTY = new EscalatorPath(Direction.SOUTH, Collections.emptyList());

    public final Direction direction;
    public final List<Segment> segments;
    public final AABB bounds;
    public final int flatCount;
    public final int inclineCount;
    private final Long2IntOpenHashMap index = new Long2IntOpenHashMap();

    private EscalatorPath(Direction direction, List<Segment> segments) {
        this.direction = direction;
        this.segments = segments;
        index.defaultReturnValue(-1);
        AABB box = null;
        int flats = 0, inclines = 0;
        for (int i = 0; i < segments.size(); i++) {
            Segment s = segments.get(i);
            index.put(s.pos.asLong(), i);
            AABB b = new AABB(s.pos);
            box = box == null ? b : box.minmax(b);
            if (s.kind == Kind.FLAT) flats++; else inclines++;
        }
        // Platz fuer stehende Entities ueber der Laufflaeche
        this.bounds = box == null ? new AABB(BlockPos.ZERO) : box.expandTowards(0, 2, 0);
        this.flatCount = flats;
        this.inclineCount = inclines;
    }

    public boolean isEmpty() {
        return segments.isEmpty();
    }

    public int size() {
        return segments.size();
    }

    /** Segment unter den Fuessen der Entity oder null. */
    public Segment find(Entity e) {
        int x = Mth.floor(e.getX()), z = Mth.floor(e.getZ());
        int y = Mth.floor(e.getY() - 0.2);
        int i = index.get(BlockPos.asLong(x, y, z));
        if (i < 0) i = index.get(BlockPos.asLong(x, y - 1, z));
        return i < 0 ? null : segments.get(i);
    }

    /**
     * Baut die Strecke ab dem Block ueber dem Antrieb in Laufrichtung d auf. Ein Nachfolger
     * passt, wenn seine Eintrittshoehe genau an die Austrittshoehe des Vorgaengers anschliesst –
     * so lassen sich Laufband, steile und flache Rolltreppe und Rampe frei kombinieren.
     */
    public static EscalatorPath scan(Level level, BlockPos drivePos, Direction d, int max) {
        List<Segment> list = new ArrayList<>();
        BlockPos pos = drivePos.above();
        BlockState state = level.getBlockState(pos);
        Info info = classify(state, d);
        while (info != null && list.size() < max) {
            list.add(new Segment(pos, info.kind, state, info.inH, info.outH, info.steps, info.moving));
            double exit = pos.getY() + info.outH;
            BlockPos ahead = pos.relative(d);
            Info nextInfo = null;
            BlockPos next = null;
            BlockState nextState = null;
            for (int dy : new int[]{0, 1, -1}) {
                BlockPos n = ahead.above(dy);
                BlockState ns = level.getBlockState(n);
                Info ni = classify(ns, d);
                if (ni != null && Math.abs(n.getY() + ni.inH - exit) < 0.01) {
                    nextInfo = ni; next = n; nextState = ns;
                    break;
                }
            }
            if (nextInfo == null) break;
            pos = next;
            state = nextState;
            info = nextInfo;
        }
        return list.isEmpty() ? EMPTY : new EscalatorPath(d, list);
    }

    private static Info classify(BlockState state, Direction d) {
        if (!(state.getBlock() instanceof EscalatorSegmentBlock seg)) return null;
        SegmentType type = seg.getSegmentType();
        if (type.flat) return new Info(Kind.FLAT, 0.25, 0.25, false, type.moving);
        Direction f = state.getValue(EscalatorSegmentBlock.FACING);
        SlopeHalf half = seg.getHalf(state);
        double low = SegmentShapes.surface(type, half, 0) / 16, high = SegmentShapes.surface(type, half, 16) / 16;
        if (f == d) return new Info(Kind.UP, low, high, type.steps, true);
        if (f == d.getOpposite()) return new Info(Kind.DOWN, high, low, type.steps, true);
        return null;
    }

    /** Vergleich, ob sich die Strecke geaendert hat (Positionen, Art und Balustraden). */
    public boolean sameAs(EscalatorPath other) {
        if (other == null || other.direction != direction || other.segments.size() != segments.size()) return false;
        for (int i = 0; i < segments.size(); i++) {
            Segment a = segments.get(i), b = other.segments.get(i);
            if (!a.pos.equals(b.pos) || a.kind != b.kind || a.state != b.state) return false;
        }
        return true;
    }
}
