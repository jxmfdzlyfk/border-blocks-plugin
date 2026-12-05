package com.dsh.borderblocks.listeners;

import com.dsh.borderblocks.BorderBlocksPlugin;
import com.dsh.borderblocks.api.BorderManager;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.ItemStack;

import java.util.UUID;

public final class BorderSelectListener implements Listener {

    private final BorderBlocksPlugin plugin;

    public BorderSelectListener(BorderBlocksPlugin plugin) {
        this.plugin = plugin;
    }

    @EventHandler
    public void onInteract(PlayerInteractEvent event) {
        // 用 Border Blocks 选择器（当前占位）右键物品，可切换选中边界。
        // 由于没有专属物品，这里预留：手持命令方块时右键可 cycle 选中。
        ItemStack item = event.getItem();
        if (item == null || item.getType() != org.bukkit.Material.COMMAND_BLOCK) {
            return;
        }
        BorderManager manager = plugin.getBorderManager();
        String current = manager.getSelectedBorder(event.getPlayer());
        var borders = manager.getBorders();
        if (borders.isEmpty()) return;
        int idx = 0;
        for (int i = 0; i < borders.size(); i++) {
            if (borders.get(i).name().equalsIgnoreCase(current)) {
                idx = (i + 1) % borders.size();
                break;
            }
        }
        String next = borders.get(idx).name();
        manager.selectBorder(event.getPlayer(), next);
        event.getPlayer().sendMessage("已选中边界: " + next);
        event.setCancelled(true);
    }
}
