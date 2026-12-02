package com.example.spectator;

import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.world.level.GameType;

import java.util.ArrayList;
import java.util.List;

import static meteordevelopment.meteorclient.MeteorClient.mc;

public class SpectatorUtils {
    public static boolean isSpectator(PlayerInfo info) {
        return info != null && info.getGameMode() == GameType.SPECTATOR;
    }

    /** Everyone in the tab list who is in spectator mode (excluding you). */
    public static List<PlayerInfo> getSpectators() {
        List<PlayerInfo> out = new ArrayList<>();
        ClientPacketListener conn = mc.getConnection();
        if (conn == null || mc.player == null) return out;

        for (PlayerInfo info : conn.getOnlinePlayers()) {
            if (!isSpectator(info)) continue;
            if (info.getProfile().id().equals(mc.player.getUUID())) continue;
            out.add(info);
        }
        return out;
    }

    /** Spectators that are actually loaded as entities (needed for boxes / distance). */
    public static List<AbstractClientPlayer> getSpectatorEntities() {
        List<AbstractClientPlayer> out = new ArrayList<>();
        ClientPacketListener conn = mc.getConnection();
        if (conn == null || mc.level == null || mc.player == null) return out;

        for (AbstractClientPlayer p : mc.level.players()) {
            if (p == mc.player) continue;
            if (isSpectator(conn.getPlayerInfo(p.getUUID()))) out.add(p);
        }
        return out;
    }
}
