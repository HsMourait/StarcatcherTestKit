# Starcatcher Test Kit · 捕星者测试工具包

Starcatcher Test Kit 是为捕星者和钓鱼辅助模组提供可重复钓鱼场景的测试工具。你可以直接打开指定鱼种的小游戏，也可以保留抛竿、等待咬钩和收竿的过程，只指定下一次选中的鱼。

## 安装与权限

- 本分支适用于 **Minecraft 26.1.2**、**NeoForge 26.1.2.130 或同一游戏版本的更新构建**，以及 **Starcatcher 3.x 至 6.x**。选择文件名以 `mc26.1.2-neoforge-sc3-6.jar` 结尾的工具包，只安装一份。
- 先安装捕星者及其前置，再将工具包 JAR 放入 `mods/`。在多人测试环境中，客户端和服务端都要安装。AutoFishS 为可选联动。
- 单人世界请开启命令。服务端命令 `/sctk` 所需权限与原版 `/weather` 相同。客户端命令 `/sctkview` 用于打开界面和查看状态。

## 快速上手

背包留出一个空位，用 `/sctk rod starcatcher:bamboo_rod` 领取竹钓竿，再把钓竿拿到主手。已有捕星者钓竿时可跳过领取步骤。

**只玩小游戏**

运行 `/sctk play starcatcher:stonefish` 即可开始。这个命令不会消耗已指定的下一条鱼。

- **捕星者 5、6** 会在聊天栏显示运行编号、完成情况、命中次数和是否完美捕获。
- **捕星者 3、4** 请先收起已抛出的鱼漂。独立小游戏没有服务端结果回调，聊天栏会提示 `result=unavailable`。要获得实际渔获，请使用下面的抛竿流程。

**从抛竿开始**

要测试自动收竿、续抛或实际渔获，先运行 `/sctk next starcatcher:stonefish`，再向水面抛竿。咬钩后收竿，看到 `[SCTK] selected=starcatcher:stonefish` 就表示选中了石头鱼。错过咬钩不会消耗这次指定。

输入命令时可按 **Tab** 补全。鱼种参数使用当前世界的捕星者鱼种 ID，钓竿参数使用物品 ID。

## 控制渔获

| 命令 | 效果 |
| --- | --- |
| `/sctk rod <item>` | 领取一根带有捕星者钓竿标签的钓竿。 |
| `/sctk play <fish>` | 使用主手钓竿直接开始指定鱼种的小游戏。 |
| `/sctk next <fish>` | 只指定下一次选鱼。 |
| `/sctk lock <fish>` | 每次都选中同一种鱼，直到更换、清除或离线。 |
| `/sctk status` | 查看当前玩家的选鱼设置。 |
| `/sctk clear` | 恢复自然选鱼。 |

在抛竿前使用 `next` 或 `lock`。两者会相互替换，只影响当前玩家。指定鱼种会绕过自然鱼池的筛选条件，但仍然需要合适的钓点和咬钩。要观察天气、时间或群系对自然渔获的影响，先用 `/sctk clear` 清除指定。

## 改变时间和天气

**环境命令会影响其他玩家。** 时间变化会影响共用该时钟的维度，天气变化会影响服务器。`/sctk clear` 不会恢复时间或天气。

| 命令 | 效果 |
| --- | --- |
| `/sctk env day`、`/sctk env night` | 将当前维度的默认时钟推进到白天或夜晚。 |
| `/sctk env clear`、`/sctk env rain`、`/sctk env thunder` | 切换为晴天、降雨或雷暴，持续 1200 游戏刻。 |

## 打开界面

| 命令 | 打开的界面 |
| --- | --- |
| `/sctkview guide` | 当前玩家的钓鱼图鉴 |
| `/sctkview fish <fish>` | 指定鱼种的详情，包括尚未收录的鱼 |
| `/sctkview settings` | 捕星者设置与小游戏预览 |

## AutoFishS 联动

安装 AutoFishS 后，可用 `/sctkview afs settings` 打开辅助设置，用 `/sctkview afs blacklist` 打开钓鱼黑名单。

要查看 AutoFishS 在钓鱼过程中如何切换状态，可以先执行 `/sctkview afs watch`，再开始钓鱼。状态变化时，聊天栏会显示辅助状态、界面类型和物品 ID。`screen=preview` 表示设置预览，`screen=minigame` 表示正在进行小游戏。执行 `/sctkview afs stop` 或离线即可停止观测。

## 构建与检查

使用 JDK 25，在项目根目录运行 `./gradlew build`，Windows 下使用 `.\gradlew.bat build`。构建产物位于 `build/libs/`。

[脚本使用说明](tools/README.md)介绍如何从日志检查小游戏结果、从截图检查 AutoFishS 状态面板。

## 许可

本项目的原创代码、脚本与文档采用 [CC0 1.0 Universal](LICENSE)。Gradle Wrapper 等第三方组件沿用各自的许可。
