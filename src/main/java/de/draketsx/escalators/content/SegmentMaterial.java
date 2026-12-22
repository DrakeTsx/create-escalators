package de.draketsx.escalators.content;

/** Materialvarianten der Segmente (nur Optik). */
public enum SegmentMaterial {
    STEEL("steel", ""), ANDESITE("andesite", "andesite_"), BRASS("brass", "brass_"), COPPER("copper", "copper_");

    public final String name;
    /** Praefix der Block-ID; Edelstahl ohne Praefix (kompatibel zu 0.1/0.2). */
    public final String prefix;

    SegmentMaterial(String name, String prefix) {
        this.name = name;
        this.prefix = prefix;
    }
}
