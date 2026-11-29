package com.example.addon;

import com.example.addon.commands.CommandExample;
import com.example.addon.hud.HudExample;
import com.example.addon.modules.TridentDupe;
import com.example.addon.modules.AnvilQuickCombine;
import com.example.addon.modules.SpectatorESP;
import com.example.addon.modules.SpectatorHUD;
import com.example.addon.modules.SpectatorTotem;
import com.mojang.logging.LogUtils;
import meteordevelopment.meteorclient.addons.MeteorAddon;
import meteordevelopment.meteorclient.commands.Commands;
import meteordevelopment.meteorclient.systems.hud.Hud;
import meteordevelopment.meteorclient.systems.hud.HudGroup;
import meteordevelopment.meteorclient.systems.modules.Category;
import meteordevelopment.meteorclient.systems.modules.Modules;
import org.slf4j.Logger;

public class AddonTemplate extends MeteorAddon {
    public static final Logger LOG = LogUtils.getLogger();

    public static final Category CATEGORY = new Category("Dupe 26");
    public static final HudGroup HUD_GROUP = new HudGroup("Dupe 26 HUD");

    @Override
    public void onInitialize() {
        LOG.info("Initializing Trident Dupe Addon...");

        Modules.get().add(new TridentDupe());
        Modules.get().add(new AnvilQuickCombine());
        Modules.get().add(new SpectatorESP());
        Modules.get().add(new SpectatorTotem());

        Commands.add(new CommandExample());

        Hud.get().register(HudExample.INFO);
        Hud.get().register(SpectatorHUD.INFO);
    }

    @Override
    public void onRegisterCategories() {
        Modules.registerCategory(CATEGORY);
    }

    @Override
    public String getPackage() {
        return "com.example.addon";
    }
}
