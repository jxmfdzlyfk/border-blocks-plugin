package com.dsh.borderblocks.api;

import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.configuration.file.FileConfiguration;

import java.util.List;
import java.util.Set;

/**
 * 管理所有命名边界的接口。
 */
public interface BorderManager {

    /** 从存储中加载所有边界到内存。 */
    void loadBorders();

    /** 将内存中所有边界写回存储。 */
    void saveBorders();

    List<Border> getBorders();

    /** 添加/更新一个命名边界。 */
    boolean addBorder(String name, Border border, Border.BorderBlockType type,
                      Material borderMaterial, Set<Material> blockList);

    boolean removeBorder(String name);

    /**
     * 放置边界：
     * <ul>
     *   <li>BORDER：摆放外壳方块。</li>
     *   <li>DENY：把区域内 DENY 方块（名单内）挖空。</li>
     *   <li>ALLOW：把区域内非 ALLOW 方块（名单外）挖空。</li>
     * </ul>
     */
    boolean placeBorder(String name, boolean surface);

    /** 清除：把区域内所有与边界类型相关的方块恢复为 AIR。 */
    boolean clearBorder(String name);

    /** 判断某个位置（放置方块）是否被任何边界阻止。 */
    boolean isPlacementBlocked(Location loc, Material block);

    /** 判断某方块是否为"边界方块"（外壳，不可破坏）。 */
    boolean isBorderBlock(Block block);

    /** 判断某方块是否为"拒绝方块"（在 DENY 边界内，属于拒绝名单）。 */
    boolean isDenyBlock(Block block);

    /** 判断某方块是否为"允许方块"（在 ALLOW 边界内，属于允许名单）。 */
    boolean isAllowBlock(Block block);

    /**
     * 判断某玩家能否通过/踩到某位置上方（非 OP 被边界方块阻挡，OP 不受限）。
     * 用于"边界方块只放一个，上方非 OP 成员无法通过"。
     */
    boolean canPassBorderBlock(Player player, Location loc);

    /** 玩家是否有 OP 权限（可越过边界方块阻挡）。 */
    boolean isPrivileged(Player player);

    /** 某位置是否处于某个已生效的 DENY（拒绝）边界区域内。 */
    boolean inDenyRegion(Location loc);

    /** 某位置是否处于任意已生效的边界区域内（BORDER/DENY/ALLOW 任一）。 */
    boolean isInAnyRegion(Location loc);

    String getSelectedBorder(Player player);

    void selectBorder(Player player, String name);

    /** 用配置初始化/同步边界管理器状态。 */
    void init(FileConfiguration config);
}
