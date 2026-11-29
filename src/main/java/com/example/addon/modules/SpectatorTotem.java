package com.example.addon.modules;

import meteordevelopment.meteorclient.events.render.Render2DEvent;
import meteordevelopment.meteorclient.events.world.TickEvent;
import meteordevelopment.meteorclient.settings.EnumSetting;
import meteordevelopment.meteorclient.settings.Setting;
import meteordevelopment.meteorclient.systems.hud.HudRenderer;
import meteordevelopment.meteorclient.systems.modules.Categories;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.meteorclient.utils.render.color.Color;
import meteordevelopment.orbit.EventHandler;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.world.level.GameType;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

public class SpectatorTotem extends Module {
    public enum AlertMode {
        Nearby,
        SpectatorChange,
        Both
    }

    private static final long ALERT_DURATION_MS = 5000;

    private final Setting<AlertMode> mode = settings.getDefaultGroup().add(
        new EnumSetting.Builder<AlertMode>()
            .name("mode")
            .description("Nearby alerts, spectator-mode change alerts, or both.")
            .defaultValue(AlertMode.Both)
            .build()
    );

    private final List<Alert> alerts = new ArrayList<>();
    private final Set<UUID> nearbyLastTick = new HashSet<>();
    private final Set<UUID> spectatorsLastTick = new HashSet<>();

    public SpectatorTotem() {
        super(
            Categories.Render,
            "spectator-totem",
            "Shows animated alerts when spectators are nearby or enter spectator mode."
        );
    }

    @Override
    public void onActivate() {
        alerts.clear();
        nearbyLastTick.clear();
        spectatorsLastTick.clear();
        refreshKnownSpectators();
    }

    @Override
    public void onDeactivate() {
        alerts.clear();
        nearbyLastTick.clear();
        spectatorsLastTick.clear();
    }

    @EventHandler
    private void onTick(TickEvent.Pre event) {
        if (mc.level == null || mc.player == null || mc.getConnection() == null) return;

        long now = System.currentTimeMillis();

        if (mode.get() == AlertMode.Nearby || mode.get() == AlertMode.Both) {
            Set<UUID> nearbyNow = new HashSet<>();

            double maxDistance = mc.options.getEffectiveRenderDistance() * 16.0;
            double maxDistanceSq = maxDistance * maxDistance;

            for (AbstractClientPlayer player : mc.level.players()) {
                if (player == mc.player || !player.isSpectator()) continue;
                if (mc.player.distanceToSqr(player) > maxDistanceSq) continue;

                UUID id = player.getUUID();
                nearbyNow.add(id);

                if (!nearbyLastTick.contains(id)) {
                    addAlert(id, player.getName().getString(), AlertMode.Nearby, now);
                }
            }

            nearbyLastTick.clear();
            nearbyLastTick.addAll(nearbyNow);
        }

        if (mode.get() == AlertMode.SpectatorChange || mode.get() == AlertMode.Both) {
            Set<UUID> spectatorNow = new HashSet<>();

            for (PlayerInfo info : mc.getConnection().getOnlinePlayers()) {
                if (info.getGameMode() != GameType.SPECTATOR) continue;

                UUID id = info.getProfile().id();
                spectatorNow.add(id);

                if (!spectatorsLastTick.contains(id)) {
                    addAlert(id, info.getProfile().name(), AlertMode.SpectatorChange, now);
                }
            }

            spectatorsLastTick.clear();
            spectatorsLastTick.addAll(spectatorNow);
        } else {
            refreshKnownSpectators();
        }

        alerts.removeIf(alert -> now - alert.createdAt > ALERT_DURATION_MS);
    }

    private void refreshKnownSpectators() {
        spectatorsLastTick.clear();

        if (mc.getConnection() == null) return;

        for (PlayerInfo info : mc.getConnection().getOnlinePlayers()) {
            if (info.getGameMode() == GameType.SPECTATOR) {
                spectatorsLastTick.add(info.getProfile().id());
            }
        }
    }

    private void addAlert(UUID id, String name, AlertMode alertMode, long now) {
        alerts.removeIf(alert -> alert.id.equals(id));
        alerts.add(new Alert(id, name, alertMode, now));
    }

    @EventHandler
    private void onRender2D(Render2DEvent event) {
        if (alerts.isEmpty()) return;

        long now = System.currentTimeMillis();
        Alert alert = alerts.get(alerts.size() - 1);

        double age = (now - alert.createdAt) / (double) ALERT_DURATION_MS;
        double scale;

        if (age < 0.18) {
            double t = age / 0.18;
            scale = 0.65 + 0.55 * (1.0 - Math.pow(1.0 - t, 3));
        } else {
            double t = Math.min(1.0, (age - 0.18) / 0.82);
            scale = 1.20 - 0.20 * t;
        }

        HudRenderer renderer = HudRenderer.INSTANCE;
        renderer.begin(event.graphics);

        String title = alert.mode == AlertMode.Nearby
            ? alert.name + " is watching"
            : alert.name + " is in spectator";

        int avatarSize = (int) (48 * scale);
        int textWidth = (int) renderer.textWidth(title, true);
        int cardWidth = Math.max(220, textWidth + 32);
        int cardHeight = avatarSize + 48;

        int x = (event.screenWidth - cardWidth) / 2;
        int y = (event.screenHeight - cardHeight) / 2;

        renderer.quad(
            x,
            y,
            cardWidth,
            cardHeight,
            new Color(20, 16, 30, 220)
        );

        AbstractClientPlayer player = findLoadedPlayer(alert.id);

        if (player != null) {
            int portraitX = event.screenWidth / 2 - avatarSize / 2;

            renderer.entity(
                player,
                portraitX,
                y + 5,
                avatarSize,
                avatarSize,
                0,
                0
            );
        }

        renderer.text(
            title,
            event.screenWidth / 2.0 - textWidth / 2.0,
            y + avatarSize + 14,
            new Color(255, 255, 255),
            true
        );

        renderer.end();
    }

    private AbstractClientPlayer findLoadedPlayer(UUID id) {
        if (mc.level == null) return null;

        for (AbstractClientPlayer player : mc.level.players()) {
            if (player.getUUID().equals(id)) {
                return player;
            }
        }

        return null;
    }

    private static class Alert {
        private final UUID id;
        private final String name;
        private final AlertMode mode;
        private final long createdAt;

        private Alert(UUID id, String name, AlertMode mode, long createdAt) {
            this.id = id;
            this.name = name;
            this.mode = mode;
            this.createdAt = createdAt;
        }
    }
}
