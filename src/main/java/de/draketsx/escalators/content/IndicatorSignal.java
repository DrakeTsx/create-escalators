package de.draketsx.escalators.content;

import net.minecraft.util.StringRepresentable;

/** Anzeige der Leuchtsaeule. */
public enum IndicatorSignal implements StringRepresentable {
    OFF("off"), GO("go"), STOP("stop");

    private final String name;

    IndicatorSignal(String name) {
        this.name = name;
    }

    @Override
    public String getSerializedName() {
        return name;
    }
}
