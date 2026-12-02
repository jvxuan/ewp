/* PEW 终端统计上报脚本（Supabase 版参考副本；真实实现已内联在 notes-app/index.html）
 *
 * 用法：
 *   1. 在 Supabase 建项目并执行 supabase/schema.sql
 *   2. 填 STATS_URL（Project URL）与 STATS_KEY（anon public key）
 *   3. 仅在用户同意隐私政策后调用 PEWTrack
 *
 * 只上报环境与聚合数据，不上报任何待办/便签文字内容。
 */
(function () {
  const STATS_URL = ''; // 例如 https://abcdefg.supabase.co
  const STATS_KEY = ''; // anon public key（公开密钥）
  const DID_KEY = 'pew-analytics-did';
  const INSTALLED_KEY = 'pew-installed';

  function enabled() { return !!STATS_URL && !!STATS_KEY; }

  function did() {
    let id = localStorage.getItem(DID_KEY);
    if (!id) {
      id = 'd-' + (crypto.randomUUID ? crypto.randomUUID() : Math.random().toString(36).slice(2) + Date.now().toString(36));
      localStorage.setItem(DID_KEY, id);
    }
    return id;
  }

  function env() {
    const ua = navigator.userAgent;
    let os = 'unknown';
    if (/Android/.test(ua)) os = 'Android';
    else if (/iPhone|iPad/.test(ua)) os = 'iOS';
    else if (/Windows/.test(ua)) os = 'Windows';
    else if (/Mac OS X/.test(ua)) os = 'macOS';
    else if (/Linux/.test(ua)) os = 'Linux';
    let browser = 'unknown';
    if (/Edg\//.test(ua)) browser = 'Edge';
    else if (/Chrome\//.test(ua)) browser = 'Chrome';
    else if (/Safari\//.test(ua)) browser = 'Safari';
    return { os, browser, screen: (screen.width || 0) + 'x' + (screen.height || 0), lang: navigator.language || '' };
  }

  function track(event, tab, counts) {
    if (!enabled()) return;
    const e = env();
    const row = {
      did: did(), event, tab: tab || '',
      app_version: typeof APP_VERSION !== 'undefined' ? APP_VERSION : '',
      os: e.os, browser: e.browser, screen: e.screen, lang: e.lang,
      counts: counts || {},
    };
    try {
      fetch(STATS_URL + '/rest/v1/pew_events', {
        method: 'POST',
        keepalive: true,
        headers: {
          apikey: STATS_KEY,
          Authorization: 'Bearer ' + STATS_KEY,
          'Content-Type': 'application/json',
          Prefer: 'return=minimal',
        },
        body: JSON.stringify(row),
      }).catch(function () { /* 上报失败不影响主流程 */ });
    } catch (_) { /* 同上 */ }
  }

  function boot() {
    const installed = localStorage.getItem(INSTALLED_KEY);
    track(installed ? 'launch' : 'install', '', {});
    if (!installed) localStorage.setItem(INSTALLED_KEY, '1');
  }

  window.PEWTrack = track;
  window.PEWTrackBoot = boot;
})();
