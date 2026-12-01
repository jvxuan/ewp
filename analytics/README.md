# PEW 服务端统计（终端数据 + 独立登录看板）

## 组成
- `server.js`：零依赖 Node 后端，JSON 文件存储，提供上报接口、登录鉴权、看板数据接口。
- `dashboard.html`：独立看板页面，密码登录后查看累计事件、活跃设备、近 7 日活跃、按页面/版本/系统/事件分布及最近记录。
- `pew-tracker.js`：嵌入 H5 的上报脚本，只采集非身份标识的环境与使用聚合数据，不上报任何待办/便签文字。

## 采集字段
- 设备环境：操作系统、浏览器、屏幕分辨率、系统语言、应用版本。
- 使用行为：事件类型（launch / 页面切换等）、所在板块（支付/执行/工作/设置）。
- 可选汇总：各板块条目数量（不含文字内容）。
- 设备标识 `did`：本机随机生成的匿名 ID，仅用于去重统计，不关联实名信息。

## 部署（任意一台有公网的 VPS / Node 环境）
1. 安装 Node 18+。
2. 上传本目录，设置环境变量后启动：
   ```bash
   ADMIN_TOKEN=改成你的看板密码 PORT=3000 DATA_FILE=./data.json node server.js
   ```
   - 建议用 pm2 / systemd 常驻，前面挂 Nginx 反代并配 HTTPS。
   - `data.json` 为数据库文件，定期备份；后端只保留最近 90 天记录。
3. 打开看板地址，用 `ADMIN_TOKEN` 登录。

## 接入 PEW 前端
1. 把 `pew-tracker.js` 内容并入 `notes-app/index.html` 的 `<script>`，或用 `<script src>` 引入（单文件打包时建议内联）。
2. 把脚本里的 `STATS_URL` 填成后端公网地址。
3. 仅在用户已同意隐私政策（`consent=agreed`）后再调用：
   - 启动时：`PEWTrack('launch', state.tab, counts)`
   - 切换板块时：`PEWTrack('tab', state.tab, counts)`
4. `counts` 为各表条数汇总，例如 `{todo: n, note: n, work: n}`。

## 隐私合规（必须同步）
- 隐私政策需补充：会收集设备型号/系统/浏览器/分辨率/语言、应用版本、启动与页面访问等聚合统计数据，用于改进应用；不采集条目文字内容；提供退出/关闭统计的选项。
- 看板接口必须通过 `ADMIN_TOKEN` 登录访问；后端地址不要写死成公开可读。

## 待确认
- 本环境无常驻后端与公网运行时，代码已就绪但未上线。需要你提供后端环境（VPS 或 BaaS）后再部署；若改用 LeanCloud / 腾讯云开发 / Supabase，上报与看板接口需按对应平台 SDK 适配。
