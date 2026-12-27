# 俄罗斯方块 · 安卓版

把 Windows 上的「俄罗斯方块 · Python 版」完整移植到安卓手机：原生 Android Java + 自绘 `View`，**零第三方依赖、免 Gradle、全程离线**。自动演示继续使用 **El-Tetris 六特征位棋盘策略**，中文点评由内置文案池生成，不联网、不调用任何模型或第三方库。

主要 Java 源码由本机 LM Studio 上的本地模型 `qwen2.5-coder-14b` 生成，再经人工审查、修补、编译与测试。

## 安装包

- 可直接安装的签名 APK：`dist/Tetris-Android-v1.1.2.apk`（约 48 KB）
- 包名 `com.pookywu.tetris`，应用名「俄罗斯方块」，版本 1.1.2，minSdk 24（Android 7.0+），targetSdk 34
- 1.1.1 调整：启动页「退出游戏」按钮与「开始游戏」统一为 320×88 同尺寸、同字号（配色保持不变）
- 1.1.2 调整：启动页最高分只显示分数，不再显示取得时间（游戏内面板仍显示取得时间）
- 1.0.1 修复：幽灵落点 `ghostY()` 死循环导致首帧绘制卡死（真机表现为安装后打开黑屏/闪退）
- 1.1.0 新增/修复：启动页（「开始游戏」/「退出游戏」两个按钮）；手机手势失效修复——手势不再限定棋盘区域，除底部按钮与确认框外整屏（棋盘、右侧面板、空白区）都可点按旋转、左右滑移动、下滑硬降、长按暂存，且不再依赖单指 pointerId；自动演示中手动操作会自动接管为手动，重开也会退出自动演示
- 仅申请 `VIBRATE`（震动）权限；不申请网络权限
- 使用工程内调试签名 `keystore/debug.keystore`（口令 `android`）；如需上架应用商店请替换为正式签名

安装：把 APK 传到手机，允许「安装未知来源应用」后点击安装即可。

## 与 Python 版一致的核心玩法

| 项目 | 说明 |
| --- | --- |
| 出块 | 7-bag 随机，面板预览接下来 3 个方块 |
| 暂存 | 存入/交换暂存区，同一个方块落地前只能暂存一次 |
| 计分 | 旧规则 ÷10 取整：单行 10、双行 30、三行 50、四行 80（× 当前等级）；硬降 `距离 × 2 ÷ 10`（每 5 格 +1） |
| 连击 | 连续消行从第二次起额外 `5 × 连击数 × 等级`；未消行清零 |
| 等级 | 每累计消 10 行升 1 级，重力间隔从约 560ms 逐级缩短到 90ms |
| 锁定延迟 | 落地后 450ms 缓冲，期间移动/旋转可刷新（每块最多 8 次） |
| 动画 | 消行整行白色闪烁 160ms；硬降距离 ≥3 格显示同色拖影 120ms；幽灵落点虚线框 |
| 自动演示 | 移植 Python 版 El-Tetris 六特征评估（落点高度/消行/行内变化/列内变化/空洞/井深），每 45ms 执行一步微操作 |
| 点评 | 消行/连击/终局从内置文案池随机挑一句中文短评，避免连续重复，保留最近 3 条 |
| 最高分 | 存 `{"best":390,"at":"2026-12-26 21:56"}`（24 小时制到分），旧存档缺时间时用文件修改时间回填；清除最高分需确认 |
| 音效 | 移动/旋转/暂存/落底/硬降/消行/四连消/点评/终局，由 `AudioTrack` 在内存中合成（22050Hz 16bit 正弦波短音），可静音 |
| 配色 | `#0b1220` 背景、`#111c33` 面板、`#1e293b` 网格、`#e2e8f0` 文字、`#38bdf8` 强调色与 7 种方块色均与 Python 版一致 |

## 安卓版界面与操作

界面保持 576×1024 的 9:16 竖屏逻辑画布，按屏幕等比缩放并居中（留白区域填充背景色），适配不同分辨率与刘海屏；全屏沉浸、屏幕常亮、锁定竖屏。

