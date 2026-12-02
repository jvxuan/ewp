# PEW 上架应用宝 · 就绪清单与阻塞项

更新日期：2026-11-28 ｜ 目标渠道：腾讯应用宝（应用宝安卓分发）

## 一、结论先行

**目前还不能直接提交应用宝审核。** 代码与素材可离线准备的部分已在本目录备好；但提审存在几项必须由开发者本人办理的资质/账号硬性前置（软著、APP 备案、实名账号、release 签名、隐私政策落地），缺任意一项都会被驳回。这些无法由我在云主机上代办。

## 二、状态总表

| # | 后台要求项 | 状态 | 说明 / 下一步 |
| --- | --- | --- | --- |
| 1 | 开发者账号注册 + 实名认证 | ⛔ 阻塞 | 需在腾讯应用开放平台 open.qq.com 用本人 QQ/微信登录并完成实名（个人身份证或企业营业执照）。 |
| 2 | 计算机软件著作权登记证书 | ⛔ 阻塞 | 应用宝每个提审应用均需软著（或电子版权证书）。个人软著授权另需身份证复印件、手写授权说明、红色手印、签名及本人签署照片。办理周期常规约 1–3 个月，加急约 5–10 个工作日。 |
| 3 | APP 备案 | ⛔ 阻塞 | 2023-09-01 后新增 APP 须先完成工信部 APP 备案再申请上架；后台按主体证件号 + 包名 `com.yizhizuo.app` 核验，备案主体、包名、应用名须与软著一致。 |
| 4 | 隐私政策静态 URL | 🟡 待托管 | 草稿见 `privacy-policy.html`，需托管到可公网访问、可被自动解析的静态页面（不可用博客/云笔记/图片/Word/iframe）。 |
| 5 | 应用内隐私弹窗 + 常驻协议入口 | ✅ 已实现（v2.45） | 首次启动弹出“同意并继续 / 拒绝”隐私弹窗，同意后持久化；设置页有「隐私政策」常驻入口，内置完整政策视图（简/繁/英三语）。拒绝不记录同意，弹窗保留。 |
| 6 | Release 签名包 | ✅ 已备（v2.71） | `PEW-release-v2.71.apk` 用 release 证书（CN=PEW）签名，versionCode 271 / 2.71，minSdk 21 / targetSdk 34。密钥库 `.keystore/pew-release.keystore`（别名 `pew-release`），SHA-256 指纹 `cf36628e…04e74e`；口令与备份说明见 `.keystore/README.txt`。与旧 debug 包签名不同，覆盖安装需先卸载。 |
| 7 | 应用图标 512×512 | ✅ 已备 | `icon-512.png` |
| 8 | 应用截图 4–5 张 1080×1920 | ✅ 已备 | `screenshots/01…05.png`，提审前建议真机重截 |
| 9 | 应用名称 / 一句话 / 简介 / 分类 / 分级 / 语言 | ✅ 已备 | 见 `listing.md`，主体与联系方式待填 |
| 10 | 权限申报 / 第三方 SDK 清单 | ✅ 已备 | 仅网络权限；无统计/推送/崩溃/广告 SDK；外链见 listing.md |

## 三、Release 签名说明（已完成，2026-11-28）

> 正式密钥库已生成：`.keystore/pew-release.keystore`，别名 `pew-release`，口令见 `.keystore/README.txt`（文件权限 600，仓库 `.gitignore` 已排除整个 `.keystore/` 目录）。**该文件必须长期备份**——丢失后无法以同一包名更新。
>
> 证书：CN=PEW, OU=Mobile, O=PEW, L=Foshan, ST=Guangdong, C=CN；SHA-256 `cf36628edbb7dd7c22d21b24a7a07520aa7e63793fa0e9d78d081d3a7704e74e`。
>
> 以后出正式版一条命令（口令用环境变量传入，不落盘）：
> `PEW_PASS=<口令> bash apk-shell/build-release.sh <版本号>`，产物 `PEW-release-v<版本号>.apk`。

旧流程留档（首次手工生成时使用）：

1. 生成 release 密钥库（在 `~/android-sdk` 环境下，口令与主体信息由你提供）：

