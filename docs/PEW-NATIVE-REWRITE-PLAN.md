# PEW 真原生（Native Android）重写方案

> 现状：当前 APK 为「原生 Java 壳 + 离线 WebView 加载 H5 单文件」（`notes-app/index.html`，v3.32）。本方案评估把界面与逻辑整体改为 Android 原生控件实现，去掉 WebView。
> 编制依据：本地源码 `notes-app/index.html`（1968 行）、`apk-shell/` 壳工程、现有打包/签名链路。

## 1. 目标与非目标

### 1.1 目标
- 界面全部由原生控件绘制（`RecyclerView` / `MaterialButton` / `ConstraintLayout` 等），运行不再经过 WebView。
- 与现有 H5 功能对等：三表记录、分类、置顶/完成/排序、回收站、三语、隐私与匿名统计、备份导入导出、赞助页、关于页。
- 本地优先、离线可用；不要求注册账号。
- 复用现有 release 签名证书与包名 `com.yizhizuo.app`，可平滑覆盖安装。

### 1.2 非目标（首版不做）
- 不做云同步/多端账号体系；仍以本地存储 + JSON 备份为准。
- 不引入推送、通讯录、相机、定位等敏感权限。
- 不做 iOS 原生端（本方案仅 Android）。

## 2. 现状功能盘点（迁移基线）

### 2.1 三大数据表
| 表（H5 key） | 原生用途 | 主字段 |
|---|---|---|
| todos（`notes-app-v1-todos`） | 支付/待办 | `id, text, note, category, done, pinned, order?, created_at, updated_at, deleted?` |
| notes（`notes-app-v1-notes`） | 执行/笔记 | `id, title, content, category, done, pinned, order?, created_at, updated_at, deleted?` |
| workNotes（`notes-app-v1-work`） | 工作记录 | 同 notes 结构 |

- 排序规则（`listSortFn`）：未完成优先 → 置顶优先 → `order` 升序 → `updated_at` 倒序兜底。
- 置顶规则：每个分类最多一条未完成置顶；新增时分类已有置顶则按勾选，无置顶自动置顶；取消置顶后同分类顺延下一条。
- 完成记录沉底；勾选完成满 30 天自动入回收站（`deleted=true` 标记 + 时间判定）。

### 2.2 分类体系
- 标配分类用稳定 ID：
  - todos：`life / family / work / finance`
  - notes：`personal / family`
  - work：`personal / company`
- 显示名走三语字典 `CAT_LABEL`；自定义分类存原名。
- 每表独立：自定义分类列表、分类排序顺序、已退役（retired）分类。
- 分类管理抽屉：改名、删除（同步三表记录的分类归属）、增删、排序。

### 2.3 其他本地状态（H5 localStorage）
| 项 | key | 说明 |
|---|---|---|
| 语言 | `notes-app-v1-lang` | `zh / zhTW / en` |
| 隐私同意 | `notes-app-v1-consent` | 首启弹窗同意态 |
| 统计开关 | `notes-app-v1-analytics` | on/off，默认 on |
| 匿名 did | `pew-analytics-did` | 安装生成的随机标识 |
| 安装标记 | `pew-installed` | 区分 install / launch 事件 |
| 导航顺序 | `notes-app-v1-nav-order` | 前三导航可排序 |
| 各表分类/顺序/退役 | 见源码常量 | 随表持久化 |

### 2.4 页面与交互清单
1. 底部三导航：支付（home）/ 执行（notes）/ 工作（work），可排序，选中态黑实心白镂空图标。
2. 列表页：左侧分类侧栏 + 右侧卡片流；总览态聚合各分类首条；首条黑框（总览黄框高亮）。
3. 编辑器：标题/正文（待办为正文 + 补充说明）、分类选择器、置顶开关、保存/返回/删除。
4. 排序模式：「调整排序」入口 → 上下箭头移动；置顶/完成记录锁定；取消（回退快照）/完成（落盘）。
5. 回收站：按表筛选、还原、彻底删除、清空。
6. 设置：语言、统计开关、隐私中心、备份（导出/导入 JSON）、回收站入口、赞助、关于。
7. 隐私页：三语文案；匿名统计说明（仅设备/版本信息，不上报页面访问与条目数量，不含条目文字）。
8. 赞助：微信/支付宝收款码（图）、PayPal/Ko-fi 外链。
9. 关于：应用名、版本号、Logo、源码/联系信息。

