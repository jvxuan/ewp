# PEW 统计后端（Supabase + 静态看板）

纯前端 App（WebView 直接加载 H5）不走服务器，客户端用 Supabase REST 接口写入，看板用 Supabase Auth 登录后调用聚合函数。**不需要买 VPS、不需要守进程。**

## 文件
- `supabase/schema.sql`：一次性建表脚本（表 + RLS + 聚合函数 + 清理函数）。
- `dashboard.html`：静态看板，浏览器直接打开；首次填项目地址、anon key、管理员邮箱密码。
- `pew-tracker.js`：H5 内联上报代码的参考副本（真实实现已内联在 `notes-app/index.html`）。
- `server.js`：早期自托管 Node 版，保留作备选；Supabase 方案不需要它。

## 上线四步

1. **建项目**：supabase.com 新建 Project，记下 Project URL 与 **Publishable key**（新版 Dashboard → Project Settings → API；旧版叫 anon public key，`eyJ...` 开头）。
2. **建表**：SQL Editor 新建查询，粘贴 `supabase/schema.sql` 全部内容并 Run。
3. **建管理员**：Authentication → Users → Add user（填邮箱密码，勾 Auto Confirm）；再到 Providers → Email 关闭 `Enable Sign-ups`（anon key 是公开的，开放注册等于谁都能读数据）。
4. **接前端**：把 Project URL 和 anon key 填进 `notes-app/index.html` 顶部的 `STATS_URL` / `STATS_KEY`，重新发布 H5 / 打包 APK。两项任一为空时全部静默，不发请求。

看板：浏览器打开 `dashboard.html`，填同样两个值 + 管理员账号即可看到数据；配置只存本机 localStorage。

## 采集什么

| 字段 | 内容 |
| --- | --- |
| `did` | 本机随机生成的匿名 ID（`pew-analytics-did`），只用于设备去重 |
| `event` | `install` 首次安装 / `launch` 启动 / `tab` 板块切换 |
| `tab` | 当前板块（home / notes / work / settings） |
| `app_version` | 应用版本号，例如 3.21 |
| `os` / `browser` / `screen` / `lang` | 系统、浏览器、分辨率、系统语言 |
| `counts` | 三表条目数量 `{todo,note,work}`，**不含任何条目文字** |

上报时机：仅在用户同意隐私政策后。首次启动报 `install`（本机 `pew-installed` 标记），之后每次启动报 `launch`，切换板块报 `tab`。

## 权限模型

- `anon` 角色：只有 `insert` 权限，且 RLS 校验字段长度、事件白名单、`counts` 必须是对象且键数 ≤20 —— 拿 anon key 也读不到任何数据。
- `authenticated` 角色：可读明细、可调 `pew_stats()` 聚合函数。
- `pew_stats()` 是 `security definer` 函数，已 `revoke` anon、只 `grant` 给 authenticated。

## 数据保留

默认保留 90 天。可在 Dashboard → Database → Extensions 启用 `pg_cron` 后执行：

```sql
select cron.schedule('pew-purge', '17 3 * * *', $$ select public.pew_purge(90) $$);
```

不启用也行，需要时在 SQL Editor 跑一次 `select public.pew_purge(90);`。

## 上线自检

拿到 anon key 后跑：

```bash
SUPABASE_URL=https://shldimmblqotgiluyhex.supabase.co SUPABASE_KEY=eyJ... \
  node analytics/supabase/verify.js
```

三项都应为 OK：anon 能写入、anon 读不到明细、anon 调不到聚合函数。探针行用脚本末尾给出的 SQL 清理。

> 已验证项目 `shldimmblqotgiluyhex`：anon 写入 201、anon 读取 401、anon 调 `pew_stats` 401。

## 隐私合规（启用前必须做）

- App 内"我们未集成统计分析 SDK"这类表述要改：现在会上报到 Supabase（境外托管），需在隐私政策写明采集项、目的、存储位置，并保留关闭入口。
- 不采集条目文字内容这一点要在政策里明确，作为卖点写清楚。
- 建议在设置页加"关闭匿名统计"开关，关闭后 `PEWTrack` 直接 return。

## 验证记录

- `schema.sql` 已按 PostgREST/Auth 实际请求格式对齐；SQL 需在 SQL Editor 实跑确认（本机无 PostgreSQL 实例）。
- 客户端已用本地 mock（模拟 Auth + PostgREST + RLS 校验）跑通：登录失败提示、登录成功渲染（3 张卡片、14 日趋势、分布表、最近记录）、埋点按 `install → tab → tab` 顺序写入并通过字段校验，无 JS 报错。
- 2026-12-02 线上收尾：`disable_signup:true`（公开注册已关，探针注册返回 422 `signup_disabled`）；`external.email:true` 保留，管理员 `jvxuan@gmail.com` 密码登录 200；H5 v3.22 已上线并接入匿名上报，APK/Release v3.22 已发布。
