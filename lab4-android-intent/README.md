# 实验4 · Android Intent（Lab4Intent）

![实验4 封面：Android Intent，图片选择与隐式调用](docs/cover.png)

《移动软件开发》实验四：Photo Picker 图片选择与预览（系统照片选择器选图 → 回显 → 重选覆盖预览 → 重启后仍保留）、隐式 Intent 工具箱（网页 / 拨号 / 短信 / 地图 / 邮件 / 分享 / 系统设置 7 个入口，外加目标应用缺失时的异常兜底）。两道题在同一个工程里，首页是题目目录，点卡片进对应实现。

> **交付状态：已完成**（tag `lab4`）。两道题全部实现并实机验证，16 张截图见 `docs/screenshots/`，两张原理图（隐式 Intent 匹配流程、Photo Picker 跨进程往返）见 `docs/diagrams/`，`run-debug.bat` 可一键编译安装。
>
> **图文版实验记录**：CSDN · Android Intent 实验（博客发布后回填链接）

| 序号 | 题目 | 主要练的东西 | 源码 |
| --- | --- | --- | --- |
| 01 | Photo Picker 图片选择与预览 | `ActivityResultContracts.PickVisualMedia` 拉起系统照片选择器；`content://` URI 读元数据 + 采样解码；`takePersistableUriPermission` 持久化授权 | `PhotoPickerActivity.java` |
| 02 | 隐式 Intent 工具箱 | 7 个隐式 Intent：`ACTION_VIEW` / `ACTION_DIAL` / `ACTION_SENDTO` / `ACTION_SEND` / `Settings.ACTION_SETTINGS`；`ActivityNotFoundException` 兜底 | `IntentToolboxActivity.java` |

## 截图

| 目录页 | 实验一 · 空态（暂无图片） |
| --- | --- |
| ![目录](docs/screenshots/01-main.png) | ![空态](docs/screenshots/02-picker-empty.png) |

| 系统照片选择器（PickVisualMedia） | 选完回显：已选图片 + 元数据 + URI |
| --- | --- |
| ![选择器](docs/screenshots/03-picker-sheet.png) | ![已选](docs/screenshots/04-picker-selected.png) |

| 重新选择：预览被新图覆盖 | 杀进程重开：上次的图仍能显示 |
| --- | --- |
| ![重选](docs/screenshots/05-picker-reselected.png) | ![重启恢复](docs/screenshots/06-picker-restored.png) |

| 实验二 · Intent 工具箱（7 个入口） | 打开网页 → 浏览器进校网 |
| --- | --- |
| ![工具箱](docs/screenshots/07-toolbox.png) | ![网页](docs/screenshots/08-web.png) |

| 打开拨号界面：10086 已填入、未拨出 | 编辑短信：收件人 + 正文预填、未发送 |
| --- | --- |
| ![拨号](docs/screenshots/09-dial.png) | ![短信](docs/screenshots/10-sms.png) |

| 打开地图：搜索「福建师范大学旗山校区」 | 编辑邮件：交给 Gmail（首次启动需添加账号） |
| --- | --- |
| ![地图](docs/screenshots/11-map.png) | ![邮件](docs/screenshots/12-mail.png) |

| 分享文本：系统分享面板 + 文本预览 | 打开系统设置 |
| --- | --- |
| ![分享](docs/screenshots/13-share.png) | ![设置](docs/screenshots/14-settings.png) |

| 返回后的「最近一次 Intent 记录」 | 目标应用缺失：Toast + 记录，不崩溃 |
| --- | --- |
| ![记录](docs/screenshots/15-toolbox-trace.png) | ![缺应用](docs/screenshots/16-missing-toast.png) |

## 原理图

博客里用的两张原理示意图（Pillow 绘制，脚本 `docs/diagrams/make_diagrams.py`）：

| 图 1 · 隐式 Intent 的匹配流程 | 图 2 · Photo Picker 的跨进程往返 |
| --- | --- |
| ![隐式 Intent 匹配流程](docs/diagrams/17-intent-matching.png) | ![Photo Picker 跨进程往返](docs/diagrams/18-picker-flow.png) |

## 各题的关键做法

### 01 Photo Picker 图片选择与预览