### 2.5 后端与外部
- 匿名统计：Supabase `pew_events`（anon 可写不可读）；报文字段 `did, event, app_version, os, browser, screen, lang`；事件仅 `install / launch`。
- 外链：PayPal `https://paypal.me/jvxuan`、Ko-fi `https://ko-fi.com/jvxuan`。

## 3. 技术选型

### 3.1 建议栈
- **语言：Kotlin**（Android 官方推荐，样板代码少，ViewModel/Flow 生态成熟）。
- **最低/目标 SDK**：minSdk 21，targetSdk 34（与现有壳一致）。
- **UI**：View 体系 + Material Components（`RecyclerView`、`MaterialButton`、`MaterialCardView`、`BottomNavigationView`、`Chip`/侧栏 `DrawerLayout` 或自绘 `LinearLayout` 侧栏）。首版不强制 Compose，降低迁移风险；后续可局部替换。
- **架构分层**：
  - UI（Activity / Fragment / Adapter）
  - ViewModel（`AndroidViewModel` + `StateFlow`）
  - Repository（数据读写门面）
  - 本地数据源：Room（三表 + 分类表）；偏好走 DataStore（替代 localStorage）。
- **依赖**：AndroidX AppCompat / RecyclerView / Material / Room / DataStore / Lifecycle / Fragment；协程 + Flow。
- **图标**：沿用现有双套 SVG（outline 描边 + filled 黑实心白镂空），转 `VectorDrawable`。

### 3.2 备选：纯 Java
若坚持沿用现有手工编译链路（JDK11 + aapt2 + d8），可用 Java 11 写原生，但列表适配、状态管理样板代码显著增多，且仍需 Gradle 或手工组织大量资源/类。**不推荐作为首选。**

### 3.3 存储选型对比
| 方案 | 优点 | 缺点 | 结论 |
|---|---|---|---|
| Room | 结构化、查询/排序/筛选/索引可靠，易维护回收站 | 引入 ORM，首版多写实体/DAO | **推荐** |
| DataStore / JSON 文件 | 贴近现有 localStorage 结构，迁移快 | 列表增长后查询/排序要手动遍历，易出一致性问题 | 仅用于偏好设置与备份文件 |
| SharedPreferences | 简单 | 不适合结构化列表 | 仅存开关/语言等标量 |

## 4. 数据模型与迁移

### 4.1 原生实体（建议 Room）
- `TodoEntity(id, text, note, category, done, pinned, order, createdAt, updatedAt, deleted)`
- `NoteEntity(id, title, content, category, done, pinned, order, createdAt, updatedAt, deleted)`（notes / work 共用实体，加 `kind` 字段区分）
- `CategoryEntity(table, catId/name, order, retired, custom)`
- 偏好：DataStore 存 lang、consent、analyticsOn、did、installed、navOrder。

### 4.2 与 H5 数据兼容
- 原生新装无法读取旧 WebView 的 localStorage（进程/沙箱隔离），**不做自动读取**。
- 迁移路径：旧版 H5「设置 → 备份 → 导出 JSON」→ 原生「设置 → 备份 → 导入 JSON」解析入库。导入器需兼容现有备份 JSON 的三表结构与字段名。
- 首版提供：导出 JSON（与现有格式对齐，便于回退）、导入 JSON（覆盖/合并两种策略，建议先合并、按 `id` 去重）。

### 4.3 统计报文迁移
- 保留同一 Supabase 项目与 `pew_events` 表；`browser` 字段在原生端改为 `os` 更准确（如 `android` + 系统版本），`screen` 存屏幕密度/尺寸；`event` 仍仅 `install/launch`。
- 统计开关关闭时不发任何请求；did 首次安装生成并持久化。

## 5. 页面到原生组件映射（要点）

| H5 界面/组件 | 原生对应 |
|---|---|
| 底部 `.tabbar` | `BottomNavigationView`，菜单三项可排序 |
| 左侧 `.cat-bar` 侧栏 | `RecyclerView`（横向/纵向），选中黄底或高亮文字 |
| `.note-card / .todo-row` 卡片 | `MaterialCardView` + `RecyclerView.Adapter` |
| 标题/正文输入 | `EditText`（单行标题 / 多行正文） |
| 分类选择器 | `BottomSheetDialog` + `RecyclerView` 单选 |
| 置顶开关 | `SwitchMaterial` 或复选框行 |
| 排序上下箭头 | 卡片右侧两个 `ImageButton`（上/下） |
| 弹窗确认 | `AlertDialog` / `MaterialAlertDialogBuilder` |
| 分类管理抽屉 | `DrawerLayout` 或全屏 Fragment + 列表增删改 |
| 赞助收款码 | `ImageView`（二维码）+ 外链 `Intent(ACTION_VIEW)` |
| 三语文案 | `res/values-zh`、`values-zh-rTW`、`values-en`（`strings.xml`） |

