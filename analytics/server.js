#!/usr/bin/env node
/**
 * PEW 服务端统计后端（零依赖 Node，JSON 文件存储）
 * 运行：ADMIN_TOKEN=你的看板密码 PORT=3000 DATA_FILE=./data.json node server.js
 * 接口：
 *   POST /api/collect        客户端上报（公开，仅存非身份标识的聚合数据）
 *   POST /api/login          看板登录，body {token}，返回 session
 *   GET  /api/stats          看板数据，Header: Authorization: Bearer <session>
 *   GET  /api/health         健康检查（公开）
 *   GET  /                   看板页面 dashboard.html
 */
const http = require('http');
const fs = require('fs');
const path = require('path');
const crypto = require('crypto');

const PORT = Number(process.env.PORT || 3000);
const ADMIN_TOKEN = process.env.ADMIN_TOKEN || 'change-me-admin-password';
const DATA_FILE = process.env.DATA_FILE || path.join(__dirname, 'data.json');
const SESSION_TTL = 1000 * 60 * 60 * 12; // 12h
const RETAIN_DAYS = 90;
const DAY = 86400000;
const MAX_BODY = 65536;

function loadData() {
  try { return JSON.parse(fs.readFileSync(DATA_FILE, 'utf8')); }
  catch { return { records: [] }; }
}
function saveData(data) {
  fs.writeFileSync(DATA_FILE, JSON.stringify(data, null, 2));
}

function sign(obj) {
  const body = Buffer.from(JSON.stringify(obj)).toString('base64url');
  const sig = crypto.createHmac('sha256', ADMIN_TOKEN).update(body).digest('base64url');
  return `${body}.${sig}`;
}
function verify(token) {
  if (!token) return null;
  const [body, sig] = token.split('.');
  if (!body || !sig) return null;
  const expect = crypto.createHmac('sha256', ADMIN_TOKEN).update(body).digest('base64url');
  const a = Buffer.from(sig), b = Buffer.from(expect);
  if (a.length !== b.length || !crypto.timingSafeEqual(a, b)) return null;
  try {
    const obj = JSON.parse(Buffer.from(body, 'base64url').toString());
    if (Date.now() > obj.exp) return null;
    return obj;
  } catch { return null; }
}

function send(res, status, obj, headers = {}) {
  res.writeHead(status, { 'Content-Type': 'application/json; charset=utf-8', ...headers });
  res.end(JSON.stringify(obj));
}
function readBody(req) {
  return new Promise((resolve, reject) => {
    let raw = '';
    req.on('data', c => { raw += c; if (raw.length > MAX_BODY) { req.destroy(); reject(new Error('body too large')); } });
    req.on('end', () => { try { resolve(raw ? JSON.parse(raw) : {}); } catch { reject(new Error('bad json')); } });
    req.on('error', reject);
  });
}

const str = (v, cap) => String(v == null ? '' : v).slice(0, cap);
const sanitizeCounts = (c) => {
  const out = {};
  if (c && typeof c === 'object') {
    for (const k of Object.keys(c).slice(0, 20)) {
      const n = Number(c[k]);
      if (Number.isFinite(n)) out[str(k, 24)] = Math.round(n);
    }
  }
  return out;
};

function dayKey(ts) {
  return new Date(ts).toISOString().slice(0, 10);
}

