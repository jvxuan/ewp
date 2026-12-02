/* PEW 终端统计上报脚本（嵌入 H5 的参考副本，内联实现见 notes-app/index.html）。
 * 部署后端后，把 STATS_URL 改成你的后端地址；并在用户同意隐私政策后再调用 PEWTrack。
 * 只上报非身份标识的环境与使用聚合数据，不上报任何待办/便签文字内容。
 */
(function () {
  const STATS_URL = ''; // 例如 https://pew-stats.example.com
  const DID_KEY = 'pew-analytics-did';
  const INSTALLED_KEY = 'pew-installed';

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
    return {
      os, browser,
      screen: (screen.width || 0) + 'x' + (screen.height || 0),
      lang: navigator.language || '',
    };
  }
  function report(event, tab, counts) {
    if (!STATS_URL) return; // 未配置后端时静默不上报
    const payload = Object.assign({ did: did(), event, tab: tab || '', appVersion: (window.APP_VERSION || '') }, env(), { counts: counts || {} });
    try {
      if (navigator.sendBeacon) {
        navigator.sendBeacon(STATS_URL + '/api/collect', new Blob([JSON.stringify(payload)], { type: 'application/json' }));
      } else {
        fetch(STATS_URL + '/api/collect', { method: 'POST', headers: { 'Content-Type': 'application/json' }, body: JSON.stringify(payload), keepalive: true });
      }
    } catch (_) { /* 上报失败不影响主流程 */ }
  }
  window.PEWTrack = report;
})();
