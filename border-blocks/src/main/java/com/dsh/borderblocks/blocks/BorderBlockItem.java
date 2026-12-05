package com.dsh.borderblocks.blocks;

import com.dsh.borderblocks.api.Border;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataContainer;

/**
 * 把边界方块做成"自定义命名物品"，让 OP 能在创造物品栏搜到、拿到后右键放置。
 * <p>由于 Paper 1.21.11 无法在运行时注册真·自定义方块，这里用"携带 NBT 标记的
 * 真实方块物品"作为放置媒介：外观 = 该边界使用的真实材质（如黑曜石），
 * 右键放置时把对应真实方块落到地面，并按三类规则管理通行/放置/破坏。
 */
public final class BorderBlockItem {

    /** 物品标记：记录该物品属于哪个边界。 */
    public static final NamespacedKey BORDER_KEY = new NamespacedKey("borderblocks", "dsh_border");
    /** 物品标记：记录该物品是"边界方块物品"。 */
    public static final NamespacedKey IS_BORDER_ITEM_KEY = new NamespacedKey("borderblocks", "dsh_border_item");

    private BorderBlockItem() {}

    /** 判断物品是否带指定标记。 */
    public static boolean hasMark(ItemStack stack, NamespacedKey key) {
        if (stack == null || !stack.hasItemMeta()) return false;
        ItemMeta meta = stack.getItemMeta();
        return meta.getPersistentDataContainer().has(key);
    }

    public static String getMark(ItemStack stack, NamespacedKey key) {
        if (stack == null || !stack.hasItemMeta()) return null;
        ItemMeta meta = stack.getItemMeta();
        return meta.getPersistentDataContainer().get(key, org.bukkit.persistence.PersistentDataType.STRING);
    }

    /**
     * 构造一个"边界方块物品"：用指定材质外观 + 自定义名 + 隐藏属性，
     * 使其在创造物品栏可搜索、可识别。
     */
    public static ItemStack create(String borderName, Material displayMaterial) {
        if (displayMaterial == null || displayMaterial == Material.AIR) {
            displayMaterial = Material.OBSIDIAN;
        }
        ItemStack stack = new ItemStack(displayMaterial);
        ItemMeta meta = stack.getItemMeta();
        if (meta != null) {
            PersistentDataContainer pdc = meta.getPersistentDataContainer();
            pdc.set(IS_BORDER_ITEM_KEY, org.bukkit.persistence.PersistentDataType.STRING, "true");
            pdc.set(BORDER_KEY, org.bukkit.persistence.PersistentDataType.STRING, borderName);
            meta.setDisplayName("§6§l边界方块 §7(" + borderName + ")");
            meta.addItemFlags(ItemFlag.HIDE_ATTRIBUTES, ItemFlag.HIDE_ENCHANTS);
            stack.setItemMeta(meta);
        }
        return stack;
    }

    /** 给玩家发放"边界方块物品"。 */
    public static void give(org.bukkit.entity.Player player, String borderName, Material displayMaterial, int amount) {
        ItemStack stack = create(borderName, displayMaterial);
        stack.setAmount(Math.max(1, Math.min(64, amount)));
        player.getInventory().addItem(stack);
    }
}

