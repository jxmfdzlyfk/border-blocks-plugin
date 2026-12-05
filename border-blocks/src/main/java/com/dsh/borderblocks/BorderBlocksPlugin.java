package com.dsh.borderblocks;

import com.dsh.borderblocks.api.BorderBlocksAPI;
import com.dsh.borderblocks.api.BorderManager;
import com.dsh.borderblocks.api.BorderManagerImpl;
import com.dsh.borderblocks.api.BorderStorage;
import com.dsh.borderblocks.api.JsonBorderStorage;
import com.dsh.borderblocks.blocks.FunctionBlockStore;
import com.dsh.borderblocks.commands.BorderCommand;
import com.dsh.borderblocks.listeners.BorderInteractListener;
import com.dsh.borderblocks.listeners.BorderPlaceListener;
import com.dsh.borderblocks.listeners.BorderSelectListener;
import com.dsh.borderblocks.listeners.FunctionBlockListener;
import com.dsh.borderblocks.particles.BorderHighlight;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.command.PluginCommand;
import org.bukkit.plugin.java.JavaPlugin;

import java.nio.file.Path;

public final class BorderBlocksPlugin extends JavaPlugin {

    private BorderManager borderManager;
    private BorderBlocksAPI api;
    private BorderHighlight highlight;
    private FunctionBlockStore functionBlocks;

    @Override
    public void onEnable() {
        saveDefaultConfig();

        BorderStorage storage = new JsonBorderStorage(getDataFolder().toPath());
        this.borderManager = new BorderManagerImpl(storage, getLogger());
        this.borderManager.init(getConfig());
        this.api = new BorderBlocksAPI(this);

        this.functionBlocks = new FunctionBlockStore(getDataFolder().toPath(), getLogger());
        Material borderMat = Material.matchMaterial(getConfig().getString("function-blocks.border-material", "BARRIER"));
        Material denyMat = Material.matchMaterial(getConfig().getString("function-blocks.deny-material", "STRUCTURE_VOID"));
        Material allowMat = Material.matchMaterial(getConfig().getString("function-blocks.allow-material", "LIGHT"));
        int fnHeight = getConfig().getInt("function-blocks.height", 16);
        functionBlocks.configure(borderMat, denyMat, allowMat, fnHeight);
        functionBlocks.load();

        PluginCommand cmd = getCommand("border");
        if (cmd != null) {
            cmd.setExecutor(new BorderCommand(this));
        }
        Bukkit.getPluginManager().registerEvents(new BorderPlaceListener(this), this);
        Bukkit.getPluginManager().registerEvents(new BorderSelectListener(this), this);
        Bukkit.getPluginManager().registerEvents(new BorderInteractListener(this), this);
        Bukkit.getPluginManager().registerEvents(new FunctionBlockListener(this, functionBlocks), this);

        borderManager.loadBorders();

        if (getConfig().getBoolean("particles.highlight", true)) {
            this.highlight = new BorderHighlight(borderManager, (BorderManagerImpl) borderManager);
            highlight.start();
            Bukkit.getScheduler().runTaskTimer(this, highlight::tick, 20L, 20L);
        }

        getLogger().info("Border Blocks enabled. " + borderManager.getBorders().size()
                + " borders, " + functionBlocks.allPositions().size() + " function blocks loaded.");
    }

    @Override
    public void onDisable() {
        if (highlight != null) {
            highlight.stop();
        }
        if (functionBlocks != null) {
            functionBlocks.save();
        }
        if (borderManager != null) {
            borderManager.saveBorders();
        }
        getLogger().info("Border Blocks disabled.");
    }

    public BorderManager getBorderManager() {
        return borderManager;
    }

    public FunctionBlockStore getFunctionBlocks() {
        return functionBlocks;
    }

    public BorderBlocksAPI getApi() {
        return api;
    }
}
