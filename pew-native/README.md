# PEW 原生 Android（重写中）

纯原生实现，替代现有「WebView 壳 + H5」方案。当前为 **M1 骨架**：三表 CRUD + Room 本地持久化，尚未对齐 H5 的全部业务规则。

## 技术栈

- 语言：Kotlin 1.8.22（JDK 11）
- UI：View 体系 + Material Components + RecyclerView
- 存储：Room 2.6.1（items 单表，`kind` 区分 todo/note/work）+ Coroutines/Flow
- minSdk 21 / targetSdk 34 / compileSdk 34
- 包名：`com.yizhizuo.app`（与现有壳一致，便于覆盖安装）

## 版本约束（本机环境实测）

- Gradle 7.6.4、AGP 7.4.2：受限于本机 JDK 11，不能上 AGP 8（需 JDK 17）。
- Kotlin 固定 1.8.22：1.9.22 的 stdlib 在 AGP 7.4 自带 D8 下 dexing 失败（`com.android.tools.r8.kotlin.H`）。
- `org.gradle.java.home` 指向仓内完整 JDK（含 `jlink`）；系统 `/usr/lib/jvm/java-11-openjdk-amd64` 是精简 JRE，缺 `jlink`。

## 构建

```bash
# sdk.dir 写入 local.properties（本机：/home/user/android-sdk）
./gradlew :app:assembleDebug
```

产物：`app/build/outputs/apk/debug/app-debug.apk`。

## M1 已覆盖

- 三底部导航（支付 todo / 执行 note / 工作 work），按 `kind` 分流列表。
- 列表 RecyclerView，点击进入编辑。
- 编辑器：标题、正文、分类、置顶开关；新增/编辑保存；软删除（`deleted=1`）。
- Room 持久化，重启不丢；排序：置顶优先 → `sortOrder` → 更新时间倒序。
- 三语资源：`values`（简中）/ `values-zh-rTW`（繁中）/ `values-en`（英）。

## 待办（M2 起对齐 H5）

- 分类体系：标配分类 ID + 自定义分类、分类排序、退役分类、三表归属同步。
- 置顶唯一规则、完成沉底、完成满 30 天自动入回收站、回收站还原/彻底删/清空。
- 排序模式：上下箭头移动 + 快照取消/完成；总览聚合、首条高亮框。
- 设置：语言切换、隐私同意、匿名统计开关与上报、备份导出/导入 JSON、赞助、关于。
- 视觉像素级还原现有 H5 间距/圆角/选中态；启动器图标。
- 备份格式兼容现有 H5 导出 JSON。

## 目录

```
app/src/main/java/com/yizhizuo/app/
  AppDb.kt          Room 数据库
  ItemEntity.kt     统一条目实体
  ItemDao.kt        数据访问
  ItemRepository.kt 业务门面
  MainActivity.kt   三 Tab 列表
  EditorActivity.kt 编辑页
  ItemAdapter.kt    列表适配器
```
