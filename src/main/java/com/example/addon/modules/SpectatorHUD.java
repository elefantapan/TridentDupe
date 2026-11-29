
package com.example.addon.modules;

import com.example.addon.AddonTemplate;
import meteordevelopment.meteorclient.systems.hud.HudElement;
import meteordevelopment.meteorclient.systems.hud.HudElementInfo;
import meteordevelopment.meteorclient.systems.hud.HudRenderer;
import meteordevelopment.meteorclient.utils.render.color.Color;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.world.level.GameType;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

public class SpectatorHUD extends HudElement {
    public static final HudElementInfo<SpectatorHUD> INFO =
        new HudElementInfo<>(
            AddonTemplate.HUD_GROUP,
            "spectator-list",
            "Displays players currently listed in spectator mode.",
            SpectatorHUD::new
        );

    private static final Color TITLE_COLOR = new Color(210, 150, 255);
    private static final Color PLAYER_COLOR = new Color(255, 255, 255);
    private static final Color MUTED_COLOR = new Color(170, 170, 170);

    public SpectatorHUD() {
        super(INFO);
    }

    @Override
    public void render(HudRenderer renderer) {
        List<String> names = new ArrayList<>();

        Minecraft minecraft = Minecraft.getInstance();

        if (minecraft.getConnection() != null) {
            for (PlayerInfo info : minecraft.getConnection().getOnlinePlayers()) {
                if (info.getGameMode() == GameType.SPECTATOR) {
                    names.add(info.getProfile().name());
                }
            }
        }

        names.sort(Comparator.naturalOrder());

        double width = renderer.textWidth(
            "Spectators (" + names.size() + ")", true
        );

        for (String name : names) {
            width = Math.max(width, renderer.textWidth(name, true));
        }

        if (names.isEmpty()) {
            width = Math.max(width, renderer.textWidth("None detected", true));
        }

        double height = renderer.textHeight(true) * (names.size() + 1) + 3;
        setSize(width, height);

        double drawY = y;

        renderer.text(
            "Spectators (" + names.size() + ")",
            x, drawY, TITLE_COLOR, true
        );

        drawY += renderer.textHeight(true) + 3;

        if (names.isEmpty()) {
            renderer.text("None detected", x, drawY, MUTED_COLOR, true);
            return;
        }

        for (String name : names) {
            renderer.text(name, x, drawY, PLAYER_COLOR, true);
            drawY += renderer.textHeight(true) + 2;
        }
    }
}
