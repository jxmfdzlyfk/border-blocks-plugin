package com.dsh.borderblocks.blocks;

import com.dsh.borderblocks.api.Border;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Block;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Collection;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * 三类"功能方块"的登记与持久化。
 *
 * <p>功能方块 = 玩家（OP）在创造物品栏拿到的原版方块（屏障 / 结构空位 / 光源方块），
 * 放到世界后立即生效，无需任何命令。每个功能方块以自身为底，向上延伸
 * {@link #getHeight()} 格形成作用区（同一 x/z 的垂直柱）。
 */
public final class FunctionBlockStore {

    /** 一个功能方块的位置。 */
    public record Pos(String world, int x, int y, int z) {
        String key() {
            return world + ":" + x + "," + y + "," + z;
        }
    }

    private final Path file;
    private final Gson gson = new GsonBuilder().setPrettyPrinting().create();
    private final Logger logger;

    /** key → 类型。 */
    private final Map<String, Border.BorderBlockType> blocks = new ConcurrentHashMap<>();
    /** key → Pos（用于保存与遍历）。 */
    private final Map<String, Pos> positions = new ConcurrentHashMap<>();

    private Material borderMaterial = Material.BARRIER;
    private Material denyMaterial = Material.STRUCTURE_VOID;
    private Material allowMaterial = Material.LIGHT;
    private int height = 16;

    public FunctionBlockStore(Path dataFolder, Logger logger) {
        this.file = dataFolder.resolve("function-blocks.json");
        this.logger = logger;
    }

    /* ---------- 配置 ---------- */

    public void configure(Material border, Material deny, Material allow, int height) {
        if (border != null) this.borderMaterial = border;
        if (deny != null) this.denyMaterial = deny;
        if (allow != null) this.allowMaterial = allow;
        if (height > 0) this.height = height;
    }

    public Material getBorderMaterial() { return borderMaterial; }
    public Material getDenyMaterial() { return denyMaterial; }
    public Material getAllowMaterial() { return allowMaterial; }
    public int getHeight() { return height; }

    /** 按材质判断它是哪一类功能方块；不是功能方块材质返回 null。 */
    public Border.BorderBlockType kindOf(Material material) {
        if (material == null) return null;
        if (material == borderMaterial) return Border.BorderBlockType.BORDER;
        if (material == denyMaterial) return Border.BorderBlockType.DENY;
        if (material == allowMaterial) return Border.BorderBlockType.ALLOW;
        return null;
    }

    /* ---------- 登记 ---------- */

    public void register(Block block, Border.BorderBlockType kind) {
        Pos pos = new Pos(block.getWorld().getName(), block.getX(), block.getY(), block.getZ());
        String key = pos.key();
        blocks.put(key, kind);
        positions.put(key, pos);
        save();
    }

    public boolean unregister(Block block) {
        String key = new Pos(block.getWorld().getName(), block.getX(), block.getY(), block.getZ()).key();
        boolean removed = blocks.remove(key) != null;
        positions.remove(key);
        if (removed) save();
        return removed;
    }

    /** 该方块位置本身是否是功能方块；是则返回其类型。 */
    public Border.BorderBlockType kindAt(Block block) {
        String key = new Pos(block.getWorld().getName(), block.getX(), block.getY(), block.getZ()).key();
        return blocks.get(key);
    }

    /**
     * 查找"覆盖"该位置的功能方块类型：某功能方块的作用区包含此位置（同一 x/z，
     * y 在 (by, by+height]）。多个重叠时按先找到的返回。
     */
    public Border.BorderBlockType coveringKind(Location loc) {
        if (loc.getWorld() == null) return null;
        String world = loc.getWorld().getName();
        int x = loc.getBlockX(), y = loc.getBlockY(), z = loc.getBlockZ();
        for (Map.Entry<String, Border.BorderBlockType> e : blocks.entrySet()) {
            Pos p = positions.get(e.getKey());
            if (p == null) continue;
            if (!p.world().equals(world) || p.x() != x || p.z() != z) continue;
            if (y > p.y() && y <= p.y() + height) {
                return e.getValue();
            }
        }
        return null;
    }

    public Collection<Pos> allPositions() {
        return positions.values();
    }

    public boolean isEmpty() {
        return blocks.isEmpty();
    }

    /* ---------- 持久化 ---------- */

    public void load() {
        blocks.clear();
        positions.clear();
        if (!Files.exists(file)) return;
        try {
            String json = Files.readString(file);
            JsonObject root = JsonParser.parseString(json).getAsJsonObject();
            if (root.has("height")) height = root.get("height").getAsInt();
            JsonArray arr = root.getAsJsonArray("blocks");
            if (arr == null) return;
            for (JsonElement element : arr) {
                JsonObject obj = element.getAsJsonObject();
                String world = obj.get("world").getAsString();
                int x = obj.get("x").getAsInt();
                int y = obj.get("y").getAsInt();
                int z = obj.get("z").getAsInt();
                Border.BorderBlockType kind = Border.BorderBlockType.valueOf(obj.get("type").getAsString());
                Pos pos = new Pos(world, x, y, z);
                blocks.put(pos.key(), kind);
                positions.put(pos.key(), pos);
            }
            logger.info("Loaded " + blocks.size() + " function blocks.");
        } catch (IOException | RuntimeException e) {
            logger.log(Level.SEVERE, "Failed to read function-blocks.json", e);
        }
    }

    /** 保存（供 onDisable 调用）。 */
    public void save() {
        try {
            if (file.getParent() != null && !Files.exists(file.getParent())) {
                Files.createDirectories(file.getParent());
            }
            JsonObject root = new JsonObject();
            root.addProperty("height", height);
            JsonArray arr = new JsonArray();
            for (Map.Entry<String, Border.BorderBlockType> e : blocks.entrySet()) {
                Pos p = positions.get(e.getKey());
                if (p == null) continue;
                JsonObject obj = new JsonObject();
                obj.addProperty("world", p.world());
                obj.addProperty("x", p.x());
                obj.addProperty("y", p.y());
                obj.addProperty("z", p.z());
                obj.addProperty("type", e.getValue().name());
                arr.add(obj);
            }
            root.add("blocks", arr);
            Files.writeString(file, gson.toJson(root));
        } catch (IOException e) {
            logger.log(Level.SEVERE, "Failed to write function-blocks.json", e);
        }
    }

    /** 世界卸载时不动数据；返回某世界是否仍被引用（预留）。 */
    public boolean hasWorld(String worldName) {
        World w = Bukkit.getWorld(worldName);
        return w != null;
    }
}