- **启动页**：打开应用先显示启动页（装饰方块、标题、最高分（仅分数）、「开始游戏」「退出游戏」两个同尺寸按钮及手势/按钮说明）；点「开始游戏」进入游戏，点「退出游戏」或按系统返回键直接退出；启动页不计时、不推进方块
- **手势**（除底部按钮与确认框外，整屏任意位置均可：棋盘、右侧面板、空白区）
  - 左右滑动：左右移动（每滑过约 0.7 格移动 1 格，可连续滑）
  - 点按：顺时针旋转（手指位移不超过约 16 逻辑像素才算点按）
  - 下滑：硬降
  - 长按约 0.35 秒：暂存
- **底部触控按钮**
  - 第一行：`←`、`→`、`旋转`
  - 第二行：`暂存`、`硬降`、`自动`（开启时绿色高亮，纯本地 El-Tetris 演示）
  - 第三行：`暂停/继续`、`静音`（已静音时橙色高亮）、`重开`、`清最高`
- **退出**：游戏中按系统返回键或返回手势，在棋盘内弹出确认框（点「确定退出」或「取消」）；启动页按返回键直接退出；「清最高」同样在棋盘内确认，弹框期间游戏自动暂停
- **震动反馈**：移动/旋转/暂存/硬降/消行/四连消/终局均有不同时长震动
- **底部卡片布局**：左侧为触控按钮区 + 手势提示，右侧从上到下为「游戏点评（最近 3 条）」「本局数据」「模式」「声音」

右上信息面板与 Python 版一致：标题「俄罗斯方块」+ 副标题「安卓版 · 离线运行」、得分、最高分与取得时间、消行/等级/连击、暂存框、3 个预览框。

## 工程结构

```
tetris-android/
├── AndroidManifest.xml                 竖屏 Activity、VIBRATE 权限、minSdk 24 / targetSdk 34
├── build.ps1                           免 Gradle 构建脚本（测试→aapt2→javac→d8→打包→zipalign→签名）
├── README.md
├── dist/
│   └── Tetris-Android-v1.1.2.apk       已签名可安装 APK
├── keystore/
│   └── debug.keystore                  调试签名（storepass/keypass: android，alias: androiddebugkey）
├── res/
│   ├── values/                         strings.xml / colors.xml / styles.xml
│   └── mipmap-*/ic_launcher.png        48/72/96/144/192 五档启动图标
├── src/com/pookywu/tetris/
│   ├── TetrisGame.java                 纯逻辑：棋盘、7 方块、7-bag、踢墙旋转、暂存、消行/连击/计分、硬降记录
│   ├── ElTetris.java                   El-Tetris 六特征评估、所有落点排序、微操作规划
│   ├── Quips.java                      中文点评文案池与生成（避免连续重复）
│   ├── HighScores.java                 最高分 JSON 读写（分数 + 取得时间）
│   ├── Layout.java                     逻辑坐标、颜色、按钮/对话框/启动页按钮矩形与命中检测
│   ├── Renderer.java                   棋盘 / 面板 / 底部卡片绘制
│   ├── OverlayRenderer.java            点评区、暂停/结束面板、确认框、顶部提示
│   ├── StartRenderer.java              启动页绘制（装饰方块、标题、最高分、开始/退出按钮）
│   ├── GameView.java                   启动页/游戏状态、游戏循环、重力/锁定延迟、自动演示调度、手势与按钮、确认流、震动
│   ├── SoundFx.java                    AudioTrack 内存合成音效与静音
│   └── MainActivity.java               沉浸式全屏、屏幕常亮、生命周期、返回键
├── tests/com/pookywu/tetris/
│   └── LogicTest.java                  纯 JVM 单元测试（18 项）
└── tools/
    └── make_icon.py                    用 Python 标准库生成启动图标 PNG
```

## 构建

环境要求（缺一不可）：

1. **JDK 17**（`JAVA_HOME` 或 PATH 中可找到 `javac`）
2. **Android build-tools 34.0.0**（目录需包含 `aapt2.exe`、`zipalign.exe`、`lib/d8.jar`、`lib/apksigner.jar`）
3. **Android platform android-34**（`android.jar`）

在项目目录执行：

```powershell
.\build.ps1
```

或显式指定路径（也可用环境变量 `JAVA_HOME`、`ANDROID_BUILD_TOOLS`、`ANDROID_PLATFORM_JAR`）：

