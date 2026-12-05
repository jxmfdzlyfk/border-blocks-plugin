package com.dsh.borderblocks.commands;

import com.dsh.borderblocks.BorderBlocksPlugin;
import com.dsh.borderblocks.api.Border;
import com.dsh.borderblocks.api.BorderManager;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

public final class BorderCommand implements CommandExecutor, TabCompleter {

    private final BorderBlocksPlugin plugin;

    public BorderCommand(BorderBlocksPlugin plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage("Border Blocks 命令只能由玩家执行。");
            return true;
        }
        BorderManager manager = plugin.getBorderManager();

        if (args.length == 0) {
            help(player);
            return true;
        }

        switch (args[0].toLowerCase()) {
            case "list" -> {
                List<Border> borders = manager.getBorders();
                if (borders.isEmpty()) {
                    player.sendMessage("当前没有保存的边界。");
                } else {
                    player.sendMessage("边界列表（" + borders.size() + "）：");
                    for (Border b : borders) {
                        player.sendMessage("  " + b.name() + " [" + b.getType() + "] " +
                                b.getMin().getBlockX() + "," + b.getMin().getBlockY() + "," + b.getMin().getBlockZ() +
                                " -> " +
                                b.getMax().getBlockX() + "," + b.getMax().getBlockY() + "," + b.getMax().getBlockZ());
                        if (!b.getBlockList().isEmpty()) {
                            player.sendMessage("    方块名单: " + b.getBlockList().stream()
                                    .map(Material::name).toList());
                        }
                    }
                }
            }
            case "add" -> {
                // /border add <名称> <minX> <minY> <minZ> [maxX maxY maxZ] [type] [material] [list...]
                if (args.length < 5) {
                    player.sendMessage("用法: /border add <名称> <minX> <minY> <minZ> [maxX maxY maxZ] [type] [material] [list...]");
                    return true;
                }
                String name = args[1];
                World world = player.getWorld();
                Location min;
                Location max;
                try {
                    min = new Location(world, parse(args[2]), parse(args[3]), parse(args[4]));
                    if (args.length >= 8) {
                        max = new Location(world, parse(args[5]), parse(args[6]), parse(args[7]));
                    } else {
                        max = min.clone().add(0, 10, 0);
                    }
                } catch (NumberFormatException e) {
                    player.sendMessage("坐标不是有效数字。");
                    return true;
                }
                if (!min.getWorld().equals(world)) {
                    player.sendMessage("边界必须在当前世界内。");
                    return true;
                }

                Border.BorderBlockType type = Border.BorderBlockType.BORDER;
                Material material = Material.OBSIDIAN;
                Set<Material> list = new LinkedHashSet<>();

                // 从第 8 个参数（index=8）开始解析可选 [type] [material] [list...]
                int idx = 8;
                if (args.length > idx && isEnumName(args[idx], "border", "deny", "allow")) {
                    type = parseType(args[idx]);
                    idx++;
                }
                if (args.length > idx && isMaterialName(args[idx])) {
                    material = Material.matchMaterial(args[idx]);
                    idx++;
                }
                for (; idx < args.length; idx++) {
                    Material m = Material.matchMaterial(args[idx]);
                    if (m != null && m != Material.AIR) {
                        list.add(m);
                    }
                }
                // DENY/ALLOW 类型至少需要一个方块名单
                if ((type == Border.BorderBlockType.DENY || type == Border.BorderBlockType.ALLOW) && list.isEmpty()) {
                    player.sendMessage(type + " 类型必须至少提供一个方块名单。");
                    return true;
                }

                Border border = new Border(name, world, min, max, type, material, list);
                boolean isNew = manager.addBorder(name, border, type, material, list);
                manager.saveBorders();
                player.sendMessage((isNew ? "已添加" : "已更新") + "边界 " + name + " (" + type + ")" +
                        (list.isEmpty() ? "" : " [" + list.size() + " 个方块]"));
            }
            case "remove" -> {
                if (args.length < 2) {
                    player.sendMessage("用法: /border remove <名称>");
                    return true;
                }
                boolean removed = manager.removeBorder(args[1]);
                if (removed) {
                    manager.saveBorders();
                    player.sendMessage("已移除边界 " + args[1]);
                } else {
                    player.sendMessage("未找到边界 " + args[1]);
                }
            }
            case "place" -> {
                if (args.length < 2) {
                    player.sendMessage("用法: /border place <名称> [outline]");
                    return true;
                }
                boolean outline = args.length >= 3 && args[2].equalsIgnoreCase("outline");
                boolean ok = manager.placeBorder(args[1], outline);
                player.sendMessage(ok ? "已放置/清除边界 " + args[1] : "放置失败：世界未加载或没有可操作方块。");
            }
            case "clear" -> {
                if (args.length < 2) {
                    player.sendMessage("用法: /border clear <名称>");
                    return true;
                }
                boolean ok = manager.clearBorder(args[1]);
                player.sendMessage(ok ? "已清除边界 " + args[1] : "清除失败。");
            }
            case "select" -> {
                if (args.length < 2) {
                    player.sendMessage("用法: /border select <名称|none>");
                    return true;
                }
                if (args[1].equalsIgnoreCase("none")) {
                    manager.selectBorder(player, null);
                    player.sendMessage("已取消选中。");
                } else {
                    manager.selectBorder(player, args[1]);
                    player.sendMessage("已选中边界 " + args[1]);
                }
            }
            case "type" -> {
                // /border type <名称> <border|deny|allow> [material] [list...]
                if (args.length < 3) {
                    player.sendMessage("用法: /border type <名称> <border|deny|allow> [material] [list...]");
                    return true;
                }
                Border border = findBorder(manager, args[1]);
                if (border == null) {
                    player.sendMessage("未找到边界 " + args[1]);
                    return true;
                }
                Border.BorderBlockType newType = parseType(args[2]);
                Material newMaterial = border.getBorderMaterial();
                Set<Material> newList = border.getBlockList();
                int idx = 3;
                if (args.length > idx && isMaterialName(args[idx])) {
                    newMaterial = Material.matchMaterial(args[idx]);
                    idx++;
                }
                for (; idx < args.length; idx++) {
                    Material m = Material.matchMaterial(args[idx]);
                    if (m != null && m != Material.AIR) newList.add(m);
                }
                if ((newType == Border.BorderBlockType.DENY || newType == Border.BorderBlockType.ALLOW)
                        && newList.isEmpty()) {
                    player.sendMessage("DENY/ALLOW 必须至少一个方块名单。");
                    return true;
                }
                manager.addBorder(border.name(), border, newType, newMaterial, newList);
                manager.saveBorders();
                player.sendMessage("已将 " + border.name() + " 改为 " + newType);
            }
            case "listadd" -> {
                // /border listadd <名称> <方块...>
                if (args.length < 3) {
                    player.sendMessage("用法: /border listadd <名称> <方块...>");
                    return true;
                }
                Border border = findBorder(manager, args[1]);
                if (border == null) {
                    player.sendMessage("未找到边界 " + args[1]);
                    return true;
                }
                Set<Material> list = new LinkedHashSet<>(border.getBlockList());
                int added = 0;
                for (int i = 2; i < args.length; i++) {
                    Material m = Material.matchMaterial(args[i]);
                    if (m != null && m != Material.AIR && !list.contains(m)) {
                        list.add(m);
                        added++;
                    }
                }
                manager.addBorder(border.name(), border, border.getType(), border.getBorderMaterial(), list);
                manager.saveBorders();
                player.sendMessage("已添加 " + added + " 个方块到 " + args[1]);
            }
            case "listrm" -> {
                // /border listrm <名称> <方块...>
                if (args.length < 3) {
                    player.sendMessage("用法: /border listrm <名称> <方块...>");
                    return true;
                }
                Border border = findBorder(manager, args[1]);
                if (border == null) {
                    player.sendMessage("未找到边界 " + args[1]);
                    return true;
                }
                Set<Material> list = new LinkedHashSet<>(border.getBlockList());
                int removed = 0;
                for (int i = 2; i < args.length; i++) {
                    Material m = Material.matchMaterial(args[i]);
                    if (m != null && list.remove(m)) removed++;
                }
                manager.addBorder(border.name(), border, border.getType(), border.getBorderMaterial(), list);
                manager.saveBorders();
                player.sendMessage("已移除 " + removed + " 个方块，剩余 " + list.size());
            }
            case "item" -> {
                // /border item [数量] —— 给自己发放当前选中边界的"边界方块物品"
                if (!player.isOp()) {
                    player.sendMessage("只有 OP 可以获取边界方块物品。");
                    return true;
                }
                String sel = plugin.getBorderManager().getSelectedBorder(player);
                if (sel == null) {
                    player.sendMessage("先用 /border select <名称> 选中一个边界，再 /border item。");
                    return true;
                }
                Border border = findBorder(plugin.getBorderManager(), sel);
                if (border == null) {
                    player.sendMessage("未找到边界 " + sel);
                    return true;
                }
                int amount = 1;
                if (args.length >= 2) {
                    try { amount = Integer.parseInt(args[1]); } catch (NumberFormatException ignored) {}
                }
                com.dsh.borderblocks.blocks.BorderBlockItem.give(player, border.name(),
                        border.getBorderMaterial(), amount);
                player.sendMessage("已发放 " + amount + " 个「边界方块(" + border.name() + ")」，" +
                        "右键放置到地面即可。创造物品栏也可搜索到它。");
            }
            case "help", "?" -> help(player);
            default -> {
                player.sendMessage("未知子命令，输入 /border help 查看帮助。");
            }
        }
        return true;
    }

    private Border findBorder(BorderManager manager, String name) {
        return manager.getBorders().stream()
                .filter(b -> b.name().equalsIgnoreCase(name))
                .findFirst().orElse(null);
    }

    private void help(Player player) {
        player.sendMessage("=== Border Blocks（仿基岩版）===");
        player.sendMessage("/border add <名称> <minX> <minY> <minZ> [maxX maxY maxZ] [type] [material] [list...]");
        player.sendMessage("/border remove <名称> - 移除边界");
        player.sendMessage("/border place <名称> [outline] - 放置/清除边界方块");
        player.sendMessage("/border clear <名称> - 清除边界方块");
        player.sendMessage("/border select <名称|none> - 选中边界");
        player.sendMessage("/border type <名称> <border|deny|allow> [material] [list...] - 改类型");
        player.sendMessage("/border listadd <名称> <方块...> - 往名单加方块");
        player.sendMessage("/border listrm <名称> <方块...> - 从名单移除方块");
        player.sendMessage("/border item [数量] - OP：发放选中边界的「边界方块」物品（右键放置，创造物品栏可搜到）");
        player.sendMessage("/border list - 列出所有边界");
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        if (args.length == 1) {
            return Arrays.asList("add", "remove", "place", "clear", "select", "type",
                    "listadd", "listrm", "item", "list", "help");
        }
        if (args.length == 2) {
            return plugin.getBorderManager().getBorders().stream().map(Border::name).toList();
        }
        if (args.length == 3 && args[0].equalsIgnoreCase("select")) {
            List<String> names = new ArrayList<>(plugin.getBorderManager().getBorders().stream().map(Border::name).toList());
            names.add("none");
            return names;
        }
        if (args.length == 3 && args[0].equalsIgnoreCase("type")) {
            return Arrays.asList("border", "deny", "allow");
        }
        if (args.length == 3 && args[0].equalsIgnoreCase("place")) {
            return Arrays.asList("outline", "surface");
        }
        return List.of();
    }

    private boolean isEnumName(String s, String... names) {
        String lower = s.toLowerCase();
        for (String n : names) if (n.equalsIgnoreCase(lower)) return true;
        return false;
    }

    private boolean isMaterialName(String s) {
        // 排除与 type 枚举冲突的单词
        if (isEnumName(s, "border", "deny", "allow")) return false;
        return Material.matchMaterial(s) != null;
    }

    private Border.BorderBlockType parseType(String s) {
        if (s.equalsIgnoreCase("border")) return Border.BorderBlockType.BORDER;
        if (s.equalsIgnoreCase("deny")) return Border.BorderBlockType.DENY;
        if (s.equalsIgnoreCase("allow")) return Border.BorderBlockType.ALLOW;
        return Border.BorderBlockType.BORDER;
    }

    private double parse(String s) {
        return Double.parseDouble(s);
    }
}
