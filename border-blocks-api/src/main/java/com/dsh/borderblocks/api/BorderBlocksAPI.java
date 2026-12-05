package com.dsh.borderblocks.api;

import com.dsh.borderblocks.BorderBlocksPlugin;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;

import java.util.List;
import java.util.Set;

/**
 * Border Blocks 对外 API。
 */
public final class BorderBlocksAPI {

    private final BorderBlocksPlugin plugin;

    public BorderBlocksAPI(Plugin plugin) {
        this.plugin = (BorderBlocksPlugin) plugin;
    }

    /** 获取所有已保存的边界。 */
    public List<Border> getBorders() {
        return plugin.getBorderManager().getBorders();
    }

    /** 添加/更新一个命名边界。 */
    public void addBorder(String name, Border border, Border.BorderBlockType type,
                          Material borderMaterial, Set<Material> blockList) {
        plugin.getBorderManager().addBorder(name, border, type, borderMaterial, blockList);
    }

    /** 移除一个命名边界。 */
    public void removeBorder(String name) {
        plugin.getBorderManager().removeBorder(name);
    }

    /** 放置/清除边界方块。 */
    public void placeBorder(String name, boolean surface) {
        plugin.getBorderManager().placeBorder(name, surface);
    }

    /** 移除指定边界已放置的方块。 */
    public void clearBorder(String name) {
        plugin.getBorderManager().clearBorder(name);
    }

    /** 判断某位置放置某方块是否被任何边界阻止。 */
    public boolean isPlacementBlocked(Location loc, Material block) {
        return plugin.getBorderManager().isPlacementBlocked(loc, block);
    }

    /** 判断某方块是否为边界方块（外壳，不可破坏）。 */
    public boolean isBorderBlock(Block block) {
        return plugin.getBorderManager().isBorderBlock(block);
    }

    /** 判断某方块是否为拒绝方块（在 DENY 边界内且属于拒绝名单）。 */
    public boolean isDenyBlock(Block block) {
        return plugin.getBorderManager().isDenyBlock(block);
    }

    /** 判断某方块是否为允许方块（在 ALLOW 边界内且属于允许名单）。 */
    public boolean isAllowBlock(Block block) {
        return plugin.getBorderManager().isAllowBlock(block);
    }

    /** 获取某玩家当前正在放置的边界名称（若为 null 表示未选中）。 */
    public String getSelectedBorder(Player player) {
        return plugin.getBorderManager().getSelectedBorder(player);
    }

    /** 让某玩家选中指定边界。 */
    public void selectBorder(Player player, String name) {
        plugin.getBorderManager().selectBorder(player, name);
    }
}
