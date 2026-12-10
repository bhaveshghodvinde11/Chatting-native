# Chattingo signaling service

This service routes short-lived WebRTC negotiation messages (`offer`, `answer`, `ice`) and presence. It deliberately does not store profile data, friend-request bodies, chat messages, private keys, or message history.

## Run locally

```bash
npm install
PORT=8080 npm start
```

`GET /healthz` returns a basic health response. The WebSocket endpoint is `/`.

## Production requirements

Expose this process behind a TLS reverse proxy and use `wss://`; the Android client rejects non-WSS URLs. Add a TURN server with short-lived credentials before claiming internet-wide connectivity—STUN alone will fail for some NATs and mobile networks. Keep the signaling service stateless, restrict payload size/rate, omit message bodies from logs, and configure a firewall/reverse proxy with TLS, origin policy, and connection limits.

The server is not a complete production deployment by itself. A hosting URL, TLS certificate, TURN URI/credentials, monitoring, and two-device connectivity tests are still required before publishing a fully working P2P APK.
