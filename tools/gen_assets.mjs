// Generates all PNG textures + item model JSON for the mod (no external deps).
// Usage: node forge-mod/tools/gen_assets.mjs
import fs from 'fs';
import zlib from 'zlib';
import path from 'path';
import { fileURLToPath } from 'url';

const __dirname = path.dirname(fileURLToPath(import.meta.url));
const RES = path.join(__dirname, '..', 'src', 'main', 'resources', 'assets', 'greatone');

// ---------- tiny PNG writer ----------
const crcTable = (() => {
  const t = new Uint32Array(256);
  for (let n = 0; n < 256; n++) {
    let c = n;
    for (let k = 0; k < 8; k++) c = c & 1 ? 0xedb88320 ^ (c >>> 1) : c >>> 1;
    t[n] = c >>> 0;
  }
  return t;
})();
const crc32 = (buf) => {
  let c = 0xffffffff;
  for (const b of buf) c = crcTable[(c ^ b) & 0xff] ^ (c >>> 8);
  return (c ^ 0xffffffff) >>> 0;
};
const chunk = (type, data) => {
  const len = Buffer.alloc(4); len.writeUInt32BE(data.length);
  const td = Buffer.concat([Buffer.from(type), data]);
  const crc = Buffer.alloc(4); crc.writeUInt32BE(crc32(td));
  return Buffer.concat([len, td, crc]);
};
class Img {
  constructor(w, h) { this.w = w; this.h = h; this.d = new Uint8Array(w * h * 4); }
  set(x, y, c) {
    if (x < 0 || y < 0 || x >= this.w || y >= this.h) return;
    const i = (y * this.w + x) * 4;
    this.d[i] = c[0]; this.d[i + 1] = c[1]; this.d[i + 2] = c[2]; this.d[i + 3] = c[3] ?? 255;
  }
  get(x, y) {
    if (x < 0 || y < 0 || x >= this.w || y >= this.h) return [0, 0, 0, 0];
    const i = (y * this.w + x) * 4;
    return [this.d[i], this.d[i + 1], this.d[i + 2], this.d[i + 3]];
  }
  rect(x0, y0, x1, y1, c) { for (let y = y0; y <= y1; y++) for (let x = x0; x <= x1; x++) this.set(x, y, typeof c === 'function' ? c(x, y) : c); }
  line(x0, y0, x1, y1, c, th = 1) {
    const n = Math.max(Math.abs(x1 - x0), Math.abs(y1 - y0)) * 2 + 1;
    for (let i = 0; i <= n; i++) {
      const x = Math.round(x0 + ((x1 - x0) * i) / n), y = Math.round(y0 + ((y1 - y0) * i) / n);
      for (let a = 0; a < th; a++) for (let b = 0; b < th; b++) this.set(x + a, y + b, c);
    }
  }
  outline(c) {
    const src = new Uint8Array(this.d);
    const alpha = (x, y) => (x < 0 || y < 0 || x >= this.w || y >= this.h ? 0 : src[(y * this.w + x) * 4 + 3]);
    for (let y = 0; y < this.h; y++) for (let x = 0; x < this.w; x++) {
      if (alpha(x, y) === 0 && (alpha(x - 1, y) || alpha(x + 1, y) || alpha(x, y - 1) || alpha(x, y + 1))) this.set(x, y, c);
    }
  }
  png() {
    const raw = Buffer.alloc((this.w * 4 + 1) * this.h);
    for (let y = 0; y < this.h; y++) {
      raw[y * (this.w * 4 + 1)] = 0;
      Buffer.from(this.d.buffer, y * this.w * 4, this.w * 4).copy(raw, y * (this.w * 4 + 1) + 1);
    }
    const ihdr = Buffer.alloc(13);
    ihdr.writeUInt32BE(this.w, 0); ihdr.writeUInt32BE(this.h, 4); ihdr[8] = 8; ihdr[9] = 6;
    return Buffer.concat([Buffer.from([137, 80, 78, 71, 13, 10, 26, 10]), chunk('IHDR', ihdr), chunk('IDAT', zlib.deflateSync(raw)), chunk('IEND', Buffer.alloc(0))]);
  }
}
let seed = 1337;
const rnd = () => ((seed = (seed * 1664525 + 1013904223) >>> 0) / 4294967296);
const noise = (base, amp) => () => { const n = (rnd() - 0.5) * amp; return [clamp(base[0] + n), clamp(base[1] + n), clamp(base[2] + n), 255]; };
const clamp = (v) => Math.max(0, Math.min(255, Math.round(v)));
const save = (rel, img) => { const p = path.join(RES, rel); fs.mkdirSync(path.dirname(p), { recursive: true }); fs.writeFileSync(p, img.png()); };
const json = (rel, obj) => { const p = path.join(RES, rel); fs.mkdirSync(path.dirname(p), { recursive: true }); fs.writeFileSync(p, JSON.stringify(obj, null, 2)); };

