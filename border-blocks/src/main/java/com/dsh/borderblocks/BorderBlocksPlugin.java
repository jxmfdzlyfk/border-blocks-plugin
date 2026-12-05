package com.dsh.borderblocks;

import com.dsh.borderblocks.api.BorderBlocksAPI;
import com.dsh.borderblocks.api.BorderManager;
import com.dsh.borderblocks.api.BorderManagerImpl;
import com.dsh.borderblocks.api.BorderStorage;
import com.dsh.borderblocks.api.JsonBorderStorage;
import com.dsh.borderblocks.commands.BorderCommand;
import com.dsh.borderblocks.listeners.BorderInteractListener;
import com.dsh.borderblocks.listeners.BorderPlaceListener;
import com.dsh.borderblocks.listeners.BorderSelectListener;
import com.dsh.borderblocks.particles.BorderHighlight;
import org.bukkit.Bukkit;
import org.bukkit.command.PluginCommand;
import org.bukkit.plugin.java.JavaPlugin;

import java.nio.file.Path;

public final class BorderBlocksPlugin extends JavaPlugin {

    private BorderManager borderManager;
    private BorderBlocksAPI api;
    private BorderHighlight highlight;

    @Override
    public void onEnable() {
        saveDefaultConfig();

        BorderStorage storage = new JsonBorderStorage(getDataFolder().toPath());
        this.borderManager = new BorderManagerImpl(storage, getLogger());
        this.borderManager.init(getConfig());
        this.api = new BorderBlocksAPI(this);

        PluginCommand cmd = getCommand("border");
        if (cmd != null) {
            cmd.setExecutor(new BorderCommand(this));
        }
        Bukkit.getPluginManager().registerEvents(new BorderPlaceListener(this), this);
        Bukkit.getPluginManager().registerEvents(new BorderSelectListener(this), this);
        Bukkit.getPluginManager().registerEvents(new BorderInteractListener(this), this);

        borderManager.loadBorders();

        if (getConfig().getBoolean("particles.highlight", true)) {
            this.highlight = new BorderHighlight(borderManager, (BorderManagerImpl) borderManager);
            highlight.start();
            Bukkit.getScheduler().runTaskTimer(this, highlight::tick, 20L, 20L);
        }

        getLogger().info("Border Blocks enabled. " + borderManager.getBorders().size() + " borders loaded.");
    }

    @Override
    public void onDisable() {
        if (highlight != null) {
            highlight.stop();
        }
        if (borderManager != null) {
            borderManager.saveBorders();
        }
        getLogger().info("Border Blocks disabled.");
    }

    public BorderManager getBorderManager() {
        return borderManager;
    }

    public BorderBlocksAPI getApi() {
        return api;
    }
}
