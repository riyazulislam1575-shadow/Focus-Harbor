import fs from 'node:fs';
import http from 'node:http';
import path from 'node:path';

const PORT = 3000;
const HOST = '0.0.0.0';
const PROTOTYPE_INDEX = path.resolve(
  process.cwd(),
  'focus-harbor-build-package',
  'prototype',
  'index.html'
);

const server = http.createServer((req, res) => {
  const urlPath = (req.url || '/').split('?')[0];
  if (urlPath === '/' || urlPath === '/index.html') {
    fs.readFile(PROTOTYPE_INDEX, (err, data) => {
      if (err) {
        res.writeHead(500, { 'Content-Type': 'text/plain; charset=utf-8' });
        res.end('Unable to read focus-harbor-build-package/prototype/index.html');
        return;
      }
      res.writeHead(200, { 'Content-Type': 'text/html; charset=utf-8' });
      res.end(data);
    });
    return;
  }

  res.writeHead(404, { 'Content-Type': 'text/plain; charset=utf-8' });
  res.end('Not found');
});

server.listen(PORT, HOST, () => {
  console.log(`Serving approved prototype on http://${HOST}:${PORT}`);
});
