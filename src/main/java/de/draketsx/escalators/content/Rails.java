package de.draketsx.escalators.content;

import net.minecraft.util.StringRepresentable;

/** Welche Seiten eine Balustrade haben. LEFT/RIGHT aus Sicht der Blockausrichtung. */
public enum Rails implements StringRepresentable {
    BOTH("both", true, true), LEFT("left", true, false), RIGHT("right", false, true), NONE("none", false, false);

    private final String name;
    public final boolean left, right;

    Rails(String name, boolean left, boolean right) {
        this.name = name;
        this.left = left;
        this.right = right;
    }

    public Rails next() {
        return values()[(ordinal() + 1) % values().length];
    }

    @Override
    public String getSerializedName() {
        return name;
    }
}
