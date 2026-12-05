package com.dsh.borderblocks.api;

import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Block;

import java.util.Collection;
import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 表示一个命名、有类型的矩形/立方体边界框（仿照我的世界基岩版的边界方块/拒绝方块/允许方块）。
 *
 * <p>三类方块：
 * <ul>
 *   <li>{@link BorderBlockType#BORDER}   —— 边界方块：构成矩形外壳（outline）的方块，默认黑曜石，不可破坏。</li>
 *   <li>{@link BorderBlockType#DENY}     —— 拒绝方块：在边界区域内被禁止放置/更新的方块（白名单模式：名单之外的全部拒绝）。</li>
 *   <li>{@link BorderBlockType#ALLOW}    —— 允许方块：在边界区域内被允许的方块（黑名单模式：名单内允许，名单外拒绝）。</li>
 * </ul>
 *
 * <p>放置/清除行为随类型变化：
 * <ul>
 *   <li>BORDER：place 摆放外壳方块，clear 移除外壳方块。</li>
 *   <li>DENY：clear 把区域内的 DENY 方块挖空（恢复为 AIR）。</li>
 *   <li>ALLOW：clear 把区域内非 ALLOW 的方块挖空（仅保留 ALLOW 名单内的方块）。</li>
 * </ul>
 */
public final class Border {

    /** 基岩版三类方块。 */
    public enum BorderBlockType {
        /** 边界方块：矩形外壳，不可破坏。 */
        BORDER,
        /** 拒绝方块：区域内名单之外的方块被禁止。 */
        DENY,
        /** 允许方块：区域内名单内的方块被允许，其余被禁止。 */
        ALLOW
    }

    /** 旧状态，保留兼容。 */
    @Deprecated
    public enum BlockState {
        SOLID, AIR
    }

    private final String name;
    private final World world;
    private final Location min;
    private final Location max;
    private final BorderBlockType type;
    /** 边界方块使用的材质（type=BORDER 时）。 */
    private final Material borderMaterial;
    /** DENY/ALLOW 名单。 */
    private final Set<Material> blockList;

    public Border(String name, World world, Location min, Location max, BorderBlockType type,
                  Material borderMaterial, Set<Material> blockList) {
        this.name = name;
        this.world = world;
        this.min = normalize(min);
        this.max = normalize(max);
        this.type = type == null ? BorderBlockType.BORDER : type;
        this.borderMaterial = borderMaterial == null ? Material.OBSIDIAN : borderMaterial;
        this.blockList = blockList == null ? Collections.emptySet()
                : new LinkedHashSet<>(blockList);
    }

    /** 旧构造函数，兼容旧代码。 */
    @Deprecated
    public Border(String name, World world, Location min, Location max, BlockState state) {
        this(name, world, min, max, state == BlockState.SOLID ? BorderBlockType.BORDER
                : BorderBlockType.ALLOW, Material.OBSIDIAN, Set.of());
    }

    private static Location normalize(Location loc) {
        Location copy = loc.clone();
        copy.setX(Math.floor(loc.getX()));
        copy.setY(Math.floor(loc.getY()));
        copy.setZ(Math.floor(loc.getZ()));
        return copy;
    }

    public String name() { return name; }
    public World getWorld() { return world; }
    public Location getMin() { return min; }
    public Location getMax() { return max; }
    public BorderBlockType getType() { return type; }
    public Material getBorderMaterial() { return borderMaterial; }
    public Set<Material> getBlockList() { return Collections.unmodifiableSet(blockList); }

    /** 旧字段，兼容。 */
    @Deprecated
    public BlockState getState() {
        return type == BorderBlockType.BORDER ? BlockState.SOLID : BlockState.AIR;
    }

    /** 旧方法，兼容。 */
    @Deprecated
    public Border withState(BlockState state) {
        BorderBlockType t = state == BlockState.SOLID ? BorderBlockType.BORDER : BorderBlockType.ALLOW;
        return new Border(name, world, min, max, t, borderMaterial, blockList);
    }

    public Border withType(BorderBlockType type, Material borderMaterial, Set<Material> blockList) {
        return new Border(name, world, min, max, type, borderMaterial, blockList);
    }

    public boolean contains(Location loc) {
        if (loc.getWorld() != world) return false;
        return loc.getX() >= min.getX() && loc.getX() < max.getX()
                && loc.getY() >= min.getY() && loc.getY() < max.getY()
                && loc.getZ() >= min.getZ() && loc.getZ() < max.getZ();
    }

    public boolean contains(Block block) {
        return contains(block.getLocation());
    }

    /** 边界方块：仅外壳（outline）。 */
    public Collection<Block> outlineBlocks() {
        Set<Block> blocks = new HashSet<>();
        int minX = min.getBlockX(), maxX = max.getBlockX() - 1;
        int minY = min.getBlockY(), maxY = max.getBlockY() - 1;
        int minZ = min.getBlockZ(), maxZ = max.getBlockZ() - 1;

        // 上下两个面
        for (int x = minX; x <= maxX; x++) {
            for (int z = minZ; z <= maxZ; z++) {
                blocks.add(world.getBlockAt(x, minY, z));
                blocks.add(world.getBlockAt(x, maxY, z));
            }
        }
        // 前后两个面
        for (int x = minX; x <= maxX; x++) {
            for (int y = minY + 1; y <= maxY - 1; y++) {
                blocks.add(world.getBlockAt(x, y, minZ));
                blocks.add(world.getBlockAt(x, y, maxZ));
            }
        }
        // 左右两个面
        for (int z = minZ; z <= maxZ; z++) {
            for (int y = minY + 1; y <= maxY - 1; y++) {
                blocks.add(world.getBlockAt(minX, y, z));
                blocks.add(world.getBlockAt(maxX, y, z));
            }
        }
        return blocks;
    }

    /** 全部表面方块（含外壳与内部所有表面）。 */
    public Collection<Block> surfaceBlocks() {
        Set<Block> blocks = new HashSet<>();
        int minX = min.getBlockX(), maxX = max.getBlockX() - 1;
        int minY = min.getBlockY(), maxY = max.getBlockY() - 1;
        int minZ = min.getBlockZ(), maxZ = max.getBlockZ() - 1;
        for (int x = minX; x <= maxX; x++) {
            for (int y = minY; y <= maxY; y++) {
                for (int z = minZ; z <= maxZ; z++) {
                    if (x == minX || x == maxX || y == minY || y == maxY || z == minZ || z == maxZ) {
                        blocks.add(world.getBlockAt(x, y, z));
                    }
                }
            }
        }
        return blocks;
    }

    /** 区域内部（不含外壳）的全部方块。DENY/ALLOW 类型用。 */
    public Collection<Block> interiorBlocks() {
        Set<Block> blocks = new HashSet<>();
        int minX = min.getBlockX() + 1, maxX = max.getBlockX() - 1;
        int minY = min.getBlockY() + 1, maxY = max.getBlockY() - 1;
        int minZ = min.getBlockZ() + 1, maxZ = max.getBlockZ() - 1;
        if (minX > maxX || minY > maxY || minZ > maxZ) return blocks;
        for (int x = minX; x <= maxX; x++) {
            for (int y = minY; y <= maxY; y++) {
                for (int z = minZ; z <= maxZ; z++) {
                    blocks.add(world.getBlockAt(x, y, z));
                }
            }
        }
        return blocks;
    }

    public int volume() {
        int dx = max.getBlockX() - min.getBlockX();
        int dy = max.getBlockY() - min.getBlockY();
        int dz = max.getBlockZ() - min.getBlockZ();
        return dx * dy * dz;
    }

    public Material defaultMaterial() {
        return type == BorderBlockType.BORDER ? borderMaterial : Material.AIR;
    }

    /**
     * 判断一个方块对当前边界是否"合法"。
     * <ul>
     *   <li>BORDER：方块位于外壳且材质匹配 → 合法（边界方块）。</li>
     *   <li>DENY：方块在 blockList 中（拒绝名单）→ 不合法。</li>
     *   <li>ALLOW：方块不在 blockList 中（允许名单）→ 不合法。</li>
     * </ul>
     */
    public boolean isBlockAllowed(Material block) {
        if (type == BorderBlockType.BORDER) {
            return block == borderMaterial;
        }
        if (type == BorderBlockType.DENY) {
            return !blockList.contains(block);
        }
        // ALLOW
        return blockList.contains(block);
    }
}
