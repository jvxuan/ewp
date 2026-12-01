# APKPure 上架提交单 · PEW v2.97

> 你负责在 APKPure 控制台点上传与提交，这份单子把每个字段该填什么、传哪个文件、审核注意点全部列好，照着抄即可。
> 生成时间：2026-12-01 ｜ 版本：2.97（versionCode 297）

## 0. 先确认两件事

1. **包名占用**：在 APKPure 搜索 `com.yizhizuo.app` 或 `PEW`。若已有人占了这个包名，用控制台的 claim / 申诉流程证明所有权（拿 GitHub Release 记录 + 签名指纹作为证据）。
2. **账号**：APKPure Developer Console 需邮箱验证；提交前把开发者名、联系邮箱、官网/GitHub 填好，审核会看。

## 1. 上传文件（只要这一个）

| 项 | 值 |
| --- | --- |
| 文件 | `PEW-release-v2.97.apk`（项目根目录） |
| 大小 | 107,442 字节 |
| SHA-256 | `852a5c35627295c8abd8e95c12248ea0d05ff2c156a31747795477fa85d0eb54` |
| versionCode | 297 |
| versionName | 2.97 |
| 包名 | `com.yizhizuo.app` |
| 签名 | release，CN=PEW，v1+v2 方案 |
| 证书 SHA-256 | `cf36628edbb7dd7c22d21b24a7a07520aa7e63793fa0e9d78d081d3a7704e74e` |
| minSdk / targetSdk | 21（Android 5.0）/ 34 |
| 权限 | 仅 `android.permission.INTERNET` |
| Release 链接 | https://github.com/jvxuan/ewp/releases/tag/v2.97 |

APKPure 拒绝 debug 签名包；这一版是 release 签名，且证书与 v2.71/v2.72/v2.73 完全一致，后续升级不会出现签名冲突。

## 2. 应用信息字段

| 控制台字段 | 直接填 |
| --- | --- |
| App name | PEW |
| Package name | `com.yizhizuo.app` |
| Category | Productivity（备选 Tools） |
| Content rating | Everyone |
| Supported languages | English, Simplified Chinese, Traditional Chinese |
| Developer name | PEW（个人开发者，与隐私页主体一致） |
| Contact / support | https://github.com/jvxuan/ewp/issues |
| Privacy policy URL | https://jvxuan.github.io/ewp/privacy-en.html |
| Website / source | https://github.com/jvxuan/ewp |
| Contains ads | No |
| In-app purchases | No（赞助页是外部链接，不产生应用内交易） |
| Data collected | None（数据仅存本机，详见隐私政策） |

## 3. 文案（英文站用这份）

**Short description**
Lightweight to-do and notes helper for daily tasks, work follow-ups and personal expenses.

**Full description**（完整版见 `listing-en.md`，可直接复制整段）

PEW is a lightweight to-do and notes tool for personal organization. It keeps three separate sections so you can sort everyday items, work follow-ups and personal payments without mixing them up.

**What's new（2.97）**
- Reordering uses an explicit "Reorder" entry at the bottom-right of each category list: enter sort mode, move items up/down with the arrow buttons, tap Done to save or Cancel to discard.
- Pinned (primary) and completed items are locked out of reordering; other items cannot cross them, and completed items hide their number badge in sort mode.
- The Reorder entry has a border, and its spacing moves below the button.
- The editor back arrow tip aligns with the left edge of the body text.

## 4. 图像素材

| 用途 | 文件 | 规格 |
| --- | --- | --- |
| 应用图标 | `store-myapp/icon-512.png` | 512×512 PNG，与 APK 内 launcher 同一设计（黑底圆角方 + 左右两个白点 + 中间主色黄竖线） |
| 截图 1 | `store-myapp/apkpure/screenshots-en/01-pay-list.png` | 1080×1920 |
| 截图 2 | `.../02-execute-list.png` | 1080×1920 |
| 截图 3 | `.../03-work-list.png` | 1080×1920 |
| 截图 4 | `.../04-categories.png` | 1080×1920 |
| 截图 5 | `.../05-settings.png` | 1080×1920 |

中文截图同结构在 `store-myapp/screenshots/`，若控制台支持按语言上传截图，中文条目用这套。

截图顺序建议：支付列表 → 执行列表 → 工作列表 → 分类管理 → 设置。前两张展示核心列表，第三张证明板块独立，第四张展示分类与排序卖点。

## 5. 权限与合规声明（审核问到时照抄）

- 只申请 INTERNET，用于加载应用自身页面内容（离线壳内置页面，不联网也可用）。
- 不读取通讯录、相册、文件、位置、麦克风、设备标识；无定位/相机/存储/推送权限。
- 无统计、推送、崩溃上报、广告 SDK。
- 赞助页含 PayPal.me、Ko-fi 外链，跳转后由第三方页面及其隐私政策约束。
- 数据只存本机 localStorage，卸载即清除；用户可自行导出/导入 JSON 备份。

## 6. 提交后

- 审核通常 24–72 小时，会做恶意软件扫描与内容合规检查。
- 通过后回到 GitHub 把 Release 说明里的 APKPure 链接补上（可选）。
- 之后每次版本更新：只换 APK、改 versionCode、更新 What's new，证书不要换。
