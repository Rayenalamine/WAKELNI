import http from 'node:http';
import fs from 'node:fs';
import path from 'node:path';
import os from 'node:os';
import { execFile, spawn } from 'node:child_process';
import { promisify } from 'node:util';
import { WebSocketServer } from 'ws';

const execFileAsync = promisify(execFile);

const PORT = Number(process.env.PORT || 6080);
const ADB_PATH =
  process.env.ADB_PATH ||
  path.join(process.env.LOCALAPPDATA || '', 'Android', 'Sdk', 'platform-tools', 'adb.exe');
let targetSerial = process.env.ANDROID_SERIAL || 'emulator-5554';

const HTML_PATH = path.resolve(process.cwd(), 'public', 'index.html');

function getLanIps() {
  const nets = os.networkInterfaces();
  const ips = [];
  for (const name of Object.keys(nets)) {
    for (const net of nets[name] || []) {
      if (net.family === 'IPv4' && !net.internal) {
        ips.push({ iface: name, address: net.address });
      }
    }
  }
  return ips;
}

function adbArgs(args) {
  return targetSerial ? ['-s', targetSerial, ...args] : args;
}

async function runAdb(args, timeoutMs = 8000) {
  return execFileAsync(ADB_PATH, adbArgs(args), { timeout: timeoutMs, windowsHide: true });
}

function capturePngBuffer() {
  return new Promise((resolve, reject) => {
    const child = spawn(ADB_PATH, adbArgs(['exec-out', 'screencap', '-p']), {
      windowsHide: true,
    });
    const chunks = [];
    let errText = '';
    const timer = setTimeout(() => {
      child.kill();
      reject(new Error('screencap timeout'));
    }, 5000);

    child.stdout.on('data', (c) => chunks.push(c));
    child.stderr.on('data', (c) => {
      errText += c.toString();
    });
    child.on('error', (err) => {
      clearTimeout(timer);
      reject(err);
    });
    child.on('close', (code) => {
      clearTimeout(timer);
      if (code === 0 && chunks.length > 0) {
        resolve(Buffer.concat(chunks));
      } else {
        reject(new Error(errText || `screencap exit ${code}`));
      }
    });
  });
}