// ---------- entity textures ----------
function fillNoise(img, x0, y0, x1, y1, base, amp) { for (let y = y0; y <= y1; y++) for (let x = x0; x <= x1; x++) img.set(x, y, noise(base, amp)()); }

// Great sheep 64x32 (pig-style layout)
{
  const t = new Img(64, 32);
  fillNoise(t, 0, 0, 63, 31, [178, 178, 186], 26);
  // face (front of head at 8..16, 8..16)
  fillNoise(t, 8, 8, 15, 15, [120, 120, 130], 14);
  t.set(9, 11, [20, 20, 25, 255]); t.set(10, 11, [20, 20, 25, 255]);
  t.set(13, 11, [20, 20, 25, 255]); t.set(14, 11, [20, 20, 25, 255]);
  t.set(11, 13, [60, 50, 55, 255]); t.set(12, 13, [60, 50, 55, 255]);
  save('textures/entity/great_sheep.png', t);
}

// Boss textures 128x128
function bossTex(file, o) {
  const t = new Img(128, 128);
  fillNoise(t, 0, 0, 127, 127, o.base, o.amp);
  if (o.cloth) fillNoise(t, 30, 0, 74, 28, o.cloth, 18);               // robe
  if (o.haloC) fillNoise(t, 0, 80, 40, 99, o.haloC, 10);                // halo
  if (o.cloudC) fillNoise(t, 64, 112, 100, 127, o.cloudC, 24);          // clouds
  // red / glowing zone (eyes, spikes, wrist ties)
  for (let y = 100; y < 112; y++) for (let x = 100; x < 128; x++) t.set(x, y, [o.glow[0], clamp(o.glow[1] + rnd() * 30), clamp(o.glow[2] + rnd() * 30), 255]);
  if (o.cracks) for (let i = 0; i < 160; i++) { t.set(Math.floor(rnd() * 100), Math.floor(rnd() * 100), [o.glow[0], 30, 30, 255]); }
  save(file, t);
}
bossTex('textures/entity/guardian_p1.png', { base: [176, 176, 184], amp: 30, glow: [230, 30, 40] });
bossTex('textures/entity/guardian_p2.png', { base: [88, 92, 108], amp: 36, glow: [255, 40, 60], cracks: true });
bossTex('textures/entity/guardian_p3.png', { base: [18, 18, 24], amp: 14, cloth: [120, 116, 108], haloC: [235, 235, 230], cloudC: [196, 198, 206], glow: [220, 40, 70] });