## 6. 分阶段里程碑

### M1 — 工程骨架与三表 CRUD
- 新建 Gradle 工程、包名/签名对齐、主题色（`#f7f7f8 / #ffffff / #e8e8e8 / #0d0d0d / #8e8e8e / 品牌黄 #E8B547`）。
- Room 实体/DAO/Repository；三列表页 + 侧栏分类 + 编辑器增删改查；基础三语。
- 验收：能在原生端新增/编辑/删除待办、笔记、工作记录，重启不丢。

### M2 — 业务规则对齐
- 置顶唯一规则、完成沉底、30 天自动入回收站、排序模式（上下移动 + 快照回退）。
- 分类管理：增/改/删/排序、退役分类、三表归属同步。
- 导航排序、总览聚合、首条高亮框。
- 验收：逐条对照 H5 现有行为与边界（置顶顺延、锁定记录、空分类兜底）。

### M3 — 设置、隐私、备份与统计
- 语言切换、隐私同意弹窗、统计开关与 did/install-launch 上报、隐私页三语。
- 回收站（还原/彻底删/清空）、备份导出/导入 JSON、关于页。
- 验收：备份可在新旧版本间互导；统计报文不含条目文字/页面访问/条目数量。

### M4 — 赞助、打磨与打包上架
- 赞助码与外链、图标双态适配、像素级间距/圆角对齐现有视觉。
- Release 签名打包、aapt2/apksigner 静态校验、GitHub Release 分发。
- 验收：覆盖安装不崩；三语显示完整；无多余敏感权限。

## 7. 关键风险与约束

1. **编译环境（当前最大约束）**：云主机现有链路是手工 `aapt2 compile/link → javac → d8 → zipalign → apksigner`。已审计现状：SDK `android-34`、build-tools `34.0.0`、platform-tools、cmdline-tools `latest` 齐备；JDK 11 在仓内 `.tools/`；**当前 PATH 无 gradle / kotlin / kotlinc**，也未安装 Android Studio。网络侧 `services.gradle.org` 返回 200 可达，意味着可手工下载 Gradle 分发包并从 Maven 拉 AndroidX/Material/Room AAR；但原生工程依赖多，纯手工 aapt2 组织仍不现实，必须上 Gradle。落地前需确认：在云主机装 Gradle 命令行构建，还是本地 Android Studio 构建。
2. **无真机/emulator**：沿用现有静态校验（badging + 签名）+ 探针/截图自测；像素对齐仍需设备回验。
3. **功能对等回归面大**：三表 + 三语 + 分类/排序/回收站/备份，需一份逐项验收清单，避免 H5 隐藏规则遗漏（如置顶顺延、分类改名同步）。
4. **备份格式兼容**：导入器必须严格匹配现有 JSON 字段，否则老用户数据无法迁移。
5. **视觉还原**：现有 H5 的圆角、间距、选中态经过多轮微调；原生需以现有截图/规范为准逐项核对，不能用默认 Material 样式替代。

## 8. 工作量粗估（供排期参考）

| 阶段 | 内容 | 相对量级 |
|---|---|---|
| M1 | 工程 + 三表 CRUD + 基础列表/编辑 | 中 |
| M2 | 置顶/完成/排序/分类管理/总览规则 | 中大 |
| M3 | 设置/隐私/统计/回收站/备份导入导出 | 中 |
| M4 | 赞助/视觉打磨/打包上架 | 中小 |

> 估算前提：Kotlin + View 体系 + Room；不含 Compose 重构、不含云同步、不含 iOS。

## 9. 待拍板决策点

1. **语言**：Kotlin（推荐）还是 Java？
2. **UI 体系**：首版 View 体系（推荐，低风险）还是直接 Jetpack Compose？
3. **本地存储**：Room（推荐）还是先沿用 JSON 文件/DataStore？
4. **构建环境**：原生工程在哪里编译——本地 Android Studio，还是云主机装 Gradle 联网构建？
5. **迁移策略**：首版仅支持 JSON 备份导入；是否需要在原生首版内直接读取旧 WebView 数据（技术上沙箱隔离，通常不可行，需另议）。
6. **覆盖安装**：原生包名沿用 `com.yizhizuo.app`、同一 release 证书，确保可覆盖升级；是否保留旧 WebView 壳作为过渡版本并行分发？

## 10. 建议下一步

