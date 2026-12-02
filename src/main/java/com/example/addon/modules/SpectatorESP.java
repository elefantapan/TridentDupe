package com.example.spectator.modules;

import com.example.spectator.SpectatorAddon;
import com.example.spectator.SpectatorUtils;
import meteordevelopment.meteorclient.events.render.Render3DEvent;
import meteordevelopment.meteorclient.renderer.ShapeMode;
import meteordevelopment.meteorclient.settings.*;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.meteorclient.utils.render.RenderUtils;
import meteordevelopment.meteorclient.utils.render.color.SettingColor;
import meteordevelopment.orbit.EventHandler;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.util.Mth;

public class SpectatorESP extends Module {
    private final SettingGroup sgGeneral = settings.getDefaultGroup();

    private final Setting<ShapeMode> shapeMode = sgGeneral.add(new EnumSetting.Builder<ShapeMode>()
        .name("shape-mode").description("How the box is drawn.")
        .defaultValue(ShapeMode.Both).build());

    private final Setting<SettingColor> sideColor = sgGeneral.add(new ColorSetting.Builder()
        .name("side-color").description("Box fill color.")
        .defaultValue(new SettingColor(255, 80, 80, 40)).build());

    private final Setting<SettingColor> lineColor = sgGeneral.add(new ColorSetting.Builder()
        .name("line-color").description("Box outline / tracer color.")
        .defaultValue(new SettingColor(255, 80, 80, 255)).build());

    private final Setting<Boolean> tracers = sgGeneral.add(new BoolSetting.Builder()
        .name("tracers").description("Draw a line to each spectator.")
        .defaultValue(true).build());

    private final Setting<Double> maxDistance = sgGeneral.add(new DoubleSetting.Builder()
        .name("max-distance").description("Max render distance (0 = unlimited).")
        .defaultValue(0).min(0).sliderMax(256).build());

    public SpectatorESP() {
        super(SpectatorAddon.CATEGORY, "spectator-esp", "Draws a box (and optional tracer) around players in spectator mode.");
    }

    @EventHandler
    private void onRender3D(Render3DEvent event) {
        if (mc.level == null || mc.player == null) return;

        for (AbstractClientPlayer p : SpectatorUtils.getSpectatorEntities()) {
            if (maxDistance.get() > 0 && mc.player.distanceTo(p) > maxDistance.get()) continue;

            double x = Mth.lerp(event.tickDelta, p.xOld, p.getX());
            double y = Mth.lerp(event.tickDelta, p.yOld, p.getY());
            double z = Mth.lerp(event.tickDelta, p.zOld, p.getZ());
            double w = p.getBbWidth() / 2.0;
            double h = p.getBbHeight();

            event.renderer.box(x - w, y, z - w, x + w, y + h, z + w,
                sideColor.get(), lineColor.get(), shapeMode.get(), 0);

            if (tracers.get()) {
                event.renderer.line(RenderUtils.center.x, RenderUtils.center.y, RenderUtils.center.z,
                    x, y + h / 2.0, z, lineColor.get());
            }
        }
    }
}
