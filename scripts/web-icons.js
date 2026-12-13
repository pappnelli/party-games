// Draws the web app's icons (the cocktail glass of the Android launcher). Run: node scripts/web-icons.js
const fs = require('fs');
const zlib = require('zlib');
const path = require('path');

const BACKGROUND = [0x12, 0x0e, 0x1c];
const PINK = [0xff, 0x4f, 0xa3];
const TEAL = [0x38, 0xe8, 0xd0];
const YELLOW = [0xff, 0xd2, 0x3f];
const stem = [[52, 58], [56, 58], [56, 74], [66, 74], [66, 78], [42, 78], [42, 74], [52, 74]];
const bowl = [[32, 36], [76, 36], [54, 60]];

function inside(polygon, x, y) {
    let odd = false;
    for (let i = 0, j = polygon.length - 1; i < polygon.length; j = i++) {
        const [ax, ay] = polygon[i];
        const [bx, by] = polygon[j];
        if ((ay > y) !== (by > y) && x < ((bx - ax) * (y - ay)) / (by - ay) + ax) odd = !odd;
    }
    return odd;
}

function colour(x, y) {
    if (inside(bowl, x, y)) return PINK;
    if (inside(stem, x, y)) return TEAL;
    if (Math.hypot(x - 70, y - 31) <= 5) return YELLOW;
    return BACKGROUND;
}

function chunk(type, data) {
    const body = Buffer.concat([Buffer.from(type), data]);
    const out = Buffer.alloc(body.length + 8);
    out.writeUInt32BE(data.length, 0);
    body.copy(out, 4);
    out.writeUInt32BE(zlib.crc32(body) >>> 0, body.length + 4);
    return out;
}

function png(size) {
    const SAMPLES = 4;
    const rows = Buffer.alloc(size * (size * 3 + 1));
    for (let py = 0; py < size; py++) {
        for (let px = 0; px < size; px++) {
            const sum = [0, 0, 0];
            for (let s = 0; s < SAMPLES * SAMPLES; s++) {
                // The launcher shows the middle 72 of the 108 units; so does this.
                const x = 18 + ((px + ((s % SAMPLES) + 0.5) / SAMPLES) * 72) / size;
                const y = 18 + ((py + (Math.floor(s / SAMPLES) + 0.5) / SAMPLES) * 72) / size;
                colour(x, y).forEach((value, i) => { sum[i] += value; });
            }
            sum.forEach((value, i) => {
                rows[py * (size * 3 + 1) + 1 + px * 3 + i] = Math.round(value / (SAMPLES * SAMPLES));
            });
        }
    }
    const header = Buffer.alloc(13);
    header.writeUInt32BE(size, 0);
    header.writeUInt32BE(size, 4);
    header.set([8, 2, 0, 0, 0], 8);
    return Buffer.concat([
        Buffer.from([0x89, 0x50, 0x4e, 0x47, 0x0d, 0x0a, 0x1a, 0x0a]),
        chunk('IHDR', header),
        chunk('IDAT', zlib.deflateSync(rows, { level: 9 })),
        chunk('IEND', Buffer.alloc(0)),
    ]);
}

const out = path.join(__dirname, '..', 'apps', 'web', 'src', 'wasmJsMain', 'resources');
for (const size of [180, 192, 512]) fs.writeFileSync(path.join(out, `icon-${size}.png`), png(size));
