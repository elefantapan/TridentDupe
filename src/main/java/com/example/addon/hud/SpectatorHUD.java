package com.example.spectator.hud;

import com.example.spectator.SpectatorUtils;
import meteordevelopment.meteorclient.settings.*;
import meteordevelopment.meteorclient.systems.hud.Hud;
import meteordevelopment.meteorclient.systems.hud.HudElement;
import meteordevelopment.meteorclient.systems.hud.HudElementInfo;
import meteordevelopment.meteorclient.systems.hud.HudRenderer;
import meteordevelopment.meteorclient.utils.render.color.Color;
import meteordevelopment.meteorclient.utils.render.color.SettingColor;
import net.minecraft.client.multiplayer.PlayerInfo;

import java.util.List;

public class SpectatorHud extends HudElement {
    public static final HudElementInfo<SpectatorHud> INFO = new HudElementInfo<>(
        Hud.GROUP, "spectator-hud", "Lists everyone currently in spectator mode.", SpectatorHud::new);

    private final SettingGroup sgGeneral = settings.getDefaultGroup();

    private final Setting<Double> scale = sgGeneral.add(new DoubleSetting.Builder()
        .name("scale").description("Text scale.").defaultValue(1).min(0.5).sliderRange(0.5, 3).build());

    private final Setting<SettingColor> accent = sgGeneral.add(new ColorSetting.Builder()
        .name("accent-color").description("Header / accent color.")
        .defaultValue(new SettingColor(255, 80, 80, 255)).build());

    private final Setting<SettingColor> background = sgGeneral.add(new ColorSetting.Builder()
        .name("background").description("Background color.")
        .defaultValue(new SettingColor(15, 15, 20, 170)).build());

    private final Setting<SettingColor> textColor = sgGeneral.add(new ColorSetting.Builder()
        .name("text-color").description("Name color.")
        .defaultValue(new SettingColor(255, 255, 255, 255)).build());

    private final Setting<Boolean> showWhenEmpty = sgGeneral.add(new BoolSetting.Builder()
        .name("show-when-empty").description("Keep the box visible with no spectators.")
        .defaultValue(true).build());

    public SpectatorHud() {
        super(INFO);
    }

    @Override
    public void render(HudRenderer renderer) {
        double s = scale.get();
        List<PlayerInfo> specs = SpectatorUtils.getSpectators();

        String title = "Spectators [" + specs.size() + "]";
        double lineH = renderer.textHeight(true, s) + 2 * s;
        double pad = 4 * s;

        double width = renderer.textWidth(title, true, s);
        for (PlayerInfo i : specs) width = Math.max(width, renderer.textWidth("• " + i.getProfile().name(), true, s));
        width += pad * 2;
        double height = pad * 2 + lineH + (specs.isEmpty() ? (showWhenEmpty.get() ? lineH : 0) : specs.size() * lineH);

        setSize(width, height);

        if (specs.isEmpty() && !showWhenEmpty.get() && !isInEditor()) return;

        double x = this.x, y = this.y;
        renderer.quad(x, y, width, height, background.get());
        renderer.quad(x, y, width, 2 * s, accent.get());           // top accent bar
        renderer.quad(x, y + pad + lineH - 1 * s, width, 1 * s, accent.get()); // header underline

        double ty = y + pad;
        renderer.text(title, x + pad, ty, accent.get(), true, s);
        ty += lineH + 1 * s;

        if (specs.isEmpty()) {
            renderer.text("none", x + pad, ty, new Color(150, 150, 150), true, s);
            return;
        }
        for (PlayerInfo i : specs) {
            renderer.text("• " + i.getProfile().name(), x + pad, ty, textColor.get(), true, s);
            ty += lineH;
        }
    }
}