- 先确认第 9 节决策点（尤其语言、UI 体系、构建环境）。
- 决策后先搭 M1 工程骨架，跑通「三表新增/编辑/删除 + 重启持久化」最小闭环，再逐条对齐 H5 业务规则。

## 11. 当前落地进度（对齐 H5 v3.32）

### 已完成并推送 main

- **M1 骨架**：Kotlin 1.8.22 + AGP 7.4.2 + Gradle 7.6.4 + Room 2.6.1；三表由 `kind` 区分 todo/note/work；三底部导航分流；编辑器；三语资源（zh / zh-rTW / en）。
- **M2 业务规则**：完成沉底、置顶唯一、兜底置顶、完成 30 天回收、总览聚合（每分类首条且存在未完成）、分类筛选、回收站（恢复/彻底删/清空/二次确认）、标配分类三语标签。
- **排序模式**：进入快照 order、取消回滚、完成持久化；上下箭头交换相邻；置顶/完成锁定不可移动、不可越过；可排序 >1 才显示入口；排序行黄边框；排序态非锁定条目隐藏勾选。
- **分类管理**：改名（同步记录归属 + 元数据）、删除（记录归入兜底分类）、新增自定义、上下移动排序；元数据落 `cat_meta` 表（custom / retired / sortOrder）；编辑器分类池读取元数据；改名/删除后同步重置当前筛选。
- **视觉对齐**：左侧 100dp 竖向分类栏 + 右侧列表；底导 outline/filled 双色图标；六个标配分类图标 + 首要圆点 + 自定义文件夹图标；卡片编号圆圈 + 右侧勾选 + 首条黑框；总览卡片黄框；分类栏选中态（首要总览黄底白字，其余浅灰底黄字）；编辑器顶栏返回 + 黑底白字保存、分类下拉、首要开关带框、底部删除按钮。
- **设置/子页**：设置骨架；回收站入口接通；关于页（静态文案 + 仓库链接 + 版本号）；备份页（导出 JSON 到下载目录、导入 JSON 覆盖本地，格式兼容 H5 备份三表结构）。
- **资源**：五档启动器图标接入（mdpi/hdpi/xhdpi/xxhdpi/xxxhdpi）；品牌色 `#F3D08B`。

### 已补齐（本轮对齐 H5 v3.32）

- 应用内语言切换（DataStore 存 locale，BaseActivity 注入，设置页三选一）。
- 隐私同意弹窗 + 匿名统计开关 + Supabase 上报（离线默认关；报文 did/event/app_version/os/browser/screen/lang）。
- 赞助页：微信/支付宝收款码（drawable PNG）+ PayPal/Ko-fi 外链跳转 + 复制地址；三语渠道标签。
- 导航排序：前三可上下移动，设置固定第四；DataStore 持久化。
- 清空本地全部数据入口（二次确认）。
- 启动兜底置顶（对齐 H5 `ensurePinnedPerCategory`：每分类无置顶未完成条目时，首条未完成自动置顶）。
- 隐私政策静态页（三语章节正文，intro + sections + contact）；隐私中心政策入口跳转该页。
- 备份页「同步到云端 / 开发中」占位行。

### 待办（M4 收尾）

- release 签名打包：已完成。`.keystore/pew-release.keystore`（别名 pew-release，DN `CN=PEW, OU=Mobile, O=PEW, L=Foshan, ST=Guangdong, C=CN`，SHA-256 `cf36628e…7704e74e`）；`assembleRelease` 后 zipalign + apksigner 签名，v1/v2/v3 scheme 全 true；产物 `PEW-release-v3.32.apk`（versionCode 332 / versionName 3.32）。release 构建已关闭 lint 依赖拉取（本机 Maven TLS/PKIX 不可达）。
- 真机/emulator 像素回归（待设备，#196）：当前仅 aapt2 badging + apksigner 静态校验；语言 locale 注入、底导动态重排、备份 SAF 读写、清空后刷新链路、兜底置顶/政策页/赞助页视觉均仅编译期校验，需设备回验。
- 次要文案缺口（不影响主流程）：空态文案 H5 分 homeAll/homeCat/notesAll/notesCat 四组，原生统一为两句；备份导出目录提示 `exportHint`（H5 本身未渲染元素）。

### 环境约束（已验证走不通）

- 云主机无真机/emulator；本机仅 JRE，完整 JDK 在仓内 `.tools/jdk-11.0.33.1+1`；Kotlin 必须 1.8.22（1.9.22 stdlib 在 AGP7.4 D8 dexing 失败）；AGP8 需 JDK17 不可用。

