import http from "node:http";
import fs from "node:fs";
import path from "node:path";

const MIME = {
  ".html": "text/html; charset=utf-8",
  ".js": "text/javascript; charset=utf-8",
  ".mjs": "text/javascript; charset=utf-8",
  ".css": "text/css; charset=utf-8",
  ".json": "application/json; charset=utf-8",
  ".svg": "image/svg+xml",
  ".png": "image/png",
  ".jpg": "image/jpeg",
  ".jpeg": "image/jpeg",
  ".webp": "image/webp",
  ".ico": "image/x-icon",
  ".woff": "font/woff",
  ".woff2": "font/woff2",
  ".ttf": "font/ttf",
  ".mp3": "audio/mpeg",
  ".webmanifest": "application/manifest+json",
  ".txt": "text/plain; charset=utf-8",
  ".xml": "application/xml",
};

export function startServer(distDir) {
  const server = http.createServer((req, res) => {
    let urlPath;
    try {
      urlPath = decodeURIComponent(new URL(req.url, "http://x").pathname);
    } catch {
      urlPath = "/";
    }
    const candidates = [];
    const safe = path.normalize(urlPath).replace(/^(\.\.[/\\])+/, "");
    const direct = path.join(distDir, safe);
    candidates.push(direct);
    if (!path.extname(direct)) {
      candidates.push(path.join(direct, "index.html"));
      candidates.push(direct + ".html");
    }
    candidates.push(path.join(distDir, "index.html"));
    for (const c of candidates) {
      try {
        if (fs.existsSync(c) && fs.statSync(c).isFile()) {
          const body = fs.readFileSync(c);
          const type = MIME[path.extname(c).toLowerCase()] || "application/octet-stream";
          const status = c.includes("404.html") ? 404 : 200;
          res.writeHead(status, { "content-type": type, "cache-control": "no-store" });
          res.end(body);
          return;
        }
      } catch {
        /* keep looking */
      }
    }
    res.writeHead(404, { "content-type": "text/plain" });
    res.end("not found");
  });
  return new Promise((resolve) => {
    server.listen(0, "127.0.0.1", () => {
      const { port } = server.address();
      resolve({ port, server, close: () => new Promise((r) => server.close(r)) });
    });
  });
}
