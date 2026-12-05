package com.dsh.borderblocks.listeners;

import com.dsh.borderblocks.BorderBlocksPlugin;
import com.dsh.borderblocks.api.BorderManager;
import org.bukkit.block.Block;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockPlaceEvent;

/**
 * 边界方块保护：
 * <ul>
 *   <li>边界方块（BORDER 类型的外壳方块）不可被破坏。</li>
 *   <li>拒绝方块（DENY 名单内方块）在边界区域内不可被放置。</li>
 *   <li>允许方块（ALLOW 名单外方块）在边界区域内不可被放置。</li>
 * </ul>
 */
public final class BorderPlaceListener implements Listener {

    private final BorderBlocksPlugin plugin;

    public BorderPlaceListener(BorderBlocksPlugin plugin) {
        this.plugin = plugin;
    }

    @EventHandler
    public void onBlockPlace(BlockPlaceEvent event) {
        BorderManager manager = plugin.getBorderManager();
        Block placed = event.getBlock();
        if (manager.isBorderBlock(placed)) {
            event.setCancelled(true);
            event.getPlayer().sendMessage("此方块是边界方块，不可在此放置。");
            return;
        }
        if (manager.isPlacementBlocked(placed.getLocation(), placed.getType())) {
            event.setCancelled(true);
            event.getPlayer().sendMessage("此方块在当前边界区域内被禁止放置。");
        }
    }

    @EventHandler
    public void onBlockBreak(BlockBreakEvent event) {
        BorderManager manager = plugin.getBorderManager();
        Block broken = event.getBlock();
        if (manager.isBorderBlock(broken)) {
            event.setCancelled(true);
            event.getPlayer().sendMessage("边界方块不可破坏。");
            return;
        }
        // 拒绝方块：在 DENY 边界内且属于拒绝名单 → 不可破坏
        if (manager.isDenyBlock(broken)) {
            event.setCancelled(true);
            event.getPlayer().sendMessage("此方块在拒绝名单内，不可破坏。");
            return;
        }
    }
}
