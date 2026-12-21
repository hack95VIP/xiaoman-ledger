# 小满记账 · 桌面小组件

所有小组件都可以直接添加使用，没有任何限制。

## 种类
| id | 名称 | 尺寸 | Provider | 点击 |
|---|---|---|---|---|
| today | 今日支出 | 2×1 | `BookWidget`（沿用旧类名，已放置的组件升级后保留） | 打开 / 右下 ＋ 记一笔 |
| quick | 快速记账 | 1×1 | `QuickWidget` | 上：记一笔，下：语音 |
| budget | 本月预算 | 2×2 | `BudgetWidget` | 打开 |
| board | 收支看板 | 4×2 | `BoardWidget` | 打开 |
| donut | 分类环形图 | 2×2，拉宽到 >1.5:1 自动切换横版 | `DonutWidget` | 统计页 |
| heat | 日历热力 | 4×3 | `HeatWidget` | 账单日历 |
| fixed | 固定支出提醒 | 4×2 | `FixedWidget` | 固定支出管理 |
| glass | 透明玻璃大卡片 | 4×2 | `GlassWidget` | 记一笔 / 语音 / 截图 |

## 架构
- **原生** `app/src/main/java/com/tong/bookkeeping/widget/`
  - `WKind`：种类表，包含尺寸和热区动作。
  - `WData`：从 Store JSON 汇总今日、本周、本月、近 7 天、每日、分类和固定支出。
  - `WPaint`：玻璃底、渐变文字、圆环、SVG 线性图标和廉价模糊。
  - `WRender`：按种类绘制成位图。
  - `BaseWidget` 和各子类：`onUpdate` 与 `onAppWidgetOptionsChanged` 都调用 `WidgetHub.update`。
  - `WidgetHub.refreshAll` 刷新全部组件，`pin()` 调用 `requestPinAppWidget`。
  - `Midnight`：每天 0 点刷新（非精确闹钟）。
- **布局** 所有组件共用 `layout/widget_img.xml`：一张 `fitXY` 的 ImageView，上面叠透明热区。上方 `h0` 占 2/3，下方一行三个热区 `h1..h3`。点击发 `MainActivity` 的 extra `act`，取值为 add、voice、scan、stats、cal、fixed、open。
- **刷新时机** 下列情况都会调用 `refreshAll`：
  - 每次保存（`Store.save`）：数据、主题、语言、强调色变化都走这里；
  - App 回到前台（`onResume`）：用于跟随系统深浅色；
  - 固定支出到期；
  - 每天 0 点；
  - 系统每 30 分钟一次的 `updatePeriodMillis`。
- **位图大小** 按 `OPTION_APPWIDGET_*` 的 dp 尺寸乘以屏幕密度绘制，最长边封顶 1600px，避免超出 RemoteViews 的 Binder 上限。

## 新增一款
1. 在 `WKind` 加一项。
2. 在 `WRender.draw` 加一个分支。
3. 新建子类 `class XWidget : BaseWidget() { override val kind = WKind.X }`，并加入 `WidgetHub.providers`。
4. 新建 `xml/w_x.xml`、`layout/wprev_x.xml`、`wd_x` 字符串（中文和英文），并在 Manifest 注册 receiver。
5. 为小组件选择器准备预览图 `drawable-nodpi/wp_x.png`。
