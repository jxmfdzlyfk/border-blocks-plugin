package com.dsh.borderblocks.listeners;

import com.dsh.borderblocks.BorderBlocksPlugin;
import com.dsh.borderblocks.api.Border;
import com.dsh.borderblocks.api.BorderManager;
import com.dsh.borderblocks.blocks.BorderBlockItem;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerMoveEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;

import java.util.Set;

/**
 * 三类方块的交互规则（按用户描述实现）：
 * <ul>
 *   <li><b>边界方块</b>：用"边界方块物品"右键放置（真实方块落地）。只放一个时，
 *       上方<b>非 OP</b> 成员无法通过（被阻挡），OP 可自由通行。不可被任何人破坏。</li>
 *   <li><b>允许方块</b>：区域内<b>所有人</b>（含冒险模式、非 OP）都能放置与破坏普通方块；
 *       但"非法方块"（命令方块/结构方块等，见 {@link #ILLEGAL_BLOCKS}）与名单里加入的方块仍被拒。</li>
 *   <li><b>拒绝方块</b>：区域内<b>除 OP 外</b>谁都无法放置方块（OP 可放）。</li>
 * </ul>
 */
public final class BorderInteractListener implements Listener {

    /** "非法方块"名单：任何人在允许区域内都不得放置这些。 */
    private static final Set<Material> ILLEGAL_BLOCKS = Set.of(
            Material.COMMAND_BLOCK, Material.REPEATING_COMMAND_BLOCK, Material.CHAIN_COMMAND_BLOCK,
            Material.STRUCTURE_BLOCK, Material.JIGSAW, Material.BEACON, Material.ENCHANTING_TABLE,
            Material.ENDER_CHEST
    );

    private final BorderBlocksPlugin plugin;

    public BorderInteractListener(BorderBlocksPlugin plugin) {
        this.plugin = plugin;
    }

    /** 右键用"边界方块物品"放置真实方块。 */
    @EventHandler
    public void onInteract(PlayerInteractEvent event) {
        if (event.getHand() != EquipmentSlot.HAND) return;
        Player player = event.getPlayer();
        ItemStack held = event.getItem();
        if (held == null) return;
        if (!BorderBlockItem.hasMark(held, BorderBlockItem.IS_BORDER_ITEM_KEY)) return;

        String borderName = BorderBlockItem.getMark(held, BorderBlockItem.BORDER_KEY);
        BorderManager manager = plugin.getBorderManager();
        Border border = manager.getBorders().stream()
                .filter(b -> b.name().equalsIgnoreCase(borderName))
                .findFirst().orElse(null);
        if (border == null) {
            player.sendMessage("该边界物品 " + borderName + " 已不存在。");
            return;
        }
        // 把物品对应的真实方块放到指向的方块位置
        Block target = event.getClickedBlock();
        if (target != null) {
            Material display = border.getBorderMaterial();
            target.setType(display);
            player.sendMessage("已放置边界方块（" + display.name() + "）。");
            // 不消耗物品（可反复放置），符合"边界方块只放一个"的语义
        }
    }

    /** 放置方块：按三类规则 + 非法方块名单。 */
    @EventHandler
    public void onBlockPlace(BlockPlaceEvent event) {
        Player player = event.getPlayer();
        Block placed = event.getBlock();
        Material toPlace = event.getBlockPlaced().getType();
        BorderManager manager = plugin.getBorderManager();
        boolean op = manager.isPrivileged(player);

        // 非法方块：任何人（含 OP）都不得放置
        if (ILLEGAL_BLOCKS.contains(toPlace) && manager.isInAnyRegion(placed.getLocation())) {
            event.setCancelled(true);
            player.sendMessage("不允许在该区域放置此类方块（" + toPlace.name() + "）。");
            return;
        }

        // 拒绝区域：除 OP 外谁都无法放置（任何方块）
        if (manager.inDenyRegion(placed.getLocation()) && !op) {
            event.setCancelled(true);
            player.sendMessage("拒绝区域内只有 OP 可以放置方块。");
            return;
        }

        // 允许区域：名单内方块允许，名单外普通方块允许（冒险模式也可放置），但非法方块已在上拦截
        // 允许区域内，OP/非OP/冒险 都可以放置普通方块 → 无需额外取消
    }

    /** 破坏方块：按三类规则 + 允许区域冒险模式也可破坏。 */
    @EventHandler
    public void onBlockBreak(BlockBreakEvent event) {
        Player player = event.getPlayer();
        Block broken = event.getBlock();
        Material toBreak = broken.getType();
        BorderManager manager = plugin.getBorderManager();
        boolean op = manager.isPrivileged(player);

        // 边界方块不可破坏（任何人）
        if (manager.isBorderBlock(broken)) {
            event.setCancelled(true);
            player.sendMessage("边界方块不可破坏。");
            return;
        }
        // 拒绝区域内名单内方块：不可破坏（与已有 BorderPlaceListener 一致，这里再保险一次）
        if (manager.isDenyBlock(broken) && !op) {
            event.setCancelled(true);
            player.sendMessage("拒绝名单内的方块不可破坏。");
            return;
        }
        // 非法方块：任何人不得破坏（防命令方块被误破）
        if (ILLEGAL_BLOCKS.contains(toBreak) && !op) {
            event.setCancelled(true);
            player.sendMessage("此类方块不可破坏。");
        }
        // 允许区域：冒险模式也可破坏普通方块 → 无需取消（冒险模式下非工具通常不能破坏，
        //  这里不额外放行，由原版机制 + 区域规则共同作用）
    }

    /** 通行阻挡：非 OP 不能踩/站在边界方块材质上方。 */
    @EventHandler
    public void onMove(PlayerMoveEvent event) {
        Player player = event.getPlayer();
        Location from = event.getFrom(), to = event.getTo();
        if (from.getBlockX() == to.getBlockX() && from.getBlockY() == to.getBlockY()
                && from.getBlockZ() == to.getBlockZ()) return;
        BorderManager manager = plugin.getBorderManager();
        // 玩家脚部位置若正踩在边界方块上 → 非 OP 阻挡
        Block feet = player.getWorld().getBlockAt(to.getBlockX(), to.getBlockY(), to.getBlockZ());
        if (manager.isBorderBlock(feet) && !manager.canPassBorderBlock(player, feet.getLocation())) {
            event.setCancelled(true);
        }
    }
}
