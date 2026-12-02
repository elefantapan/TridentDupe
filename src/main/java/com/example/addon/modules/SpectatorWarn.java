package com.example.spectator.modules;

import com.example.spectator.SpectatorAddon;
import com.example.spectator.SpectatorUtils;
import meteordevelopment.meteorclient.events.game.GameLeftEvent;
import meteordevelopment.meteorclient.events.render.Render2DEvent;
import meteordevelopment.meteorclient.events.world.TickEvent;
import meteordevelopment.meteorclient.settings.*;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.orbit.EventHandler;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.resources.PlayerSkin;
import net.minecraft.client.gui.components.PlayerFaceRenderer;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.sounds.SoundEvents;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

/**
 * Elder-guardian style jumpscare, but with the spectator's player head.
 * NOTE: this is a screen overlay that imitates the guardian apparition (it does not
 * hook the real mining fatigue particle) - simplest thing that works for a beta.
 */
public class SpectatorWarn extends Module {
    private final SettingGroup sgGeneral = settings.getDefaultGroup();
    private final SettingGroup sgTriggers = settings.createGroup("Triggers");

    private final Setting<Boolean> onSwitch = sgTriggers.add(new BoolSetting.Builder()
        .name("on-switch").description("Warn when someone switches into spectator mode.")
        .defaultValue(true).build());

    private final Setting<Boolean> onClose = sgTriggers.add(new BoolSetting.Builder()
        .name("on-close").description("Warn when a spectator comes within range (same detection as Spectator ESP).")
        .defaultValue(true).build());

    private final Setting<Double> distance = sgTriggers.add(new DoubleSetting.Builder()
        .name("distance").description("Range in blocks for on-close.")
        .defaultValue(16).min(1).sliderMax(128).visible(onClose::get).build());

    private final Setting<Integer> duration = sgGeneral.add(new IntSetting.Builder()
        .name("duration-ms").description("How long the head stays on screen.")
        .defaultValue(1500).min(200).sliderMax(5000).build());

    private final Setting<Integer> headSize = sgGeneral.add(new IntSetting.Builder()
        .name("head-size").description("Head size in pixels.")
        .defaultValue(160).min(32).sliderMax(400).build());

    private final Setting<Boolean> sound = sgGeneral.add(new BoolSetting.Builder()
        .name("sound").description("Play the elder guardian curse sound.")
        .defaultValue(true).build());

    private final Setting<Boolean> chat = sgGeneral.add(new BoolSetting.Builder()
        .name("chat-message").description("Also send a chat message.")
        .defaultValue(true).build());

    private final Set<UUID> knownSpectators = new HashSet<>();
    private final Set<UUID> inRange = new HashSet<>();
    private boolean initialized;

    private PlayerInfo shown;
    private long showUntil;

    public SpectatorWarn() {
        super(SpectatorAddon.CATEGORY, "spectator-warn", "Shows the head of a spectator like an elder guardian jumpscare.");
    }

    @Override
    public void onActivate() {
        reset();
    }

    @EventHandler
    private void onGameLeft(GameLeftEvent event) {
        reset();
    }

    private void reset() {
        knownSpectators.clear();
        inRange.clear();
        initialized = false;
        shown = null;
    }

    @EventHandler
    private void onTick(TickEvent.Post event) {
        if (mc.player == null || mc.level == null || mc.getConnection() == null) return;

        // --- switch detection ---
        Set<UUID> current = new HashSet<>();
        for (PlayerInfo info : SpectatorUtils.getSpectators()) {
            UUID id = info.getProfile().id();
            current.add(id);
            if (initialized && onSwitch.get() && !knownSpectators.contains(id)) {
                trigger(info, "switched to spectator mode");
            }
        }
        knownSpectators.clear();
        knownSpectators.addAll(current);
        initialized = true;

        // --- proximity detection ---
        if (onClose.get()) {
            Set<UUID> nowInRange = new HashSet<>();
            for (AbstractClientPlayer p : SpectatorUtils.getSpectatorEntities()) {
                if (mc.player.distanceTo(p) > distance.get()) continue;
                UUID id = p.getUUID();
                nowInRange.add(id);
                if (!inRange.contains(id)) {
                    PlayerInfo info = mc.getConnection().getPlayerInfo(id);
                    if (info != null) {
                        trigger(info, "is a spectator within " + (int) mc.player.distanceTo(p) + " blocks");
                    }
                }
            }
            inRange.clear();
            inRange.addAll(nowInRange);
        }
    }

    private void trigger(PlayerInfo info, String reason) {
        shown = info;
        showUntil = System.currentTimeMillis() + duration.get();
        if (chat.get()) info(info.getProfile().name() + " " + reason + ".");
        if (sound.get()) {
            mc.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.ELDER_GUARDIAN_CURSE, 1.0f));
        }
    }

    @EventHandler
    private void onRender2D(Render2DEvent event) {
        if (shown == null) return;
        long now = System.currentTimeMillis();
        if (now > showUntil) {
            shown = null;
            return;
        }

        // pulse the size a little like the guardian apparition
        double t = 1.0 - (showUntil - now) / (double) duration.get();
        int size = (int) (headSize.get() * (0.8 + 0.4 * Math.sin(t * Math.PI)));

        int x = event.screenWidth / 2 - size / 2;
        int y = event.screenHeight / 2 - size / 2;

        PlayerSkin skin = shown.getSkin();
        PlayerFaceRenderer.draw(event.drawContext, skin, x, y, size);
    }
}
