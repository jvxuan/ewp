#!/usr/bin/env node
/**
 * PEW 服务端统计后端（零依赖 Node，JSON 文件存储）
 * 运行：ADMIN_TOKEN=你的看板密码 PORT=3000 DATA_FILE=./data.json node server.js
 * 接口：
 *   POST /api/collect        客户端上报（公开，仅存非身份标识的聚合数据）
 *   POST /api/login          看板登录，body {token}，返回 session
 *   GET  /api/stats          看板数据，Header: Authorization: Bearer <session>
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
  if (!crypto.timingSafeEqual(Buffer.from(sig), Buffer.from(expect))) return null;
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
    req.on('data', c => { raw += c; if (raw.length > 65536) req.destroy(); });
    req.on('end', () => { try { resolve(raw ? JSON.parse(raw) : {}); } catch { reject(new Error('bad json')); } });
    req.on('error', reject);
  });
}

function aggregate(records) {
  const now = Date.now();
  const day = 86400000;
  const uniqueDevices = new Set(records.map(r => r.did));
  const active7 = new Set(records.filter(r => now - r.ts <= 7 * day).map(r => r.did));
  const bucket = (key) => {
    const m = {};
    records.forEach(r => { const k = r[key] || 'unknown'; m[k] = (m[k] || 0) + 1; });
    return Object.entries(m).sort((a, b) => b[1] - a[1]);
  };
  return {
    totalEvents: records.length,
    uniqueDevices: uniqueDevices.size,
    active7d: active7.size,
    byEvent: bucket('event'),
    byTab: bucket('tab'),
    byVersion: bucket('appVersion'),
    byOS: bucket('os'),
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
      const b = await readBody(req);
      if (!b || !b.did) return send(res, 400, { ok: false, error: 'missing did' });
      const data = loadData();
      data.records.push({
        ts: Date.now(),
        did: String(b.did).slice(0, 64),
        event: String(b.event || 'launch').slice(0, 32),
        tab: String(b.tab || '').slice(0, 16),
        appVersion: String(b.appVersion || '').slice(0, 16),
        os: String(b.os || '').slice(0, 32),
        browser: String(b.browser || '').slice(0, 32),
        screen: String(b.screen || '').slice(0, 24),
        lang: String(b.lang || '').slice(0, 16),
        counts: b.counts && typeof b.counts === 'object' ? b.counts : {},
      });
      // 仅保留最近 90 天，避免文件无限增长
      const cutoff = now() - 90 * 86400000;
      data.records = data.records.filter(r => r.ts >= cutoff);
      saveData(data);
      return send(res, 200, { ok: true });
    }

    if (req.method === 'POST' && url.pathname === '/api/login') {
      const b = await readBody(req);
      if (b.token !== ADMIN_TOKEN) return send(res, 401, { ok: false, error: 'invalid' });
      const session = sign({ exp: Date.now() + SESSION_TTL });
      return send(res, 200, { ok: true, session });
    }

    if (req.method === 'GET' && url.pathname === '/api/stats') {
      const auth = (req.headers.authorization || '').replace(/^Bearer\s+/, '');
      if (!verify(auth)) return send(res, 401, { ok: false, error: 'unauthorized' });
      return send(res, 200, { ok: true, stats: aggregate(loadData().records) });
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

function now() { return Date.now(); }

server.listen(PORT, () => console.log(`PEW analytics on :${PORT}`));
