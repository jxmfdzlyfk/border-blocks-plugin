package com.dsh.borderblocks.listeners;

import com.dsh.borderblocks.BorderBlocksPlugin;
import com.dsh.borderblocks.api.Border;
import com.dsh.borderblocks.api.BorderManager;
import com.dsh.borderblocks.blocks.FunctionBlockStore;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.player.PlayerMoveEvent;

import java.util.Set;

/**
 * 三类"功能方块"的行为（方块本体由原版材质承载，OP 从创造物品栏拿到后放下即生效）。
 *
 * <ul>
 *   <li><b>边界方块</b>（默认 BARRIER 屏障）：作用区（上方垂直柱）内<b>非 OP</b> 无法通过，
 *       OP 可自由通行；方块本身任何人不可破坏。</li>
 *   <li><b>拒绝方块</b>（默认 STRUCTURE_VOID 结构空位）：作用区内<b>除 OP 外</b>谁都无法放置方块；
 *       方块本身只有 OP 能破坏。</li>
 *   <li><b>允许方块</b>（默认 LIGHT 光源方块）：作用区内<b>所有人</b>（含冒险模式）都能放置与破坏
 *       普通方块，但"非法方块"（命令方块/结构方块等）与名单内方块仍被拒。</li>
 * </ul>
 */
public final class FunctionBlockListener implements Listener {

    /** 任何人在允许区域内都不得放置/破坏的"非法方块"。 */
    private static final Set<Material> ILLEGAL_BLOCKS = Set.of(
            Material.COMMAND_BLOCK, Material.REPEATING_COMMAND_BLOCK, Material.CHAIN_COMMAND_BLOCK,
            Material.STRUCTURE_BLOCK, Material.JIGSAW, Material.BEACON, Material.ENCHANTING_TABLE,
            Material.ENDER_CHEST, Material.BEDROCK
    );

    private final BorderBlocksPlugin plugin;
    private final FunctionBlockStore store;

    public FunctionBlockListener(BorderBlocksPlugin plugin, FunctionBlockStore store) {
        this.plugin = plugin;
        this.store = store;
    }

    private boolean isOp(Player player) {
        return player.isOp() || player.hasPermission("borderblocks.bypass");
    }

    /* ---------- 放置 ---------- */

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onBlockPlace(BlockPlaceEvent event) {
        Player player = event.getPlayer();
        Block placed = event.getBlock();
        Material material = placed.getType();
        boolean op = isOp(player);

        // 1) 放下的是不是功能方块材质
        Border.BorderBlockType kind = store.kindOf(material);
        if (kind != null) {
            if (!op) {
                event.setCancelled(true);
                player.sendMessage("只有 OP 可以放置「" + kindName(kind) + "」。");
                return;
            }
            store.register(placed, kind);
            player.sendMessage("已登记「" + kindName(kind) + "」，作用区：上方 " +
                    store.getHeight() + " 格。");
            return;
        }

        // 2) 非法方块：在任何作用区内都不得放置
        Border.BorderBlockType covering = store.coveringKind(placed.getLocation());
        if (covering != null && ILLEGAL_BLOCKS.contains(material)) {
            event.setCancelled(true);
            player.sendMessage("不允许在该区域放置此类方块（" + material.name() + "）。");
            return;
        }

        // 3) 拒绝区：除 OP 外谁都不能放置
        if (covering == Border.BorderBlockType.DENY && !op) {
            event.setCancelled(true);
            player.sendMessage("拒绝方块作用区内只有 OP 可以放置方块。");
            return;
        }

        // 4) 边界区：非 OP 无法进入/操作（放过边界方块本身的分支已在上方返回）
        if (covering == Border.BorderBlockType.BORDER && !op) {
            event.setCancelled(true);
            player.sendMessage("边界方块作用区内非 OP 无法放置方块。");
            return;
        }

        // 5) 允许区：普通方块放行（含冒险模式），名单内方块按旧规则处理
        if (covering == Border.BorderBlockType.ALLOW) {
            BorderManager manager = plugin.getBorderManager();
            if (manager.isPlacementBlocked(placed.getLocation(), material)) {
                event.setCancelled(true);
                player.sendMessage("该方块在允许名单外，不可放置。");
            }
        }
    }

    /* ---------- 破坏 ---------- */

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onBlockBreak(BlockBreakEvent event) {
        Player player = event.getPlayer();
        Block broken = event.getBlock();
        boolean op = isOp(player);

        // 1) 破坏的是功能方块本体
        Border.BorderBlockType kind = store.kindAt(broken);
        if (kind != null) {
            if (kind == Border.BorderBlockType.BORDER) {
                event.setCancelled(true);
                player.sendMessage("边界方块不可破坏。");
                return;
            }
            if (!op) {
                event.setCancelled(true);
                player.sendMessage("只有 OP 可以破坏「" + kindName(kind) + "」。");
                return;
            }
            store.unregister(broken);
            player.sendMessage("已移除「" + kindName(kind) + "」。");
            return;
        }

        // 2) 非法方块：非 OP 不得破坏
        if (ILLEGAL_BLOCKS.contains(broken.getType()) && !op) {
            event.setCancelled(true);
            player.sendMessage("此类方块不可破坏。");
            return;
        }

        // 3) 拒绝区内：非 OP 不得破坏
        Border.BorderBlockType covering = store.coveringKind(broken.getLocation());
        if (covering == Border.BorderBlockType.DENY && !op) {
            event.setCancelled(true);
            player.sendMessage("拒绝方块作用区内只有 OP 可以破坏方块。");
            return;
        }
        // 允许区：所有人（含冒险模式）都可破坏普通方块 —— 不取消
    }

    /* ---------- 通行 ---------- */

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onMove(PlayerMoveEvent event) {
        Location from = event.getFrom();
        Location to = event.getTo();
        if (to == null) return;
        // 只在跨方块时判断，避免原地转头被拦
        if (from.getBlockX() == to.getBlockX()
                && from.getBlockY() == to.getBlockY()
                && from.getBlockZ() == to.getBlockZ()) {
            return;
        }
        Player player = event.getPlayer();
        if (isOp(player)) return;

        Border.BorderBlockType covering = store.coveringKind(to);
        if (covering != Border.BorderBlockType.BORDER) return;

        // 已在作用区内（比如被 OP 传送进来）→ 允许离开，避免卡死
        if (store.coveringKind(from) == Border.BorderBlockType.BORDER) return;

        event.setCancelled(true);
    }

    private static String kindName(Border.BorderBlockType kind) {
        return switch (kind) {
            case BORDER -> "边界方块";
            case DENY -> "拒绝方块";
            case ALLOW -> "允许方块";
        };
    }
}
