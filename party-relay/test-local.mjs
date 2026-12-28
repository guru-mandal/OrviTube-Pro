// No external network or deployment. Exercise actual Worker functions with local fake bindings.
import assert from "node:assert/strict";
import { readFile } from "node:fs/promises";
const raw = await readFile(new URL("./src/index.js", import.meta.url), "utf8");
const source = raw.replace('import { DurableObject } from "cloudflare:workers";',
    'class DurableObject { constructor(ctx, env) { this.ctx = ctx; this.env = env; } }');
assert.notEqual(source, raw);
const { default: worker, Room } = await import("data:text/javascript;base64," + Buffer.from(source).toString("base64"));
const allow = { limit: async () => ({ success: true }) };
const deny = { limit: async () => ({ success: false }) };
let created;
const env = { NEW_LIMIT: allow, JOIN_LIMIT: allow, ROOMS: {
    idFromName: name => name,
    get: name => ({ create: async key => { created = { name, key }; return true; },
        fetch: async () => new Response("socket mock") })
}};
const request = (path, options) => new Request("http://local" + path, options);
let response = await worker.fetch(request("/new", {method: "POST"}), env);
assert.equal(response.status, 200);
const { code, key } = await response.json();
assert.match(code, /^[A-HJKMNP-Z2-9]{6}$/);
assert.equal(key, created.key);
assert.equal(code, created.name);
assert.equal((await worker.fetch(request("/new", {method: "POST"}), {...env, NEW_LIMIT: deny})).status, 429);
assert.equal((await worker.fetch(request("/room/" + code), env)).status, 426);
assert.equal((await worker.fetch(request("/room/" + code, {headers: {Upgrade: "websocket"}}), {...env, JOIN_LIMIT: deny})).status, 429);
assert.equal((await worker.fetch(request("/j/INVALID"), env)).status, 404);
const invite = await worker.fetch(request("/j/" + code.toLowerCase()), env);
assert.match(await invite.text(), new RegExp("orvitube://party/" + code));
// Direct message authorization: the guest cannot broadcast a state, host can.
const makeSocket = host => ({ attachment: { host }, readyState: 1, messages: [],
    deserializeAttachment() { return this.attachment; },
    serializeAttachment(o) { this.attachment = o; },
    send(text) { this.messages.push(JSON.parse(text)); },
    close() { this.readyState = 3; }
});
const host = makeSocket(true), guest = makeSocket(false);
// Only the OPEN constant is used by the fake sockets; also work on Node 20.
globalThis.WebSocket ??= { OPEN: 1 };
const ctx = { getWebSockets: () => [host, guest], storage: { get: async () => undefined } };
const room = new Room(ctx, {});
const msg = JSON.stringify({ t: "state", videoId: "abcdefghijk", position: 5000, playing: true, speed: 1 });
await room.webSocketMessage(guest, msg);
assert.equal(host.messages.length, 0);
await room.webSocketMessage(host, msg);
assert.equal(guest.messages.at(-1).position, 5000);
await room.webSocketMessage(host, JSON.stringify({t: "state", videoId: "<bad>", position: 100}));
assert.equal(guest.messages.length, 1);
console.log("Party local routing and host authorization checks passed");
