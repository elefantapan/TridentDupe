package com.example.addon.modules;

import meteordevelopment.meteorclient.events.render.Render2DEvent;
import meteordevelopment.meteorclient.systems.hud.HudRenderer;
import meteordevelopment.meteorclient.systems.modules.Categories;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.meteorclient.utils.render.color.Color;
import meteordevelopment.orbit.EventHandler;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.world.level.GameType;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

public class SpectatorHUD extends Module {
    private static final Color TITLE_COLOR = new Color(210, 150, 255);
    private static final Color PLAYER_COLOR = new Color(255, 255, 255);
    private static final Color MUTED_COLOR = new Color(170, 170, 170);

    public SpectatorHUD() {
        super(Categories.Render, "spectator-hud", "Displays the online players currently listed in spectator mode.");
    }

    @EventHandler
    private void onRender2D(Render2DEvent event) {
        if (mc.getConnection() == null) return;

        List<String> names = new ArrayList<>();
        for (PlayerInfo info : mc.getConnection().getOnlinePlayers()) {
            if (info.getGameMode() == GameType.SPECTATOR) {
                names.add(info.getProfile().name());
            }
        }
        names.sort(Comparator.naturalOrder());

        HudRenderer renderer = HudRenderer.INSTANCE;
        renderer.begin(event.graphics);

        double x = 8;
        double y = 8;
        renderer.text("Spectators (" + names.size() + ")", x, y, TITLE_COLOR, true);
        y += renderer.textHeight() + 3;

        if (names.isEmpty()) {
            renderer.text("None detected", x, y, MUTED_COLOR, true);
        } else {
            for (String name : names) {
                renderer.text(name, x, y, PLAYER_COLOR, true);
                y += renderer.textHeight() + 2;
            }
        }

        renderer.end();
    }
}
