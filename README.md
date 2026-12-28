# Starcatcher Test Kit · 捕星者测试工具包

为捕星者开发和钓鱼辅助模组回归测试提供可重复的钓鱼场景。首版面向 **Minecraft 26.4.1、NeoForge 26.4.1.5-beta、Starcatcher 6.2 或 6.4**。AutoFishS 为可选联动，未安装时仍可使用全部捕星者测试命令。

建议使用开启命令的单人测试世界。多人测试时，客户端和服务端都安装工具包及捕星者所需依赖。`/sctk` 需要与原版天气命令相同的权限。涉及玩家的命令由玩家执行，也可以通过 `execute as` 指定测试玩家。客户端界面命令使用 `/sctkview`。

## 复现一次石头鱼上钩

1. 运行 `/sctk rod starcatcher:bamboo_rod`，把背包里新增的竹钓竿拿到主手。
2. 运行 `/sctk next starcatcher:stonefish`，用 `/sctk status` 检查计划。
3. 手动朝水面抛竿，等鱼咬钩后收竿。此时才消耗一次指定选鱼，聊天栏应出现 `[SCTK] selected=starcatcher:stonefish`。错过咬钩不会消耗计划。
4. 需要连续重现时改用 `/sctk lock starcatcher:stonefish`。测试结束运行 `/sctk clear`。

若只测小游戏，手持钓竿运行 `/sctk play starcatcher:stonefish`。它会跳过等待咬钩，直接调用捕星者小游戏并记录结果。测试自动收竿、续抛或实际渔获时请使用 `next` 或 `lock`。

## 命令速查

输入命令后可用 Tab 补全。鱼种使用当前世界的捕星者鱼类注册 ID，钓竿使用物品 ID。

| 命令 | 作用 |
| --- | --- |
| `/sctk rod <item>` | 领取一根带捕星者钓竿标签的钓竿。背包没有空位时提示失败。 |
| `/sctk next <fish>` | 指定一次渔获。请在抛竿前设置。 |
| `/sctk lock <fish>` | 每次选鱼都使用指定鱼种，直至清除、替换或离线。 |
| `/sctk status`、`/sctk clear` | 查看或清除自己的计划。计划不写入存档或钓竿。 |
| `/sctk play <fish>` | 直接启动小游戏，不消耗选鱼计划。 |
| `/sctk env day`、`/sctk env night` | 将当前维度的默认时钟推进到日间或夜间标记。 |
| `/sctk env clear`、`rain`、`thunder` | 设置晴天、雨天或雷暴，持续 1200 游戏刻。 |
| `/sctkview guide` | 打开当前玩家的钓鱼图鉴。 |
| `/sctkview settings` | 打开捕星者设置和小游戏预览。 |
| `/sctkview fish <fish>` | 直接查看鱼种详情，允许查看未收录鱼种。 |

**环境命令会改变世界。** 天气影响服务器，时钟影响共享该时钟的维度。`/sctk clear` 只清除选鱼计划，不恢复天气或时间。要验证自然生成限制，请先清除计划。强制选鱼会绕过自然鱼池筛选，但不会创造钓点、改变群系或保证咬钩。

## AutoFishS 联动

客户端检测到 AutoFishS 后会增加以下命令。联动使用 AutoFishS 0.7.1 和 0.7.2 的界面构造方法及状态读取接口，不会改写 AutoFishS 的配置或源码开关。

| 命令 | 用途 |
| --- | --- |
| `/sctkview afs settings` | 打开 AutoFishS 设置。 |
| `/sctkview afs blacklist` | 打开黑名单。 |
| `/sctkview afs watch` | 状态改变时打印 `[SCTK] afs=...`，标记小游戏或设置预览及物品 ID。 |
| `/sctkview afs stop` | 停止观测。离线也会停止。 |

### 建议用例

- **黑名单**。拉黑石头鱼，运行一次 `play`，检查是否立即退出且没有命中。移除黑名单后再测。若要验证自动命中，请开启该功能，并确认鱼已收录或符合首次捕获的稀有度条件。
- **首次抛竿**。开启续抛，用 `next` 走实际流程。收竿后马上切走钓竿，再切回来，确认没有自动补抛。
- **预览隔离**。开启 `watch` 后打开捕星者设置。设置页继承小游戏界面，检查 `screen=preview` 时有无误点击、退出后有无意外续抛。
- **锦标赛**。在测试比赛中复用黑名单用例，检查 AutoFishS 是否显示比赛状态并保留玩家操作权。

### 自动检查小游戏结果

`play` 会在服务端日志写入成对的 `SCTK_TEST start` 和 `SCTK_TEST result`，用随机运行编号关联。单人开发客户端默认读取 `run/logs/latest.log`。外部测试实例请指定 `-Log`。脚本只检查已有记录，不启动游戏或代替玩家操作。

```powershell
./tools/Test-Catch.ps1 -Fish starcatcher:stonefish -Expect Failed
./tools/Test-Catch.ps1 -Fish starcatcher:stonefish -Expect Completed -MinHits 1
```

在捕星者 6.2 中，黑名单调用关闭界面后返回 `completed=false canceled=false`，脚本将其归为 `Failed`。自然失败也可能给出同样的结果，请结合退出时机、命中数和联动状态确认。只有宿主明确返回 `canceled=true` 才是 `Canceled`。

默认检查该鱼种最近启动的一轮。并行测试时用 `-RunId` 指定聊天栏显示的编号。可追加 `-Perfect` 要求完美渔获。没有对应结果、结果未到或断言失败时脚本抛出错误。结果反映捕星者的小游戏回调，不能单独证明操作来自 AutoFishS。

### 检查左下角状态文字

在 Windows 上用默认字体和原始分辨率截图，避免聊天框或其他模组遮挡左下角。用游戏实际的 GUI 缩放倍数替换示例中的 2。开启面板进入小游戏，按 F2 截图，再关闭面板截一张作对照。

```powershell
./tools/Test-Overlay.ps1 -Screenshot ./overlay-on.png -GuiScale 2 -Expect Visible
./tools/Test-Overlay.ps1 -Screenshot ./overlay-off.png -GuiScale 2 -Expect Hidden
```

脚本按状态文字的颜色和位置检查底部三到四行，能发现只绘制背景的回归。它不识别文字内容。图片缩放、自定义字体和着色器可能影响结果。

## 开发

使用 JDK 25。默认开发环境为捕星者 6.2，给构建或运行命令追加 `"-Pstarcatcher_version=6.4"` 可切换到 6.4。在项目根目录执行 `./gradlew build` 或 Windows 下的 `.\gradlew.bat build`。产物位于 `build/libs/`。用 `runClient` 启动开发客户端，联动测试时可将匹配的 AutoFishS JAR 放入已忽略的 `libs/`。

目前只实现 26.4.1。后续计划覆盖 Minecraft 1.21.1 至 26.4.1 之间捕星者实际发布过的版本。移植时优先复用选鱼计划和日志格式，分别核对宿主选鱼接口、客户端界面构造方法、时钟以及加载器事件。

## 许可

本项目的原创代码、脚本与文档采用 [CC0 1.0 Universal](LICENSE)。Gradle Wrapper 等第三方组件沿用各自的许可。
