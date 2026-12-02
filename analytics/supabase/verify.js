/* Supabase 上线自检：零依赖 Node。
 * 用法：
 *   SUPABASE_URL=https://xxxx.supabase.co SUPABASE_KEY=eyJ... node analytics/supabase/verify.js
 * 检查项：
 *   1. anon 能否写入一条探针事件
 *   2. anon 是否被 RLS 拦住读取明细（应当 401/403/空）
 *   3. anon 能否调聚合函数 pew_stats（应当被拒）
 */
const URL = process.env.SUPABASE_URL;
const KEY = process.env.SUPABASE_KEY;

if (!URL || !KEY) { console.error('缺少 SUPABASE_URL / SUPABASE_KEY'); process.exit(2); }

const H = { apikey: KEY, Authorization: 'Bearer ' + KEY, 'Content-Type': 'application/json', Prefer: 'return=minimal' };

async function call(path, method, body) {
  const r = await fetch(URL + path, { method, headers: H, body: body ? JSON.stringify(body) : undefined });
  const text = await r.text();
  let json = null; try { json = JSON.parse(text); } catch (_) {}
  return { status: r.status, json, text };
}

(async () => {
  console.log('项目:', URL);

  // 1. 写入探针事件
  const probe = {
    did: 'd-probe-verify',
    event: 'install', tab: 'home', app_version: 'verify',
    os: 'Linux', browser: 'Chrome', screen: '390x844', lang: 'zh-CN',
    counts: { todo: 1, note: 0, work: 0 },
  };
  const ins = await call('/rest/v1/pew_events', 'POST', probe);
  console.log('\n[1] anon 写入探针事件 ->', ins.status, ins.status < 300 ? 'OK（表与 RLS 写入策略就绪）' : '被拒：' + (ins.text || ''));

  // 2. anon 读明细（应被 RLS 拒绝）
  const sel = await call('/rest/v1/pew_events?select=did,event&limit=1', 'GET');
  const readBlocked = sel.status === 401 || sel.status === 403 || (Array.isArray(sel.json) && sel.json.length === 0);
  console.log('[2] anon 读取明细 ->', sel.status, readBlocked ? 'OK（读权限已隔离）' : '警告：anon 可读到数据，需检查 RLS');

  // 3. anon 调聚合函数（应被拒）
  const stats = await call('/rest/v1/rpc/pew_stats', 'POST', {});
  const statsBlocked = stats.status === 401 || stats.status === 403;
  console.log('[3] anon 调 pew_stats ->', stats.status, statsBlocked ? 'OK（聚合接口已隔离）' : '警告：anon 可调用，需检查函数授权');

  console.log('\n探针事件已写入，可在 SQL Editor 手动清理：');
  console.log("  delete from public.pew_events where did = 'd-probe-verify';");
})().catch(e => { console.error('自检异常:', e.message); process.exit(1); });
