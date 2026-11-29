package com.example.addon.modules;

import meteordevelopment.meteorclient.events.render.Render3DEvent;
import meteordevelopment.meteorclient.settings.BoolSetting;
import meteordevelopment.meteorclient.settings.DoubleSetting;
import meteordevelopment.meteorclient.settings.Setting;
import meteordevelopment.meteorclient.settings.SettingGroup;
import meteordevelopment.meteorclient.systems.modules.Categories;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.meteorclient.utils.render.color.Color;
import meteordevelopment.orbit.EventHandler;
import net.minecraft.client.player.AbstractClientPlayer;

public class SpectatorESP extends Module {
    private final SettingGroup sgGeneral = settings.getDefaultGroup();

    private final Setting<Boolean> tracers = sgGeneral.add(new BoolSetting.Builder()
        .name("tracers")
        .description("Draws tracer lines to spectator players.")
        .defaultValue(true)
        .build()
    );

    private final Setting<Boolean> boxes = sgGeneral.add(new BoolSetting.Builder()
        .name("boxes")
        .description("Draws an outline around spectator players.")
        .defaultValue(true)
        .build()
    );

    private final Setting<Double> range = sgGeneral.add(new DoubleSetting.Builder()
        .name("range")
        .description("Maximum distance at which spectators are highlighted.")
        .defaultValue(128)
        .min(8)
        .sliderMax(512)
        .build()
    );

    private static final Color SPECTATOR_COLOR = new Color(190, 90, 255, 255);

    public SpectatorESP() {
        super(Categories.Render, "spectator-esp", "Highlights spectator players with optional tracers.");
    }

    @EventHandler
    private void onRender3D(Render3DEvent event) {
        if (mc.level == null || mc.player == null) return;

        double maxDistanceSq = range.get() * range.get();

        for (AbstractClientPlayer player : mc.level.players()) {
            if (player == mc.player || !player.isSpectator()) continue;
            if (mc.player.distanceToSqr(player) > maxDistanceSq) continue;

            if (boxes.get()) {
                var box = player.getBoundingBox();
                event.renderer.boxLines(
                    box.minX - event.offsetX, box.minY - event.offsetY, box.minZ - event.offsetZ,
                    box.maxX - event.offsetX, box.maxY - event.offsetY, box.maxZ - event.offsetZ,
                    SPECTATOR_COLOR, 0
                );
            }

            if (tracers.get()) {
                event.renderer.line(
                    0, 0, 0,
                    player.getX() - event.offsetX,
                    player.getY() + player.getBbHeight() * 0.5 - event.offsetY,
                    player.getZ() - event.offsetZ,
                    SPECTATOR_COLOR
                );
            }
        }
    }
}
