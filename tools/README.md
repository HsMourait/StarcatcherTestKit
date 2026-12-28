# 检查小游戏结果和状态面板

在仓库根目录用 PowerShell 运行脚本。脚本读取已有的日志或截图，检查不通过时抛出错误。

使用开发客户端时，在项目根目录运行 `./gradlew runClient`（Windows 使用 `.\gradlew.bat runClient`）。默认加载捕星者 6.4。要切换开发客户端的捕星者版本，可在 `runClient` 后追加 `"-Pstarcatcher_version=6.2"`。该参数只切换运行依赖。要同时加载 AutoFishS，可将匹配的 JAR 放入 `libs/`。

## 从日志检查小游戏结果

此脚本需要捕星者 5 或 6 提供的服务端结果回调。

手持捕星者钓竿，运行 `/sctk play starcatcher:sea_bass` 并完成小游戏。下面的命令要求最近一轮海鲈鱼小游戏成功，且至少命中一次。

```powershell
./tools/Test-Catch.ps1 -Fish starcatcher:sea_bass -Expect Completed -MinHits 1
```

- 默认读取 `run/logs/latest.log`。使用其他实例时，用 `-Log` 指定服务端日志文件。只有 `/sctk play` 会生成脚本所需的开始和结果记录。
- 默认按鱼种查找最近**开始**的一轮。若这轮还没有结果，检查会失败。多名玩家同时测试时，用 `-RunId` 指定聊天栏显示的运行编号。
- `-Expect` 可取 `Completed`（默认）、`Failed` 或 `Canceled`。加上 `-Perfect` 可要求完美捕获。

脚本按捕星者返回的结果判断。只有 `canceled=true` 才归为 `Canceled`。提前关闭小游戏和自然失败都可能得到 `Failed`，因此单看结果无法确认是否触发了黑名单，也无法区分手动命中和自动命中。

## 从截图检查 AutoFishS 状态文字

在 Windows 上使用默认字体，进入捕星者小游戏，按 F2 保存原始截图。分别在开启和关闭状态面板时截图，确保聊天框和其他界面没有遮挡左下角。将下面的文件名和 `-GuiScale` 换成实际截图路径和游戏界面缩放倍数。

```powershell
./tools/Test-Overlay.ps1 -Screenshot ./overlay-on.png -GuiScale 2 -Expect Visible
./tools/Test-Overlay.ps1 -Screenshot ./overlay-off.png -GuiScale 2 -Expect Hidden
```

脚本按文字位置和颜色检查面板的三到四行文字。只有背景的面板无法通过 `Visible` 检查。脚本不识别文字内容，缩放过的截图、自定义字体和着色器可能影响判断。

[返回工具包说明](../README.md)
