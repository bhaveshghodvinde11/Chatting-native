"use strict";

const http = require("http");
const crypto = require("crypto");
const { WebSocketServer, WebSocket } = require("ws");

const port = Number(process.env.PORT || 8080);
const maxMessageBytes = 128 * 1024;
const maxPeersPerIp = 20;
const peers = new Map(); // peerId -> { socket, ip, lastSeen, fingerprint }
const ipCounts = new Map();

function send(socket, value) {
  if (socket.readyState === WebSocket.OPEN) socket.send(JSON.stringify(value));
}
function validId(value) { return typeof value === "string" && /^[A-Za-z0-9_.:-]{8,128}$/.test(value); }
function clientIp(request) { return (request.headers["x-forwarded-for"] || request.socket.remoteAddress || "unknown").split(",")[0].trim(); }
function removePeer(peerId, socket) {
  const record = peers.get(peerId);
  if (!record || record.socket !== socket) return;
  peers.delete(peerId);
  ipCounts.set(record.ip, Math.max(0, (ipCounts.get(record.ip) || 1) - 1));
}
function route(record, payload) {
  const target = peers.get(payload.toPeerId);
  if (!target || target.socket.readyState !== WebSocket.OPEN) {
    send(record.socket, { op: "unavailable", toPeerId: payload.toPeerId });
    return;
  }
  // The signaling server routes only negotiation metadata. It cannot interpret data-channel chat bodies.
  send(target.socket, { op: payload.op, fromPeerId: record.peerId, payload: payload.payload });
}

const server = http.createServer((request, response) => {
  if (request.url === "/healthz") { response.writeHead(200, { "content-type": "application/json" }); response.end('{"ok":true}'); return; }
  response.writeHead(404); response.end();
});
const wss = new WebSocketServer({ server, maxPayload: maxMessageBytes });

wss.on("connection", (socket, request) => {
  const ip = clientIp(request);
  if ((ipCounts.get(ip) || 0) >= maxPeersPerIp) { socket.close(1013, "rate limit"); return; }
  let peerId = null;
  let windowStarted = Date.now(); let messagesInWindow = 0;
  socket.on("message", raw => {
    if (raw.length > maxMessageBytes) { socket.close(1009, "payload too large"); return; }
    if (Date.now() - windowStarted > 10000) { windowStarted = Date.now(); messagesInWindow = 0; }
    if (++messagesInWindow > 100) { socket.close(1013, "rate limit"); return; }
    let message; try { message = JSON.parse(raw.toString("utf8")); } catch { socket.close(1003, "invalid json"); return; }
    if (message.op === "hello") {
      if (peerId || !validId(message.peerId) || typeof message.publicKeyFingerprint !== "string") { socket.close(1008, "invalid hello"); return; }
      peerId = message.peerId;
      const old = peers.get(peerId); if (old) old.socket.close(4001, "replaced");
      peers.set(peerId, { socket, peerId, ip, fingerprint: message.publicKeyFingerprint, lastSeen: Date.now() });
      ipCounts.set(ip, (ipCounts.get(ip) || 0) + 1);
      send(socket, { op: "ready", peerId, protocolVersion: 1 });
      return;
    }
    const record = peerId && peers.get(peerId);
    if (!record) { socket.close(1008, "hello required"); return; }
    record.lastSeen = Date.now();
    if (message.op === "presence") { send(socket, { op: "presence", peers: Array.from(peers.values()).map(p => ({ peerId: p.peerId, publicKeyFingerprint: p.fingerprint })) }); return; }
    if (["offer", "answer", "ice", "request"].includes(message.op) && validId(message.toPeerId) && message.payload && typeof message.payload === "object") route(record, message);
  });
  socket.on("close", () => removePeer(peerId, socket));
  socket.on("error", () => removePeer(peerId, socket));
});
setInterval(() => { const cutoff = Date.now() - 90000; for (const [id, peer] of peers) if (peer.lastSeen < cutoff) peer.socket.close(1001, "idle"); }, 30000).unref();
server.listen(port, "0.0.0.0", () => console.log(`Chattingo signaling listening on :${port}`));