function aggregate(records) {
  const now = Date.now();
  const uniqueDevices = new Set(records.map(r => r.did));
  const active7 = new Set(records.filter(r => now - r.ts <= 7 * DAY).map(r => r.did));
  const bucket = (key) => {
    const m = {};
    records.forEach(r => { const k = r[key] || 'unknown'; m[k] = (m[k] || 0) + 1; });
    return Object.entries(m).sort((a, b) => b[1] - a[1]);
  };
  // 近 14 日活跃设备趋势（日期升序）
  const byDay = {};
  records.forEach(r => { const k = dayKey(r.ts); (byDay[k] = byDay[k] || new Set()).add(r.did); });
  const daily = [];
  for (let i = 13; i >= 0; i--) {
    const d = new Date(now - i * DAY);
    const k = d.toISOString().slice(0, 10);
    daily.push({ day: k, active: (byDay[k] || new Set()).size });
  }
  // 各表条目总量（最近一次上报的 counts 汇总）
  const countTotals = {};
  records.slice().reverse().forEach(r => {
    if (r.counts && typeof r.counts === 'object') {
      Object.keys(r.counts).forEach(k => { if (!(k in countTotals)) countTotals[k] = r.counts[k]; });
    }
  });
  return {
    totalEvents: records.length,
    uniqueDevices: uniqueDevices.size,
    active7d: active7.size,
    byEvent: bucket('event'),
    byTab: bucket('tab'),
    byVersion: bucket('appVersion'),
    byOS: bucket('os'),
    daily,
    countTotals,
    recent: records.slice(-20).reverse(),
  };
}

const server = http.createServer(async (req, res) => {
  res.setHeader('Access-Control-Allow-Origin', '*');
  res.setHeader('Access-Control-Allow-Methods', 'GET,POST,OPTIONS');
  res.setHeader('Access-Control-Allow-Headers', 'Content-Type,Authorization');
  if (req.method === 'OPTIONS') { res.writeHead(204); return res.end(); }

  const url = new URL(req.url, `http://localhost:${PORT}`);

  try {
    if (req.method === 'POST' && url.pathname === '/api/collect') {
      let b;
      try { b = await readBody(req); }
      catch (e) { return send(res, 400, { ok: false, error: String(e.message || e) }); }
      if (!b || !b.did) return send(res, 400, { ok: false, error: 'missing did' });
      const data = loadData();
      data.records.push({
        ts: Date.now(),
        did: str(b.did, 64),
        event: str(b.event || 'launch', 32),
        tab: str(b.tab || '', 16),
        appVersion: str(b.appVersion || '', 16),
        os: str(b.os || '', 32),
        browser: str(b.browser || '', 32),
        screen: str(b.screen || '', 24),
        lang: str(b.lang || '', 16),
        counts: sanitizeCounts(b.counts),
      });
      // 仅保留最近 90 天，避免文件无限增长
      const cutoff = Date.now() - RETAIN_DAYS * DAY;
      data.records = data.records.filter(r => r.ts >= cutoff);
      saveData(data);
      return send(res, 200, { ok: true });
    }

    if (req.method === 'POST' && url.pathname === '/api/login') {
      let b;
      try { b = await readBody(req); }
      catch { return send(res, 400, { ok: false, error: 'bad json' }); }
      if (b.token !== ADMIN_TOKEN) return send(res, 401, { ok: false, error: 'invalid' });
      const session = sign({ exp: Date.now() + SESSION_TTL });
      return send(res, 200, { ok: true, session });
    }

    if (req.method === 'GET' && url.pathname === '/api/stats') {
      const auth = (req.headers.authorization || '').replace(/^Bearer\s+/, '');
      if (!verify(auth)) return send(res, 401, { ok: false, error: 'unauthorized' });
      return send(res, 200, { ok: true, stats: aggregate(loadData().records) });
    }

    if (req.method === 'GET' && url.pathname === '/api/health') {
      const data = loadData();
      return send(res, 200, { ok: true, records: (data.records || []).length, uptime: process.uptime() });
    }

    if (req.method === 'GET' && (url.pathname === '/' || url.pathname === '/dashboard.html')) {
      const html = fs.readFileSync(path.join(__dirname, 'dashboard.html'), 'utf8');
      res.writeHead(200, { 'Content-Type': 'text/html; charset=utf-8' });
      return res.end(html);
    }

    send(res, 404, { ok: false, error: 'not found' });
  } catch (e) {
    send(res, 500, { ok: false, error: String(e.message || e) });
  }
});

server.listen(PORT, () => console.log(`PEW analytics on :${PORT}`));
