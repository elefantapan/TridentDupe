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
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Set;
import java.util.UUID;

public class SpectatorTotem extends Module {
    public enum AlertMode {
        Nearby,
        SpectatorChange,
        Both
    }

    private static final long ALERT_DURATION_MS = 2600;

    private final Setting<AlertMode> mode = settings.getDefaultGroup().add(new EnumSetting.Builder<AlertMode>()
        .name("mode")
        .description("Nearby alerts, spectator-mode change alerts, or both.")
        .defaultValue(AlertMode.Both)
        .build()
    );

    private final List<Alert> alerts = new ArrayList<>();
    private final Set<UUID> nearbyLastTick = new HashSet<>();
    private final Set<UUID> spectatorsLastTick = new HashSet<>();

    public SpectatorTotem() {
        super(Categories.Render, "spectator-totem", "Shows animated alerts when spectators are nearby or enter spectator mode.");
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
        double pop = age < 0.18 ? 0.65 + age * 2.7 : 1.14 - Math.min(1.0, (age - 0.18) / 0.82) * 0.14;

        HudRenderer renderer = HudRenderer.INSTANCE;
        renderer.begin(event.graphics);

        String title = alert.mode == AlertMode.Nearby
            ? alert.name + " is watching"
            : alert.name + " is in spectator";

        double textWidth = renderer.textWidth(title, true);
        int cardWidth = (int) Math.max(220, textWidth + 92);
        int cardHeight = 58;
        int x = (event.screenWidth - cardWidth) / 2;
        int y = event.screenHeight / 3;

        renderer.quad(x, y, x + cardWidth, y + cardHeight, new Color(20, 16, 30, 220));
        renderer.item(new ItemStack(Items.TOTEM_OF_UNDYING), x + 10, y + 10, (float) pop, true);

        AbstractClientPlayer player = findLoadedPlayer(alert.id);
        if (player != null) {
            renderer.entity(player, x + 48, y + 4, 42, 50, (float) pop, event.tickDelta);
        }

        renderer.text(title, x + 96, y + 22, new Color(255, 255, 255), true);
        renderer.end();
    }

    private AbstractClientPlayer findLoadedPlayer(UUID id) {
        if (mc.level == null) return null;
        for (AbstractClientPlayer player : mc.level.players()) {
            if (player.getUUID().equals(id)) return player;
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
