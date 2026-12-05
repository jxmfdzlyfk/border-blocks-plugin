# Border Blocks

一个类似 Border Blocks 模组的 Paper 1.21.11 插件，仿照**我的世界基岩版**的边界方块/拒绝方块/允许方块三类方块设计。

## 三类方块（基岩版风格）

| 类型 | 名称 | 行为 |
|------|------|------|
| `border` | 边界方块 | 构成矩形外壳（outline）的方块，默认黑曜石，**不可被破坏**。 |
| `deny` | 拒绝方块 | 名单内的方块在边界区域内**禁止放置/破坏**。 |
| `allow` | 允许方块 | 名单内的方块在边界区域内**被允许**，名单外方块被禁止放置。 |

每条边界可独立配置 `type`、`borderMaterial`（边界方块材质）与 `blockList`（拒绝/允许名单），持久化到 `borders.json`。

## 命令

所有命令需要 `borderblocks.command` 权限（默认 OP）。

```
/border add <名称> <minX> <minY> <minZ> [maxX maxY maxZ] [type] [material] [list...]
/border remove <名称>
/border place <名称> [outline]
/border clear <名称>
/border select <名称|none>
/border type <名称> <border|deny|allow> [material] [list...]
/border listadd <名称> <方块...>
/border listrm <名称> <方块...>
/border list
```

示例：

```
# 创建边界方块（外壳，黑曜石）
/border add arena 0 64 0 10 74 10 border

# 创建拒绝方块区域（区域内不能放泥土/石头）
/border add no_dirt 0 64 0 10 74 10 deny DIRT STONE

# 创建允许方块区域（区域内只允许放玻璃）
/border add glass_room 0 64 0 10 74 10 allow GLASS

# 给已有边界添加名单
/border listadd no_dirt GRAVEL SAND
```

## 行为

- **place**：
  - `border`：摆放外壳方块（outline）。
  - `deny`：把区域内名单内的方块挖空。
  - `allow`：把区域内名单外的方块挖空（保留名单内的方块）。
- **clear**：
  - `border`：移除外壳方块。
  - `deny`/`allow`：把区域内部恢复为 AIR。
- **放置/破坏保护**：
  - 边界方块不可破坏、不可被覆盖。
  - 拒绝方块在区域内不可放置/破坏。
  - 允许方块区域里，名单外方块不可放置。

## 构建

```bash
bash fetch-deps.sh   # 首次下载依赖
bash build.sh        # 编译并打包 dist/BorderBlocks-1.0.0.jar
```

产物：`border-blocks/dist/BorderBlocks-1.0.0.jar`（可直接放入 Paper 服务器 plugins 目录）。

## 包结构

- `border-blocks-api`：纯 API 接口与实现（Border、BorderManager、BorderStorage、JsonBorderStorage、BorderBlocksAPI）。
- `border-blocks`：插件主类、命令、事件监听器、plugin.yml、config.yml。

## 配置

`config.yml`：

```yaml
border:
  prevent-placement: true
  prevent-break: true
  material: OBSIDIAN
```
