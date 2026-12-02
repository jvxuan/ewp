-- PEW 统计后端 · Supabase 版
-- 用法：Supabase Dashboard → SQL Editor → 新建查询 → 粘贴本文件全部内容 → Run。
-- 说明：anon key 是公开的（会打进 App 里），因此这里只给 anon 开「插入」权限，
--       不给「读取」权限；看板必须用管理员账号登录（authenticated 角色）才能读聚合数据。

-- ---------------------------------------------------------------- 1. 事件表
create table if not exists public.pew_events (
  id          bigserial primary key,
  did         text        not null,              -- 匿名设备 ID（随机生成，不含实名信息）
  event       text        not null,              -- install / launch / tab
  tab         text,                              -- 当前板块
  app_version text,
  os          text,
  browser     text,
  screen      text,
  lang        text,
  counts      jsonb       not null default '{}'::jsonb,  -- 各表条目数量汇总（不含文字内容）
  created_at  timestamptz not null default now()
);

create index if not exists pew_events_created_at_idx on public.pew_events (created_at desc);
create index if not exists pew_events_did_idx        on public.pew_events (did);
create index if not exists pew_events_event_idx      on public.pew_events (event);

comment on table  public.pew_events is 'PEW 客户端匿名使用统计事件';
comment on column public.pew_events.counts is '各表条目数量，例如 {"todo":3,"note":1,"work":0}；不采集条目文字';

-- ---------------------------------------------------------------- 2. 行级权限（RLS）
alter table public.pew_events enable row level security;

-- 匿名客户端只能写入，且字段必须在合理范围内
drop policy if exists "pew anon insert" on public.pew_events;
create policy "pew anon insert" on public.pew_events
  for insert
  to anon, authenticated
  with check (
    char_length(did) between 1 and 64
    and event in ('install', 'launch', 'tab')
    and coalesce(char_length(tab), 0) <= 32
    and coalesce(char_length(app_version), 0) <= 16
    and coalesce(char_length(os), 0) <= 16
    and coalesce(char_length(browser), 0) <= 16
    and coalesce(char_length(screen), 0) <= 16
    and coalesce(char_length(lang), 0) <= 24
    and jsonb_typeof(counts) = 'object'
    and (select count(*) from jsonb_object_keys(counts)) <= 20
  );

-- 只有登录后的管理员能读取明细
drop policy if exists "pew auth read" on public.pew_events;
create policy "pew auth read" on public.pew_events
  for select
  to authenticated
  using (true);

grant insert on public.pew_events to anon;
grant usage, select on sequence public.pew_events_id_seq to anon;

-- ---------------------------------------------------------------- 3. 看板聚合函数
-- 返回结构与 analytics/dashboard.html 一致：分布用 [名称, 次数] 数组。
create or replace function public.pew_stats()
returns jsonb
language sql
stable
security definer
set search_path = public
as $$
with e as (
  select * from public.pew_events
  where created_at > now() - interval '90 days'
),
tot as (
  select count(*)::int as total_events, count(distinct did)::int as unique_devices from e
),
a7 as (
  select count(distinct did)::int as n from e where created_at > now() - interval '7 days'
),
by_event as (
  select coalesce(event, '') as k, count(*)::int as v from e group by 1 order by 2 desc, 1
),
by_tab as (
  select coalesce(tab, '') as k, count(*)::int as v from e group by 1 order by 2 desc, 1
),
by_version as (
  select coalesce(app_version, '') as k, count(*)::int as v from e group by 1 order by 2 desc, 1
),
by_os as (
  select coalesce(os, '') as k, count(*)::int as v from e group by 1 order by 2 desc, 1
),
daily as (
  select g::date as day,
         count(distinct e.did)::int as active
  from generate_series(current_date - 13, current_date, interval '1 day') g
  left join e on e.created_at >= g and e.created_at < g + interval '1 day'
  group by 1
  order by 1
),
latest as (
  select distinct on (did) did, counts from e order by did, created_at desc
),
count_totals as (
  select
    coalesce(sum(case when (counts->>'todo') ~ '^[0-9]+$' then (counts->>'todo')::int else 0 end), 0)::int as todo,
    coalesce(sum(case when (counts->>'note') ~ '^[0-9]+$' then (counts->>'note')::int else 0 end), 0)::int as note,
    coalesce(sum(case when (counts->>'work') ~ '^[0-9]+$' then (counts->>'work')::int else 0 end), 0)::int as work
  from latest
)
select jsonb_build_object(
  'totalEvents',   (select total_events from tot),
  'uniqueDevices', (select unique_devices from tot),
  'active7d',      (select n from a7),
  'byEvent',       (select coalesce(jsonb_agg(jsonb_build_array(k, v)), '[]'::jsonb) from by_event),
  'byTab',         (select coalesce(jsonb_agg(jsonb_build_array(k, v)), '[]'::jsonb) from by_tab),
  'byVersion',     (select coalesce(jsonb_agg(jsonb_build_array(k, v)), '[]'::jsonb) from by_version),
  'byOS',          (select coalesce(jsonb_agg(jsonb_build_array(k, v)), '[]'::jsonb) from by_os),
  'daily',         (select coalesce(jsonb_agg(jsonb_build_object('day', to_char(day, 'YYYY-MM-DD'), 'active', active)), '[]'::jsonb) from daily),
  'countTotals',   (select jsonb_build_object('todo', todo, 'note', note, 'work', work) from count_totals),
  'recent',        (select coalesce(jsonb_agg(jsonb_build_object(
                       'ts', created_at, 'event', event, 'tab', tab,
                       'app_version', app_version, 'os', os)), '[]'::jsonb)
                    from (select * from e order by created_at desc limit 20) r)
);
$$;

-- 只允许登录后的管理员调用；anon 一律拒绝
revoke all on function public.pew_stats() from public, anon;
grant execute on function public.pew_stats() to authenticated;

-- ---------------------------------------------------------------- 4. 数据保留（90 天）
create or replace function public.pew_purge(retain_days int default 90)
returns int
language sql
security definer
set search_path = public
as $$
  with d as (
    delete from public.pew_events
    where created_at < now() - make_interval(days => greatest(retain_days, 1))
    returning 1
  )
  select count(*)::int from d;
$$;

revoke all on function public.pew_purge(int) from public, anon, authenticated;

-- 可选：在 Dashboard → Database → Extensions 启用 pg_cron 后，每天跑一次清理：
-- select cron.schedule('pew-purge', '17 3 * * *', $$ select public.pew_purge(90) $$);

-- ---------------------------------------------------------------- 5. 管理员账号
-- 看板登录走 Supabase Auth（邮箱 + 密码），请手动创建账号：
--   Dashboard → Authentication → Users → Add user（填邮箱和密码，勾选 Auto Confirm）
-- 建议同时关闭公开注册：
--   Dashboard → Authentication → Providers → Email → 取消 Enable Sign-ups
-- （anon key 是公开的，若开放注册，任何人都能注册后读取统计数据。）
