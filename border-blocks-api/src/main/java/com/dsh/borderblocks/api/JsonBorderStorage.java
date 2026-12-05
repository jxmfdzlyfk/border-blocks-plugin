package com.dsh.borderblocks.api;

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

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.Set;
import java.util.function.BiConsumer;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * 使用 Gson 把边界保存到 data/borders.json。
 */
public class JsonBorderStorage implements BorderStorage {

    private final Path file;
    private final Gson gson = new GsonBuilder().setPrettyPrinting().create();
    private final Logger logger = Logger.getLogger(JsonBorderStorage.class.getName());

    public JsonBorderStorage(Path dataFolder) {
        this.file = dataFolder.resolve("borders.json");
    }

    @Override
    public void load(BiConsumer<String, Border> consumer) {
        if (!Files.exists(file)) {
            return;
        }
        try {
            String json = Files.readString(file);
            JsonObject root = JsonParser.parseString(json).getAsJsonObject();
            JsonArray arr = root.getAsJsonArray("borders");
            if (arr == null) return;
            for (JsonElement element : arr) {
                JsonObject obj = element.getAsJsonObject();
                String name = obj.get("name").getAsString();
                String worldName = obj.get("world").getAsString();
                World world = Bukkit.getWorld(worldName);
                if (world == null) {
                    logger.warning("Border world '" + worldName + "' not found, skipping.");
                    continue;
                }
                double[] min = toArray(obj.getAsJsonArray("min"));
                double[] max = toArray(obj.getAsJsonArray("max"));

                Border.BorderBlockType type;
                Material borderMaterial;
                Set<Material> blockList;

                if (obj.has("type")) {
                    type = Border.BorderBlockType.valueOf(obj.get("type").getAsString());
                } else if (obj.has("state")) {
                    // 兼容旧字段
                    Border.BlockState legacy = Border.BlockState.valueOf(obj.get("state").getAsString());
                    type = legacy == Border.BlockState.SOLID ? Border.BorderBlockType.BORDER
                            : Border.BorderBlockType.ALLOW;
                } else {
                    type = Border.BorderBlockType.BORDER;
                }
                borderMaterial = obj.has("borderMaterial")
                        ? Material.matchMaterial(obj.get("borderMaterial").getAsString())
                        : Material.OBSIDIAN;
                if (borderMaterial == null) borderMaterial = Material.OBSIDIAN;

                blockList = new LinkedHashSet<>();
                if (obj.has("blockList")) {
                    JsonArray listArr = obj.getAsJsonArray("blockList");
                    if (listArr != null) {
                        for (JsonElement e : listArr) {
                            Material m = Material.matchMaterial(e.getAsString());
                            if (m != null && m != Material.AIR) {
                                blockList.add(m);
                            }
                        }
                    }
                }

                Location minLoc = new Location(world, min[0], min[1], min[2]);
                Location maxLoc = new Location(world, max[0], max[1], max[2]);
                Border border = new Border(name, world, minLoc, maxLoc, type, borderMaterial, blockList);
                consumer.accept(name, border);
            }
        } catch (IOException e) {
            logger.log(Level.SEVERE, "Failed to read borders.json", e);
        }
    }

    @Override
    public void save(Collection<Border> borders) {
        try {
            if (!Files.exists(file.getParent())) {
                Files.createDirectories(file.getParent());
            }
            JsonObject root = new JsonObject();
            JsonArray arr = new JsonArray();
            for (Border border : borders) {
                JsonObject obj = new JsonObject();
                obj.addProperty("name", border.name());
                obj.addProperty("world", border.getWorld().getName());
                obj.add("min", toJsonArray(border.getMin()));
                obj.add("max", toJsonArray(border.getMax()));
                obj.addProperty("type", border.getType().name());
                obj.addProperty("borderMaterial", border.getBorderMaterial().name());
                JsonArray listArr = new JsonArray();
                for (Material m : border.getBlockList()) {
                    listArr.add(m.name());
                }
                obj.add("blockList", listArr);
                arr.add(obj);
            }
            root.add("borders", arr);
            Files.writeString(file, gson.toJson(root));
        } catch (IOException e) {
            logger.log(Level.SEVERE, "Failed to write borders.json", e);
        }
    }

    private static double[] toArray(JsonArray arr) {
        double[] out = new double[3];
        for (int i = 0; i < 3; i++) {
            out[i] = arr.get(i).getAsDouble();
        }
        return out;
    }

    private static JsonArray toJsonArray(Location loc) {
        JsonArray arr = new JsonArray();
        arr.add(loc.getX());
        arr.add(loc.getY());
        arr.add(loc.getZ());
        return arr;
    }
}
