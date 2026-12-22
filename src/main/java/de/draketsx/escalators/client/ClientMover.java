package de.draketsx.escalators.client;

import de.draketsx.escalators.content.EscalatorDriveBlockEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;

/** Bewegt nur den eigenen Spieler – der Client ist fuer die Spielerposition zustaendig. */
public final class ClientMover {
    public static void tickLocalPlayer(EscalatorDriveBlockEntity be, double v) {
        LocalPlayer p = Minecraft.getInstance().player;
        if (p == null || p.level() != be.getLevel()) return;
        if (p.isSpectator() || p.getAbilities().flying || p.isPassenger() || p.isFallFlying()) return;
        if (!be.getPath().bounds.intersects(p.getBoundingBox())) return;
        be.moveEntity(p, v);
    }

    private ClientMover() {}
}
