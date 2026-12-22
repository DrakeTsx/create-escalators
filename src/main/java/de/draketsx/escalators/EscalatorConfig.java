package de.draketsx.escalators;

import net.minecraftforge.common.ForgeConfigSpec;

/** Server config (wird automatisch an Clients synchronisiert). */
public final class EscalatorConfig {
    public static final ForgeConfigSpec SPEC;
    public static final ForgeConfigSpec.IntValue MAX_SEGMENTS;
    public static final ForgeConfigSpec.DoubleValue MAX_SPEED;
    public static final ForgeConfigSpec.DoubleValue RPM_PER_BLOCK_PER_TICK;
    public static final ForgeConfigSpec.DoubleValue STRESS_BASE;
    public static final ForgeConfigSpec.DoubleValue STRESS_PER_WALKWAY;
    public static final ForgeConfigSpec.DoubleValue STRESS_PER_STEP;
    public static final ForgeConfigSpec.BooleanValue MOVE_MOBS;
    public static final ForgeConfigSpec.BooleanValue MOVE_ITEMS;
    public static final ForgeConfigSpec.IntValue RESCAN_INTERVAL;

    static {
        ForgeConfigSpec.Builder b = new ForgeConfigSpec.Builder();
        b.push("escalators");
        MAX_SEGMENTS = b.comment("Maximale Anzahl Segmente pro Antrieb / max segments per drive")
                .defineInRange("maxSegments", 64, 2, 256);
        MAX_SPEED = b.comment("Hoechstgeschwindigkeit in Bloecken pro Tick / max speed in blocks per tick")
                .defineInRange("maxSpeed", 0.25, 0.01, 1.0);
        RPM_PER_BLOCK_PER_TICK = b.comment("Wie viele RPM einem Block pro Tick entsprechen / RPM equal to 1 block per tick")
                .defineInRange("rpmPerBlockPerTick", 320.0, 16.0, 4096.0);
        STRESS_BASE = b.comment("Grund-Stress des Antriebs (SU pro RPM)").defineInRange("stressBase", 1.0, 0.0, 64.0);
        STRESS_PER_WALKWAY = b.comment("Stress pro Laufband-Segment (SU pro RPM)").defineInRange("stressPerWalkway", 0.125, 0.0, 16.0);
        STRESS_PER_STEP = b.comment("Stress pro Rolltreppen-Segment (SU pro RPM)").defineInRange("stressPerEscalator", 0.25, 0.0, 16.0);
        MOVE_MOBS = b.comment("Mobs werden befoerdert / mobs are moved").define("moveMobs", true);
        MOVE_ITEMS = b.comment("Items werden befoerdert / items are moved").define("moveItems", true);
        RESCAN_INTERVAL = b.comment("Wie oft (Ticks) der Antrieb seine Strecke neu prueft / path rescan interval in ticks")
                .defineInRange("rescanInterval", 20, 5, 200);
        b.pop();
        SPEC = b.build();
    }

    /** Liefert den Wert oder einen Standard, falls die Config (z. B. clientseitig vor dem Sync) noch nicht geladen ist. */
    public static <T> T get(ForgeConfigSpec.ConfigValue<T> value, T fallback) {
        try {
            return SPEC.isLoaded() ? value.get() : fallback;
        } catch (Exception e) {
            return fallback;
        }
    }

    private EscalatorConfig() {}
}
