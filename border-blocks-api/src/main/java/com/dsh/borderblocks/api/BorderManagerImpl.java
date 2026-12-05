package com.dsh.borderblocks.api;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.logging.Logger;

/**
 * 默认 BorderManager 实现。
 */
public class BorderManagerImpl implements BorderManager {

    private final BorderStorage storage;
    private final Map<String, Border> borders = new ConcurrentHashMap<>();
    private final Map<UUID, String> selected = new ConcurrentHashMap<>();
    private final Map<String, Boolean> placed = new ConcurrentHashMap<>();
    private final Logger logger;

    public BorderManagerImpl(BorderStorage storage, Logger logger) {
        this.storage = storage;
        this.logger = logger;
    }

    @Override
    public void init(FileConfiguration config) {
        // 预留：可读取 config 中 border.prevent-placement / border.prevent-break / material 等。
    }

    @Override
    public void loadBorders() {
        borders.clear();
        placed.clear();
        storage.load((name, border) -> borders.put(name, border));
        logger.info("Loaded " + borders.size() + " borders from storage.");
    }

    @Override
    public void saveBorders() {
        storage.save(borders.values());
        logger.info("Saved " + borders.size() + " borders to storage.");
    }

    @Override
    public List<Border> getBorders() {
        return new ArrayList<>(borders.values());
    }

    /** 已 place 过的边界（name → 边界对象），供粒子高亮等可视化模块使用。 */
    public Map<String, Border> getPlacedBorders() {
        Map<String, Border> out = new LinkedHashMap<>();
        for (Map.Entry<String, Boolean> e : placed.entrySet()) {
            if (Boolean.TRUE.equals(e.getValue())) {
                Border b = borders.get(e.getKey());
                if (b != null) out.put(e.getKey(), b);
            }
        }
        return out;
    }

    @Override
    public boolean addBorder(String name, Border border, Border.BorderBlockType type,
                             Material borderMaterial, Set<Material> blockList) {
        Border stored = new Border(name, border.getWorld(), border.getMin(), border.getMax(),
                type, borderMaterial, blockList);
        boolean isNew = !borders.containsKey(name);
        borders.put(name, stored);
        placed.put(name, placed.getOrDefault(name, false));
        return isNew;
    }

    @Override
    public boolean removeBorder(String name) {
        Border removed = borders.remove(name);
        placed.remove(name);
        return removed != null;
    }

    @Override
    public boolean placeBorder(String name, boolean surface) {
        Border border = borders.get(name);
        if (border == null) return false;
        World world = Bukkit.getWorld(border.getWorld().getName());
        if (world == null) return false;

        int changed = 0;
        switch (border.getType()) {
            case BORDER -> {
                // 摆放外壳方块
                Material material = border.getBorderMaterial();
                Iterable<Block> targets = surface ? border.outlineBlocks() : border.surfaceBlocks();
                for (Block block : targets) {
                    if (block.getType() == material || block.isEmpty()) {
                        block.setType(material);
                        changed++;
                    }
                }
            }
            case DENY -> {
                // 把区域内 DENY 名单内的方块挖空
                for (Block block : border.interiorBlocks()) {
                    if (border.getBlockList().contains(block.getType())) {
                        block.setType(Material.AIR);
                        changed++;
                    }
                }
            }
            case ALLOW -> {
                // 把区域内非 ALLOW 名单的方块挖空（保留名单内的方块）
                for (Block block : border.interiorBlocks()) {
                    if (!block.isEmpty() && !border.getBlockList().contains(block.getType())) {
                        block.setType(Material.AIR);
                        changed++;
                    }
                }
            }
        }
        this.placed.put(name, true);
        return changed > 0;
    }

    @Override
    public boolean clearBorder(String name) {
        Border border = borders.get(name);
        if (border == null) return false;
        World world = Bukkit.getWorld(border.getWorld().getName());
        if (world == null) return false;

        int changed = 0;
        switch (border.getType()) {
            case BORDER -> {
                for (Block block : border.outlineBlocks()) {
                    if (block.getType() == border.getBorderMaterial()) {
                        block.setType(Material.AIR);
                        changed++;
                    }
                }
            }
            case DENY, ALLOW -> {
                // DENY/ALLOW 的 clear 把区域全部恢复为 AIR
                for (Block block : border.interiorBlocks()) {
                    if (!block.isEmpty()) {
                        block.setType(Material.AIR);
                        changed++;
                    }
                }
            }
        }
        placed.put(name, false);
        return changed > 0;
    }