- 选图不手写 `ACTION_PICK`、也不申请存储权限：`registerForActivityResult(new ActivityResultContracts.PickVisualMedia(), uri -> …)`，点击时 `picker.launch(new PickVisualMediaRequest.Builder().setMediaType(PickVisualMedia.ImageOnly.INSTANCE).build())`。系统照片选择器把权限收在系统里，应用只拿到用户选中那一张的 `content://` URI。
- 返回 `null` 代表取消（在选择器里按返回键），原预览保留不动；返回 URI 才继续：`takePersistableUriPermission(uri, FLAG_GRANT_READ_URI_PERMISSION)` 把读权限持久化，再把 URI 记进 `SharedPreferences`。下次启动 `restoreLastPick()` 先用 `checkUriPermission` 验一下权限还在就重新渲染，所以**杀进程重开、甚至覆盖安装后，还是上次选的那张图**。
- 解码分两套：API 28+ 用 `ImageDecoder`，在 `OnHeaderDecodedListener` 里按最长边 1080 等比 `setTargetSize` 并设 `ALLOCATOR_SOFTWARE`（保证拿到软件位图）；API 24–27 用 `BitmapFactory` 先 `inJustDecodeBounds` 读边界，再按 2 的幂 `inSampleSize` 采样。两套都返回「缩放后的 Bitmap + 原图宽高」。
- 解码放在单线程 `ExecutorService`，`Handler` 回主线程；回来时用「当前 URI 还是不是它」判断结果是否过期，过期就丢弃。
- 元数据从 `ContentResolver.query` 读 `OpenableColumns.DISPLAY_NAME / SIZE`。Photo Picker 出于隐私会把文件名脱敏成媒体 id（截图里是 `197.jpg`），这是正常行为。
- 预览框空态是 `bg_preview`（浅蓝灰底 + 1dp 描边 + 18dp 圆角）+ 居中「暂无图片」；有图后 `ImageView` 用 `centerCrop` 铺满、左上角 `bg_badge` 半透明「已选图片」角标，按钮文案从「选择图片」变成「重新选择」。
- 外框 `FrameLayout` 设 `clipToOutline="true"`，`centerCrop` 的图片才会被裁进圆角里。

### 02 隐式 Intent 工具箱

| 按钮 | Action | Data / 额外内容 | 实机效果 |
| --- | --- | --- | --- |
| 打开网页 | `ACTION_VIEW` | `https://www.fjnu.edu.cn` + `CATEGORY_BROWSABLE` | Chrome 打开福建师范大学主页 |
| 打开拨号界面 | `ACTION_DIAL` | `tel:10086` | 拨号盘已填入 10086，**不自动拨出** |
| 编辑短信 | `ACTION_SENDTO` | `smsto:10086` + `sms_body` | 短信 App 收件人与正文预填，**不自动发送** |
| 打开地图 | `ACTION_VIEW` | `geo:0,0?q=福建师范大学旗山校区` | Google 地图显示校区搜索结果 |
| 编辑邮件 | `ACTION_SENDTO` | `mailto:teacher@example.com?subject=…&body=…` | Gmail 接住（模拟器未登录账号，停在添加账号页） |
| 分享文本 | `ACTION_SEND` | `type = text/plain` + `EXTRA_TEXT`，外套 `Intent.createChooser` | 系统分享面板，顶部带文本预览 |
| 打开系统设置 | `Settings.ACTION_SETTINGS` | — | 系统设置主页 |

- `fire(labelRes, intent, record)` 统一发 Intent：`startActivity` 成功就把「已发出「X」→ Action · Data」写进「最近一次 Intent 记录」卡片；catch `ActivityNotFoundException` → Toast「没有找到可以处理「X」的应用」并记录「没有找到能处理的应用（ActivityNotFoundException）」；catch `SecurityException` → Toast 被系统拒绝。从别的应用返回后记录还在，能对照刚才点的是哪一个。
- `ACTION_DIAL` 只打开拨号盘，`ACTION_SENDTO + smsto:` 只进编辑页 —— 这正是课程要求「填入指定号码不直接拨打」「预填后不直接发送」的写法。
- 邮件的主题与正文走 `mailto:` 的 query 参数（`buildUpon().appendQueryParameter("subject", …).appendQueryParameter("body", …)`），不是 extras。
- 分享外面套一层 `Intent.createChooser(send, "分享文本")`，系统弹出的分享面板顶部会显示待分享的文本预览。

## 构建与运行

最快的路径：启动模拟器后，直接双击本目录下的 `run-debug.bat`（`installDebug` → 重启 App）。**不要在 Android Studio 的终端里跑**，IDE 拉起的 Gradle 守护进程下的子进程会被联想火绒拦（见踩坑 1）。

手动三步：

```powershell
# 工程根目录
.\gradlew.bat --stop
.\gradlew.bat assembleDebug --console=plain

adb install -r app\build\outputs\apk\debug\app-debug.apk
adb shell am start -n com.example.lab4intent/.MainActivity
```

