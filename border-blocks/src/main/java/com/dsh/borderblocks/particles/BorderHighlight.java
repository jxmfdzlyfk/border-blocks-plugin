package com.dsh.borderblocks.particles;

import com.dsh.borderblocks.api.Border;
import com.dsh.borderblocks.api.BorderManager;
import com.dsh.borderblocks.api.BorderManagerImpl;
import org.bukkit.Color;
import org.bukkit.Particle;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;

import java.util.Map;
import java.util.Random;

/**
 * 边界粒子可视化（全部使用 1.21.11 原版内置粒子，与原版基岩版边界方块观感一致）：
 * <ul>
 *   <li>BORDER：边界方块（外壳，默认黑曜石）—— 外壳边缘持续飘 {@link Particle#PORTAL}
 *       （原版黑曜石/下界传送门同款粒子），选中该边界时改为更亮的红色
 *       {@link Particle#END_ROD} 粒子流，便于玩家一眼定位。</li>
 *   <li>DENY：拒绝方块 —— 区域内拒绝名单里的方块位置播放 {@link Particle#REVERSE_PORTAL}
 *       （反色传送门粒子），表示"这里禁止该方块"。</li>
 *   <li>ALLOW：允许方块 —— 区域内允许名单里的方块位置播放 {@link Particle#ENCHANT}
 *       （附魔金色粒子），表示"只有这里是合法的"。</li>
 * </ul>
 * 仅在边界 {@code place} 过（placed=true）且 {@code vanillaHighlight} 开启时工作；
 * 每个世界每秒采样一小部分方块，避免卡顿。
 */
public final class BorderHighlight {

    private static final Random RANDOM = new Random();

    private final BorderManager manager;
    private final BorderManagerImpl impl;
    private volatile boolean running;

    public BorderHighlight(BorderManager manager, BorderManagerImpl impl) {
        this.manager = manager;
        this.impl = impl;
    }

    /** 每 20 tick（1 秒）执行一次。 */
    public void tick() {
        if (!running) return;
        Map<String, Border> placed = impl.getPlacedBorders();
        if (placed.isEmpty()) return;
        for (Border border : placed.values()) {
            World world = border.getWorld();
            if (world == null || world.getPlayers().isEmpty()) continue;
            for (Block b : sampleBorder(border)) {
                emit(world, b, border, false);
            }
        }
    }

    /** 把指定方块位置上的高亮粒子发给观看中的玩家。 */
    public void emit(World world, Block block, Border border, boolean bright) {
        Particle p = particleFor(border, bright);
        if (p == null) return;
        org.bukkit.Location loc = block.getLocation().add(0.5, 0.5, 0.5);
        for (Player player : world.getPlayers()) {
            if (bright || manager.getSelectedBorder(player) == null ||
                    border.name().equals(manager.getSelectedBorder(player))) {
                world.spawnParticle(p, loc, 2, 0.15, 0.15, 0.15, 0.002);
            }
        }
    }

    private Particle particleFor(Border border, boolean bright) {
        switch (border.getType()) {
            case BORDER:
                return bright ? Particle.END_ROD : Particle.PORTAL;
            case DENY:
                return Particle.REVERSE_PORTAL;
            case ALLOW:
                return Particle.ENCHANT;
            default:
                return null;
        }
    }

    /**
     * 每个边界每秒最多采样的方块数（上限 400，按体积分摊，体量大时随机抽样）。
     */
    private static final int MAX_SAMPLES = 400;

    private java.util.List<Block> sampleBorder(Border border) {
        switch (border.getType()) {
            case BORDER: {
                var blocks = border.outlineBlocks();
                return sample(blocks, MAX_SAMPLES);
            }
            case DENY: {
                // 区域内属于拒绝名单的方块
                var out = new java.util.ArrayList<Block>();
                for (Block b : border.interiorBlocks()) {
                    if (border.getBlockList().contains(b.getType())) out.add(b);
                }
                return sample(out, MAX_SAMPLES);
            }
            case ALLOW: {
                // 区域内属于允许名单的方块
                var out = new java.util.ArrayList<Block>();
                for (Block b : border.interiorBlocks()) {
                    if (border.getBlockList().contains(b.getType())) out.add(b);
                }
                return sample(out, MAX_SAMPLES);
            }
            default:
                return java.util.List.of();
        }
    }

    private static java.util.List<Block> sample(java.util.Collection<Block> all, int max) {
        if (all.size() <= max) return new java.util.ArrayList<>(all);
        // 随机抽 max 个
        var list = new java.util.ArrayList<Block>(all);
        java.util.Collections.shuffle(list, RANDOM);
        return new java.util.ArrayList<>(list.subList(0, max));
    }

    public void start() { running = true; }
    public void stop() { running = false; }
}
