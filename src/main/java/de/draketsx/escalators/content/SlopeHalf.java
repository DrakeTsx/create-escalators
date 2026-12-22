package de.draketsx.escalators.content;

import net.minecraft.util.StringRepresentable;

/** Untere/obere Haelfte eines zweiteiligen Segments mit halber Steigung. */
public enum SlopeHalf implements StringRepresentable {
    LOWER("lower"), UPPER("upper");

    private final String name;

    SlopeHalf(String name) {
        this.name = name;
    }

    @Override
    public String getSerializedName() {
        return name;
    }
}