// ---------- item icons (16x16) ----------
const PAL = {
  judgment: { main: [95, 40, 190], edge: [220, 190, 255], hilt: [40, 30, 60], gem: [255, 80, 200], out: [20, 10, 35, 255] },
  chosen: { main: [250, 220, 90], edge: [255, 255, 235], hilt: [140, 90, 30], gem: [90, 220, 255], out: [60, 40, 10, 255] },
  bow: { main: [255, 205, 80], edge: [255, 250, 200], hilt: [120, 70, 30], gem: [90, 220, 255], out: [60, 40, 10, 255] },
  hero: { main: [48, 48, 58], edge: [210, 30, 55], hilt: [235, 190, 80], gem: [255, 90, 90], out: [10, 10, 14, 255] },
  future: { main: [35, 75, 120], edge: [70, 230, 255], hilt: [240, 250, 255], gem: [120, 255, 255], out: [8, 20, 40, 255] },
};
const col = (c, a = 255) => [c[0], c[1], c[2], a];
function swordIcon(p) {
  const t = new Img(16, 16);
  t.line(3, 12, 14, 1, col(p.main), 2);
  t.line(4, 12, 14, 2, col(p.edge), 1);
  t.line(2, 9, 8, 15, col(p.hilt), 2);          // guard
  t.line(1, 14, 4, 11, col(p.hilt), 2);         // grip
  t.set(1, 14, col(p.gem)); t.set(5, 11, col(p.gem)); t.set(6, 10, col(p.gem));
  t.outline(p.out);
  return t;
}
function bowIcon(p) {
  const t = new Img(16, 16);
  for (let i = 0; i <= 40; i++) {
    const a = (i / 40) * Math.PI - Math.PI / 2;
    t.set(Math.round(4 + Math.cos(a) * 7), Math.round(8 + Math.sin(a) * 7), col(p.main));
    t.set(Math.round(5 + Math.cos(a) * 7), Math.round(8 + Math.sin(a) * 7), col(p.hilt));
  }
  t.line(4, 1, 4, 15, col(p.edge), 1);
  t.set(11, 8, col(p.gem)); t.set(12, 8, col(p.gem)); t.set(11, 7, col(p.edge));
  t.outline(p.out);
  return t;
}
function armorIcon(kind, p) {
  const t = new Img(16, 16);
  const M = col(p.main), E = col(p.edge), H = col(p.hilt), G = col(p.gem);
  if (kind === 'helmet') {
    t.rect(3, 4, 12, 12, M); t.rect(2, 7, 3, 12, M); t.rect(12, 7, 13, 12, M);
    t.rect(5, 9, 10, 10, [10, 10, 15, 255]); t.rect(7, 2, 8, 4, E); t.rect(3, 4, 12, 4, E);
    t.set(7, 9, G); t.set(8, 9, G);
  } else if (kind === 'chestplate') {
    t.rect(3, 3, 12, 14, M); t.rect(0, 2, 3, 7, M); t.rect(12, 2, 15, 7, M);
    t.rect(6, 2, 9, 4, [0, 0, 0, 0]); t.rect(7, 5, 8, 12, E); t.rect(3, 13, 12, 14, H);
    t.set(7, 8, G); t.set(8, 8, G);
  } else if (kind === 'leggings') {
    t.rect(3, 2, 12, 6, M); t.rect(3, 7, 6, 14, M); t.rect(9, 7, 12, 14, M);
    t.rect(3, 2, 12, 3, H); t.rect(4, 8, 5, 12, E); t.rect(10, 8, 11, 12, E); t.set(7, 4, G); t.set(8, 4, G);
  } else {
    t.rect(2, 7, 6, 13, M); t.rect(9, 7, 13, 13, M); t.rect(1, 12, 6, 14, E); t.rect(9, 12, 14, 14, E);
    t.rect(2, 7, 6, 8, H); t.rect(9, 7, 13, 8, H);
  }
  t.outline(p.out);
  return t;
}
save('textures/item/judgment.png', swordIcon(PAL.judgment));
save('textures/item/chosen_sword.png', swordIcon(PAL.chosen));
save('textures/item/chosen_bow.png', bowIcon(PAL.bow));
for (const [set, p] of [['hero', PAL.hero], ['future', PAL.future]]) {
  for (const [k, name] of [['helmet', 'helmet'], ['chestplate', 'chestplate'], ['leggings', 'leggings'], ['boots', 'boots']]) {
    save(`textures/item/${set}_${name}.png`, armorIcon(k, p));
  }
}

// ---------- worn armor layers (64x32) ----------
function armorLayer(file, p, layer) {
  const t = new Img(64, 32);
  for (let y = 0; y < 32; y++) for (let x = 0; x < 64; x++) {
    const n = (rnd() - 0.5) * 16;
    let c = [p.main[0] + n, p.main[1] + n, p.main[2] + n];
    if (y % 6 === 0) c = [...p.edge];                          // accent bands
    if ((x + y) % 11 === 0 && layer === 1) c = [...p.hilt];    // trim
    if (x % 16 === 7 && y % 8 === 3) c = [...p.gem];           // glowing studs
    t.set(x, y, [clamp(c[0]), clamp(c[1]), clamp(c[2]), 255]);
  }
  save(file, t);
}
for (const [set, p] of [['hero', PAL.hero], ['future', PAL.future]]) {
  armorLayer(`textures/models/armor/${set}_layer_1.png`, p, 1);
  armorLayer(`textures/models/armor/${set}_layer_2.png`, p, 2);
}

// ---------- item models ----------
const gen = (tex, parent = 'minecraft:item/generated') => ({ parent, textures: { layer0: `greatone:item/${tex}` } });
json('models/item/judgment.json', gen('judgment', 'minecraft:item/handheld'));
json('models/item/chosen_sword.json', gen('chosen_sword', 'minecraft:item/handheld'));
json('models/item/chosen_bow.json', gen('chosen_bow', 'minecraft:item/bow'));
for (const set of ['hero', 'future']) for (const n of ['helmet', 'chestplate', 'leggings', 'boots']) json(`models/item/${set}_${n}.json`, gen(`${set}_${n}`));
json('models/item/great_sheep_spawn_egg.json', { parent: 'minecraft:item/template_spawn_egg' });
json('models/item/forgotten_guardian_spawn_egg.json', { parent: 'minecraft:item/template_spawn_egg' });
console.log('assets generated in', RES);
