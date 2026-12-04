// Local fixture and evidence sink for the Apifox Quick Request.
const fs = require('node:fs');
const http = require('node:http');
const { randomBytes, randomUUID } = require('node:crypto');

const [settingsPath, outputPath] = process.argv.slice(2);
if (!settingsPath || !outputPath) throw new Error('Usage: node Apifox-CmsFixture.cjs <local-settings.json> <result.json>');
const password = JSON.parse(fs.readFileSync(settingsPath, 'utf8')).admin;
if (typeof password !== 'string' || password.length < 10) throw new Error('Initial CMS administrator password is missing');
const nonce = randomBytes(24).toString('hex');
const base = 'http://127.0.0.1:18093/course-cms/api/';

const server = http.createServer((req, res) => {
  res.setHeader('Cache-Control', 'no-store');
  res.setHeader('Content-Type', 'application/json; charset=utf-8');
  const finish = (status, value) => { res.statusCode = status; res.end(JSON.stringify(value)); };
  if (req.method === 'GET' && req.url === '/suite') {
    return finish(200, { base, nonce, suffix: randomUUID().slice(0, 7) });
  }
  if (req.headers['x-local-suite'] !== nonce || req.method !== 'POST') {
    return finish(404, { message: 'Not found' });
  }
  if (req.url === '/admin') return finish(200, { username: 'cms_admin', password });
  if (req.url !== '/results') return finish(404, { message: 'Not found' });

  let raw = '';
  req.setEncoding('utf8');
  req.on('data', (chunk) => {
    raw += chunk;
    if (raw.length > 150000) req.destroy();
  });
  req.on('end', () => {
    try {
      const rows = JSON.parse(raw);
      if (!Array.isArray(rows) || rows.length < 1 ||
          rows.some(row => typeof row.name !== 'string' || typeof row.passed !== 'boolean')) {
        return finish(400, { message: 'Invalid assertion rows' });
      }
      const cases = rows.map(({name, method, path, expected, actual, passed}) =>
        ({name, method, path, expected, actual, passed}));
      const passed = cases.filter(row => row.passed).length;
      fs.writeFileSync(outputPath, JSON.stringify({
        client: 'Apifox Desktop · 快捷请求后置脚本', at: new Date().toISOString(),
        total: cases.length, passed, cases
      }, null, 2) + '\n', 'utf8');
      return finish(200, { passed, total: cases.length });
    } catch {
      return finish(400, { message: 'Result was not recorded' });
    }
  });
});
server.listen(18103, '127.0.0.1', () => console.log('Apifox fixture: http://127.0.0.1:18103/suite'));
