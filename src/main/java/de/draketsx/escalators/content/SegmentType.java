package de.draketsx.escalators.content;

/** Bauform eines Segments. */
public enum SegmentType {
    /** Ebenes Laufband. */
    WALKWAY("walkway", false, false, true, true),
    /** Klassische Rolltreppe, 1 Block hoch pro Block (45°). */
    ESCALATOR("escalator", true, false, false, true),
    /** Flache Rolltreppe: 1 Block hoch auf 2 Bloecke, belegt 2 Bloecke. */
    GENTLE_ESCALATOR("gentle_escalator", true, true, false, true),
    /** Schraeges Laufband (Rampe ohne Stufen): 1 Block hoch auf 2 Bloecke, belegt 2 Bloecke. */
    RAMP("ramp", false, true, false, true),
    /** Podest mit Kammplatte: eben, feststehende Oberflaeche – die Stufen verschwinden darunter. */
    LANDING("landing", false, false, true, false);

    public final String id;
    /** Zeigt Stufen statt Lamellen. */
    public final boolean steps;
    /** Halbe Steigung, zweiteilig. */
    public final boolean half;
    /** Eben (Hoehe 4 px). */
    public final boolean flat;
    /** Oberflaeche laeuft sichtbar mit. */
    public final boolean moving;

    SegmentType(String id, boolean steps, boolean half, boolean flat, boolean moving) {
        this.id = id;
        this.steps = steps;
        this.half = half;
        this.flat = flat;
        this.moving = moving;
    }
}