    @Override
    public boolean isPlacementBlocked(Location loc, Material block) {
        for (Border border : borders.values()) {
            if (!border.contains(loc)) continue;
            if (!placed.getOrDefault(border.name(), false)) continue;
            // 边界方块区域（外壳）永远阻止放置非边界材质
            if (border.getType() == Border.BorderBlockType.BORDER) {
                Block target = border.getWorld().getBlockAt(
                        loc.getBlockX(), loc.getBlockY(), loc.getBlockZ());
                if (border.outlineBlocks().contains(target)) {
                    return block != border.getBorderMaterial();
                }
            }
            // DENY：名单内的方块被拒绝
            if (border.getType() == Border.BorderBlockType.DENY) {
                if (border.getBlockList().contains(block)) {
                    return true;
                }
            }
            // ALLOW：名单外的方块被拒绝
            if (border.getType() == Border.BorderBlockType.ALLOW) {
                if (!border.getBlockList().contains(block) && block != Material.AIR) {
                    return true;
                }
            }
        }
        return false;
    }

    @Override
    public boolean isBorderBlock(Block block) {
        for (Border border : borders.values()) {
            if (border.getType() != Border.BorderBlockType.BORDER) continue;
            if (!border.contains(block.getLocation())) continue;
            if (border.outlineBlocks().contains(block) && block.getType() == border.getBorderMaterial()) {
                return true;
            }
        }
        return false;
    }

    @Override
    public boolean isDenyBlock(Block block) {
        for (Border border : borders.values()) {
            if (border.getType() != Border.BorderBlockType.DENY) continue;
            if (!border.contains(block.getLocation())) continue;
            if (border.getBlockList().contains(block.getType())) {
                return true;
            }
        }
        return false;
    }

    @Override
    public boolean isAllowBlock(Block block) {
        for (Border border : borders.values()) {
            if (border.getType() != Border.BorderBlockType.ALLOW) continue;
            if (!border.contains(block.getLocation())) continue;
            if (border.getBlockList().contains(block.getType())) {
                return true;
            }
        }
        return false;
    }

    @Override
    public boolean canPassBorderBlock(Player player, Location loc) {
        // OP 可自由通过
        if (isPrivileged(player)) return true;
        // 非 OP：站在边界方块材质上方 → 阻挡
        if (isBorderBlockAt(loc)) return false;
        return true;
    }

    @Override
    public boolean isPrivileged(Player player) {
        return player.isOp() || player.hasPermission("borderblocks.bypass");
    }

    @Override
    public boolean inDenyRegion(Location loc) {
        for (Border border : borders.values()) {
            if (border.getType() != Border.BorderBlockType.DENY) continue;
            if (!border.contains(loc)) continue;
            if (placed.getOrDefault(border.name(), false)) return true;
        }
        return false;
    }

    @Override
    public boolean isInAnyRegion(Location loc) {
        for (Border border : borders.values()) {
            if (!border.contains(loc)) continue;
            if (placed.getOrDefault(border.name(), false)) return true;
        }
        return false;
    }

    /** 某位置是否正好是某个已摆放的边界方块（BORDER 类型外壳且材质匹配）。 */
    private boolean isBorderBlockAt(Location loc) {
        for (Border border : borders.values()) {
            if (border.getType() != Border.BorderBlockType.BORDER) continue;
            if (!border.contains(loc)) continue;
            if (!placed.getOrDefault(border.name(), false)) continue;
            World w = border.getWorld();
            Block target = w.getBlockAt(loc.getBlockX(), loc.getBlockY(), loc.getBlockZ());
            if (border.outlineBlocks().contains(target) && target.getType() == border.getBorderMaterial()) {
                return true;
            }
        }
        return false;
    }

    @Override
    public String getSelectedBorder(Player player) {
        return selected.get(player.getUniqueId());
    }

    @Override
    public void selectBorder(Player player, String name) {
        selected.put(player.getUniqueId(), name);
    }
}
