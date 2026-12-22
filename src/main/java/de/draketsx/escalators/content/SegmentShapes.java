package de.draketsx.escalators.content;

import net.minecraft.core.Direction;
import net.minecraft.world.phys.shapes.BooleanOp;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

import java.util.HashMap;
import java.util.Map;

/**
 * Kollisionsformen der Segmente. Alle Formen werden einmal im kanonischen Rahmen
 * (bergauf = +Z / Sueden, "links" = +X) gebaut, gedreht und zwischengespeichert.
 *
 * Oberflaechenhoehen (Pixel) im kanonischen Rahmen, z = 0..16:
 *   Laufband:              4
 *   Rolltreppe (45°):      4 .. 20
 *   halbe Steigung unten:  4 .. 12
 *   halbe Steigung oben:  12 .. 20
 */
final class SegmentShapes {
    private static final Map<String, VoxelShape> CACHE = new HashMap<>();

    static VoxelShape get(Direction facing, SegmentType type, SlopeHalf half, Rails rails) {
        String key = facing + "/" + type + "/" + half + "/" + rails;
        synchronized (CACHE) {
            return CACHE.computeIfAbsent(key, k -> build(facing, type, half, rails));
        }
    }

    /** Oberflaechenhoehe in Pixeln an der Stelle z (Pixel) im kanonischen Rahmen. */
    static double surface(SegmentType type, SlopeHalf half, double z) {
        if (type.flat) return 4;
        if (!type.half) return 4 + z;
        return (half == SlopeHalf.UPPER ? 12 : 4) + z / 2;
    }

    private static VoxelShape build(Direction d, SegmentType type, SlopeHalf half, Rails rails) {
        VoxelShape shape;
        if (type.flat) {
            shape = box(d, 0, 0, 0, 16, 4, 16);
        } else {
            // 8 feine Stufen a 2 px: gleitet nahezu stufenlos (Step-Height reicht locker)
            shape = Shapes.empty();
            for (int j = 0; j < 8; j++) {
                double top = Math.ceil(surface(type, half, 2 * j + 2));
                shape = Shapes.joinUnoptimized(shape, box(d, 0, 0, 2 * j, 16, top, 2 * j + 2), BooleanOp.OR);
            }
        }
        double railTop = type.flat ? 22 : (type.half ? (half == SlopeHalf.UPPER ? 30 : 24) : 26);
        if (rails.left)
            shape = Shapes.joinUnoptimized(shape, box(d, 14, 0, 0, 16, railTop, 16), BooleanOp.OR);
        if (rails.right)
            shape = Shapes.joinUnoptimized(shape, box(d, 0, 0, 0, 2, railTop, 16), BooleanOp.OR);
        return shape.optimize();
    }

    /** Box in Pixeln im kanonischen Rahmen, gedreht auf die Richtung d. */
    private static VoxelShape box(Direction d, double x1, double y1, double z1, double x2, double y2, double z2) {
        double[] a = rot(d, x1 / 16, z1 / 16);
        double[] b = rot(d, x2 / 16, z2 / 16);
        return Shapes.box(Math.min(a[0], b[0]), y1 / 16, Math.min(a[1], b[1]),
                Math.max(a[0], b[0]), y2 / 16, Math.max(a[1], b[1]));
    }

    /** Dreht einen Punkt (x,z) vom kanonischen Rahmen (vorwaerts = Sueden) in Richtung d. */
    static double[] rot(Direction d, double x, double z) {
        return switch (d) {
            case EAST -> new double[]{z, 1 - x};
            case NORTH -> new double[]{1 - x, 1 - z};
            case WEST -> new double[]{1 - z, x};
            default -> new double[]{x, z};
        };
    }

    private SegmentShapes() {}
}