function escapeAdbText(text) {
  return text
    .replace(/\\/g, '\\\\')
    .replace(/ /g, '%s')
    .replace(/&/g, '\\&')
    .replace(/</g, '\\<')
    .replace(/>/g, '\\>')
    .replace(/\(/g, '\\(')
    .replace(/\)/g, '\\)')
    .replace(/\|/g, '\\|')
    .replace(/;/g, '\\;')
    .replace(/\$/g, '\\$')
    .replace(/"/g, '\\"')
    .replace(/'/g, "\\'");
}

const server = http.createServer(async (req, res) => {
  const url = new URL(req.url || '/', `http://${req.headers.host || 'localhost'}`);

  if (url.pathname === '/' || url.pathname === '/index.html') {
    const html = fs.readFileSync(HTML_PATH, 'utf8');
    res.writeHead(200, { 'Content-Type': 'text/html; charset=utf-8' });
    res.end(html);
    return;
  }

  if (url.pathname === '/api/devices') {
    try {
      const { stdout } = await execFileAsync(ADB_PATH, ['devices', '-l'], { windowsHide: true });
      const lines = stdout
        .split(/\r?\n/)
        .slice(1)
        .map((l) => l.trim())
        .filter((l) => l && !l.startsWith('*'));
      const devices = lines.map((l) => {
        const parts = l.split(/\s+/);
        return { serial: parts[0], state: parts[1], details: parts.slice(2).join(' ') };
      });
      res.writeHead(200, { 'Content-Type': 'application/json' });
      res.end(JSON.stringify({ targetSerial, devices, lanIps: getLanIps() }));
    } catch (err) {
      res.writeHead(500, { 'Content-Type': 'application/json' });
      res.end(JSON.stringify({ error: err.message }));
    }
    return;
  }

  if (url.pathname === '/api/select-device' && req.method === 'POST') {
    let body = '';
    req.on('data', (c) => (body += c));
    req.on('end', () => {
      try {
        const parsed = JSON.parse(body || '{}');
        if (parsed.serial) targetSerial = String(parsed.serial);
        res.writeHead(200, { 'Content-Type': 'application/json' });
        res.end(JSON.stringify({ ok: true, targetSerial }));
      } catch (err) {
        res.writeHead(400, { 'Content-Type': 'application/json' });
        res.end(JSON.stringify({ error: err.message }));
      }
    });
    return;
  }

  if (url.pathname === '/api/launch' && req.method === 'POST') {
    let body = '';
    req.on('data', (c) => (body += c));
    req.on('end', async () => {
      try {
        const { pkg } = JSON.parse(body || '{}');
        const cmp =
          pkg === 'courier'
            ? 'tn.wakelni.courier/.MainActivity'
            : 'tn.wakelni.client/.MainActivity';
        await runAdb(['shell', 'am', 'start', '-W', '-n', cmp], 12000);
        res.writeHead(200, { 'Content-Type': 'application/json' });
        res.end(JSON.stringify({ ok: true, launched: cmp }));
      } catch (err) {
        res.writeHead(500, { 'Content-Type': 'application/json' });
        res.end(JSON.stringify({ error: err.message }));
      }
    });
    return;
  }

  if (url.pathname === '/api/geo-djerba' && req.method === 'POST') {
    try {
      await runAdb(['emu', 'geo', 'fix', '10.8575', '33.8758'], 6000);
      res.writeHead(200, { 'Content-Type': 'application/json' });
      res.end(JSON.stringify({ ok: true, lat: 33.8758, lng: 10.8575 }));
    } catch (err) {
      res.writeHead(500, { 'Content-Type': 'application/json' });
      res.end(JSON.stringify({ error: err.message }));
    }
    return;
  }

  res.writeHead(404);
  res.end('Not found');
});

const wss = new WebSocketServer({ server, path: '/ws' });
let streaming = false;
let clients = new Set();

async function broadcastLoop() {
  if (streaming) return;
  streaming = true;
  while (clients.size > 0) {
    try {
      const png = await capturePngBuffer();
      for (const ws of clients) {
        if (ws.readyState === 1) {
          ws.send(png, { binary: true });
        }
      }
    } catch (err) {
      const msg = JSON.stringify({ type: 'error', message: err.message });
      for (const ws of clients) {
        if (ws.readyState === 1) ws.send(msg);
      }
      await new Promise((r) => setTimeout(r, 1000));
    }
    await new Promise((r) => setTimeout(r, 120));
  }
  streaming = false;
}

wss.on('connection', (ws) => {
  clients.add(ws);
  broadcastLoop();

  ws.on('message', async (raw) => {
    try {
      const cmd = JSON.parse(raw.toString());
      if (cmd.type === 'tap') {
        await runAdb(['shell', 'input', 'tap', String(Math.round(cmd.x)), String(Math.round(cmd.y))]);
      } else if (cmd.type === 'swipe') {
        const dur = Math.max(80, Math.min(1500, Math.round(cmd.duration || 280)));
        await runAdb([
          'shell',
          'input',
          'swipe',
          String(Math.round(cmd.x1)),
          String(Math.round(cmd.y1)),
          String(Math.round(cmd.x2)),
          String(Math.round(cmd.y2)),
          String(dur),
        ]);
      } else if (cmd.type === 'key') {
        await runAdb(['shell', 'input', 'keyevent', String(cmd.keycode)]);
      } else if (cmd.type === 'text' && cmd.text) {
        await runAdb(['shell', 'input', 'text', escapeAdbText(String(cmd.text))]);
      }
    } catch (err) {
      if (ws.readyState === 1) {
        ws.send(JSON.stringify({ type: 'error', message: err.message }));
      }
    }
  });

  ws.on('close', () => {
    clients.delete(ws);
  });
});

server.listen(PORT, '0.0.0.0', () => {
  console.log(`Wakelni Android Browser Stream listening on http://localhost:${PORT}`);
  for (const ip of getLanIps()) {
    console.log(`LAN (${ip.iface}): http://${ip.address}:${PORT}`);
  }
});

