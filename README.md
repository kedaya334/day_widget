# 日历待办 · Redmi K90 桌面小组件

一个零依赖、极轻量的 HyperOS 桌面小组件：

- **上方是日历**：可切换上/下月，点「月份标题」一键回到今天；有待办的日期显示为橙色，今天有橙色圆角底色
- **下方是待办列表**：显示当前选中日期的待办（最多 8 条），事件后带备注
- **不点开也能看**：所有内容由 RemoteViews 直接绘制在桌面上
- **点击即用**：点任意日期 → 瞬间切换下方列表；点事件条目或右上角「＋」→ 打开极简编辑页（只有 **事件**、**备注** 两栏），保存后自动返回桌面并立即刷新

> 小组件默认尺寸为 4×6（占满一整页 24 格），支持双向拉伸，可自由调整到你页面的 6×4 大小。

## 方式一：不用装任何软件，用 GitHub 自动打包（推荐）

1. 注册/登录 [github.com](https://github.com)，新建一个仓库（比如 `day-widget`）
2. 把本 `DayWidget` 文件夹里的**全部内容**上传到仓库（网页端 Add file → Upload files 即可）
3. 打开仓库的 **Actions** 标签页 → 选择 **Build APK** → **Run workflow**，等 2~3 分钟跑完
4. 在该次运行页面底部的 **Artifacts** 下载 `day-widget-apk`，解压得到 `app-debug.apk`
5. 传到手机上安装（首次需在系统设置里允许「安装未知应用」）

之后每次想改代码，重新上传、重跑 workflow 就能拿到新 APK。

## 方式二：用 Android Studio 本地打包

1. 安装 [Android Studio](https://developer.android.com/studio)
2. 打开本 `DayWidget` 文件夹，等待 Gradle 同步完成
3. 菜单 Build → Build App Bundle(s) / APK(s) → Build APK(s)
4. APK 在 `app/build/outputs/apk/debug/app-debug.apk`

## 在手机上使用

1. 长按桌面空白处 → **添加工具（小部件）** → 找到「日历待办」
2. 拖到桌面后，长按小组件 → 拉伸手柄 → 铺满你的一整页（6×4）
3. 日常使用：
   - 点日期 = 选中那天（下方列表跟着变）
   - 点某条待办 = 直接编辑那一条
   - 点「＋」= 给选中的日期加一条
   - 编辑页里只有事件和备注，保存/删除后立刻回到桌面

## 数据说明

数据保存在应用本地的 SharedPreferences 中，不联网、不要任何权限；卸载应用即清空。小组件每 30 分钟自动刷新一次（保证跨天时「今天」高亮正确），编辑操作会即时刷新。

## 想改样式？

- 主题色（小米橙）：全局搜索 `#FF6900` / `#FFE65100` 替换
- 一周起点改周日：把 `EventStore.gridStartDate` 里的 `(first.dayOfWeek.value + 6) % 7` 改为 `first.dayOfWeek.value % 7`，并把 `widget_calendar.xml` 开头 7 个星期标签改成「日 一 二 …」
- 待办显示条数：`CalendarWidgetProvider.kt` 里的 `EVENT_ROWS = 8`