```bash
keytool -genkeypair -v \
  -keystore pew-release.keystore \
  -alias pew-release \
  -keyalg RSA -keysize 2048 -validity 36500
```

2. 复用现有 `classes.dex` 链路打包后，用 release 证书对齐并签名：

```bash
zipalign -f 4 unsigned.apk aligned.apk
apksigner sign --ks pew-release.keystore --ks-key-alias pew-release --out PEW-release-vX.XX.apk aligned.apk
apksigner verify --print-certs PEW-release-vX.XX.apk
```

3. 注意：壳加载公网 H5，APK 内内容随线上版本更新；提审包的版本号（versionCode/versionName）需与线上 H5 版本协调。

## 四、需要留意的审核风险

- **WebView 套壳 / 远程热更新**：本应用是原生壳加载公网 H5，远程内容更新不经过商店复审。部分渠道会重点核查此类包装应用；提审材料中应说明功能完整、无违规/无社交动员内容，并确保所加载页面可被审核员正常打开。
- **线上版本一致性**：当前线上 H5 为 v2.43；v2.44（备份页间距 + 邮箱备份）因发布接口 503 尚未上线，待服务恢复重发后再出提审包，避免包内版本与描述不符。
- **外链合规**：赞助外链（PayPal.me、Ko-fi）需在隐私政策中如实披露；本应用不含支付闭环、会员充值或虚拟商品。

## 五、建议办理顺序

1. 先申请软件著作权（周期最长，优先启动）。
2. 凭主体材料完成 APP 备案（主体/包名/名称与软著对齐）。
3. 注册并实名开发者账号。
4. 托管隐私政策静态页，补开发应用内隐私弹窗与常驻入口。
5. 生成 release 密钥库，重打包并签名出 release 包。
6. 按 `listing.md` 填写后台信息、上传图标/截图/资质，提交审核。

## 六、APKPure 渠道对照（国际第三方商店）

| 项 | 应用宝 | APKPure | 当前状态 |
| --- | --- | --- | --- |
| 开发者账号 | 实名注册（身份证/执照） | 免费注册开发者控制台 + 邮箱验证 | ⛔ 均需本人注册 |
| 软件著作权 | 强制 | 不强制；但可能要求提供归属证明（其他商店主页、社交主页、版本记录等） | 应用宝阻塞；APKPure 风险较低 |
| APP 备案 | 强制（工信部） | 不涉及 | 应用宝阻塞；APKPure 无需 |
| 安装包签名 | 须 release 签名 | **明确拒收 debug 证书签名的包**；后续版本签名须与首发一致 | ⛔ 共同阻塞：需 release 密钥库重签 |
| 隐私政策 | 必须静态 URL + 应用内弹窗/常驻入口 | 无强制控制台门禁，但建议提供英文政策链接 | 🟡 中英文草稿已备，弹窗待补开发 |
| 素材 | 512 图标 + 4–5 张 1080×1920 截图 + 中文文案 | 同左，英文文案 + 英文截图 | ✅ 已备（见 `apkpure/`） |
| 包体格式 | APK | APK / XAPK，≤2GB | 现有壳单 APK，无 OBB |
| 审核 | 资质 + 内容复核 | 恶意扫描 + 内容规范，约 24–72 小时 | 待 release 包提交 |

**APKPure 注意点**
- 首发签名密钥一旦确定，后续更新必须用同一把密钥；密钥库与口令需自行留存，丢失将无法更新同一包名。
- 提审包内容须与商店描述、截图一致；线上 H5 当前 v2.43，v2.44 待发布恢复后再出包。
- 壳为 WebView 远程加载 H5，国际商店同样可能核查套壳与远程更新风险，描述中如实说明功能即可。

## 七、本目录文件

```
store-myapp/
├── icon-512.png            # 应用宝 / APKPure 通用 512×512 图标
├── privacy-policy.html     # 中文隐私政策静态页草稿
├── listing.md              # 应用宝后台填写文案与权限/SDK 申报
├── checklist.md            # 本清单（含 APKPure 对照）
├── screenshots/            # 中文截图 5 张 1080×1920（应用宝）
└── apkpure/
    ├── listing-en.md       # APKPure 英文后台文案
    ├── privacy-policy-en.html
    └── screenshots-en/     # 英文截图 5 张 1080×1920
```