包名 `com.example.lab4intent`，应用名「实验4-Intent」，`minSdk 24` / `targetSdk 37`，AGP 9.4.1 + Gradle 9.6.0，全部 Java 实现（无 Compose、无 Kotlin 源码）。

## 踩坑记录

1. **IDE 进程树被联想火绒拦截**：AS 终端里 `gradlew` / `adb` 会被当子进程杀掉，表现为构建或安装莫名失败。解法是命令行构建，`run-debug.bat` 里已经内置。
2. **Kotlin `object` 在 Java 里要写 `.INSTANCE`**：`PickVisualMedia.ImageOnly` 是 Kotlin 的 object，Java 里写 `ActivityResultContracts.PickVisualMedia.ImageOnly` 编译报「找不到符号：变量 ImageOnly」，补上 `.INSTANCE` 才对。
3. **Photo Picker 返回的文件名是脱敏的**：`OpenableColumns.DISPLAY_NAME` 返回的是 `197.jpg` 这样的媒体 id，不是原始文件名 `balloons.jpg`。这是系统照片选择器的隐私设计，不是读错了列。
4. **截图别 `screencap` 到 `/sdcard`**：存进 `/sdcard` 的截图会被 MediaScanner 收进媒体库，下一次拉起照片选择器，「Recent」第一行就是自己的截图。改成 `adb shell screencap -p /data/local/tmp/x.png` 再 `adb pull`，选择器里就只剩干净的照片。（之前实验留在 `/sdcard` 根目录的一堆截图用 `content call --method scan_volume --arg external_primary` 清掉了。）
5. **模拟器的 Gmail 首次启动要登录**：`mailto:` 已经成功交到 Gmail 手里，但 Gmail 会先走「Welcome to Gmail → Add an email address → Please add at least one email address」，没账号进不了撰写页。真实登录过账号的设备会直接进写邮件界面。
6. **返回键可能要按两三次才退到工具箱**：短信 App 先退回会话列表、Gmail 先退欢迎向导、拨号盘先退到拨号主界面，再按一次才回 `IntentToolboxActivity`；写脚本时用 `dumpsys window | grep mCurrentFocus` 判断是否已经回到 `lab4intent`。
7. **模拟器上七个 Intent 全都有应用接**：Chrome / 拨号 / 短信 / Google 地图 / Gmail / 系统分享面板 / 系统设置。要验证 `ActivityNotFoundException` 分支，临时 `adb shell pm disable-user --user 0 com.android.chrome` 再点「打开网页」，Toast 与记录同时出现（截图 16），随后 `adb shell pm enable com.android.chrome` 恢复。
8. **重启保留的验证方法**：`adb install -r` 覆盖安装（同包名同签名不清数据）→ `am force-stop` → `am start` → 进实验一，上次选的图直接显示出来：`SharedPreferences` 里的 URI 还在，持久化的 URI 读权限也还在。

## 目录结构

```
lab4-android-intent/
├─ app/src/main/
│  ├─ java/com/example/lab4intent/
│  │  ├─ BaseDemoActivity.java       页头绑定（返回键 / 标题 / 副标题）
│  │  ├─ MainActivity.java           目录页，两张卡片跳转
│  │  ├─ PhotoPickerActivity.java    01 Photo Picker 图片选择与预览
│  │  └─ IntentToolboxActivity.java  02 隐式 Intent 工具箱
│  ├─ res/
│  │  ├─ layout/                     view_header + activity_main + 两题布局
│  │  ├─ drawable/                   卡片、按钮、预览框、角标、图标
│  │  └─ values/                     colors / strings / themes
├─ docs/screenshots/                 实机运行截图（1080×2400）
├─ docs/diagrams/                    两张原理图 + 绘图脚本 make_diagrams.py
├─ docs/cover.png                    封面（1440×810）
└─ run-debug.bat                     一键编译安装
```

## 关于截图里的示例照片

模拟器相册里那 9 张照片（热气球、雪松、砖墙等）是给照片选择器准备的示例图片，只在模拟器里，App 本身不带任何图片资源；界面里所有图形（图标、卡片、按钮、角标）都是 XML drawable 手写的。

## 作者

**wjjj-ge**（[@wjjj-ge](https://github.com/wjjj-ge)）· 福建师范大学 · 计算机与网络空间安全学院 · 软件工程专业

课程：《移动软件开发》· 2026 年秋季学期 · 实验4（Android Intent）