```powershell
.\build.ps1 -JdkHome <JDK17目录> -BuildToolsDir <build-tools\34.0.0目录> -AndroidJar <platforms\android-34\android.jar>
.\build.ps1 -SkipTests        # 跳过 JVM 单元测试
```

脚本步骤：

1. `javac --release 8` 编译纯逻辑类 + `LogicTest` 并在 JVM 上运行（`ALL TESTS PASSED` 才继续）
2. `aapt2 compile` 资源 → `aapt2 link`（生成 `R.java` 与资源 APK）
3. `javac -source 8 -target 8 -bootclasspath android.jar` 编译 Android 源码
4. `d8 --release --min-api 24` 生成 `classes.dex`
5. 将 `classes.dex` 加入 APK → `zipalign -f 4` 对齐
6. `apksigner sign` 签名 → `apksigner verify` 与 `aapt2 dump badging` 输出校验信息

说明：

- 若工程路径包含中文等非 ASCII 字符，`aapt2`（Windows 原生程序）无法打开目录，脚本会自动把 `res/` 与 `AndroidManifest.xml` 暂存到 `%TEMP%\tetris_android_build` 的纯 ASCII 工作目录中构建，最终 APK 仍输出到 `dist/`。
- 首次构建若不存在 `keystore/debug.keystore`，脚本会用 `keytool` 自动生成。
- 源码刻意不使用 lambda / 方法引用，并以 Android `android.jar` 为 bootclasspath 编译，避免额外的脱糖依赖。
- 图标重新生成（可选）：`python tools/make_icon.py`（仅用 Python 标准库）。

## 验证

已完成的验证：

- **JVM 单元测试**（`LogicTest`，18 项，全部通过）：初始状态、方块形状旋转态数量、7-bag 两袋完整性、左右移动边界、右墙踢墙、重力与落地、单行消除计分（10 分）、连击加成与断连（10 → 25 → 重置）、四连消（80 分）、升级（10 行 → Lv.2）、硬降距离与计分、幽灵落点与硬降距离一致、暂存/交换/每块一次、游戏结束判定、点评文案归属与防重复、最高分读写（含旧格式回填与清零）、El-Tetris 排序与评分一致、自动演示 60 块存活。
- **UI 层桌面冒烟**（用最小 android 桩在 JVM 上跑 `MainActivity → onCreate → 首帧 onDraw → onResume` 及交互）：1.1.0 覆盖启动页文案与无重力、启动页点空白无效、点「开始游戏」进入游戏、重力、暂停/继续、重开、移动/旋转/暂存/硬降按钮、点按/滑动/下滑/长按手势（含面板区与自动接管）、自动演示 400 步、静音、清最高确认、返回键退出确认、结束画面、生命周期、启动页「退出游戏」与返回键直接退出，全部通过。
- **与 Python 版交叉核对**：两张固定棋盘 × 7 种方块 × 全部合法落点的 ElTetris 评分与 Python 参考实现逐项一致（误差 < 1e-6）；用 Java 侧实际出块序列回放 Python 版，逐块决策与棋盘完全一致。
- **自动演示强度**：6 个随机种子各模拟 200 块，全部存活，得分 4291 到 5162、消行 73 到 77，与 Python 版处于同一水平。
- **APK 校验**：`apksigner verify` 通过（v1/v2 签名），`zipalign -c 4` 通过，`aapt2 dump badging` 显示包名、版本、应用名「俄罗斯方块」、launchable-activity 与竖屏特性正确。

## 已知限制

- 构建环境没有安卓模拟器或真机，界面与触控通过 JVM 单元测试 + android 最小桩上的桌面冒烟验证；真机上的字体宽度、刘海/手势导航、震动强度、音效延迟等细节可能需要按实际机型微调（1.0.1 已在真机确认底部按钮可用，1.1.0 修复了手势并新增启动页）。
- 音效为内存合成短音，不同机型音量与延迟略有差异。
- 自动演示与点评是纯本地算法/文案池，不依赖网络与模型；自动演示中一旦手动操作（手势或按钮）会立刻接管为手动，重开也会退出自动演示。
- 调试签名仅适合个人安装；如需发布到应用商店，请改用正式签名并自行评估合规要求。
