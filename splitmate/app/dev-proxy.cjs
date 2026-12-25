// Serves the built app and forwards API calls, so the browser only needs port 3000.
const http = require('http'), fs = require('fs'), path = require('path');
const root = path.join(__dirname, 'build/web');
const types = { '.html': 'text/html', '.js': 'text/javascript', '.json': 'application/json',
  '.wasm': 'application/wasm', '.png': 'image/png', '.otf': 'font/otf', '.ttf': 'font/ttf' };

http.createServer((req, res) => {
  const port = req.url.startsWith('/api/') ? 8081
    : req.url.startsWith('/identitytoolkit.googleapis.com/') ? 9099 : null;
  if (port) {
    const headers = { ...req.headers, host: `127.0.0.1:${port}` };
    delete headers.origin;
    const out = http.request({ host: '127.0.0.1', port, path: req.url, method: req.method, headers },
      r => { res.writeHead(r.statusCode, r.headers); r.pipe(res); });
    out.on('error', () => { res.writeHead(502); res.end('Service not running'); });
    return req.pipe(out);
  }
  let file = path.join(root, path.normalize(req.url.split('?')[0]));
  if (file.endsWith(path.sep)) file += 'index.html';
  fs.readFile(file, (err, data) => {
    if (err) { res.writeHead(404); return res.end('Not found'); }
    res.writeHead(200, { 'Content-Type': types[path.extname(file)] || 'application/octet-stream' });
    res.end(data);
  });
}).listen(3000, () => console.log('Open port 3000'));
