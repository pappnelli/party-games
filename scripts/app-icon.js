// Turns the drawings in scripts/icon into the launcher icon, the web icons and the cards of the opening screen.
// Needs Chrome (or CHROME=path to another Chromium). Run: node scripts/app-icon.js
const fs = require('fs');
const os = require('os');
const path = require('path');
const { execFileSync } = require('child_process');
const { pathToFileURL } = require('url');

const root = path.join(__dirname, '..');
const launcher = 'apps/android/src/main/res/drawable-nodpi';
const web = 'apps/web/src/wasmJsMain/resources';
const shared = 'ui/designsystem/src/commonMain/composeResources/drawable';
const chrome = process.env.CHROME || 'C:/Program Files/Google/Chrome/Application/chrome.exe';

// Drawings on top of each other, width, height, file, how much of the drawing is left out on each side, and the size
// of the last drawing: a round launcher icon would cut the corners off full-size cards.
const jobs = [
    [['city'], 864, 864, `${launcher}/ic_launcher_city.webp`],
    [['cards'], 864, 864, `${launcher}/ic_launcher_cards.webp`, 0, 0.86],
    [['mono'], 432, 432, `${launcher}/ic_launcher_mono.webp`, 0, 0.86],
    [['icon'], 180, 180, `${web}/icon-180.png`],
    [['icon'], 192, 192, `${web}/icon-192.png`],
    [['icon'], 512, 512, `${web}/icon-512.png`],
    // Any shape may be cut out of this one, so the cards keep away from its edges.
    [['city', 'cards'], 512, 512, `${web}/icon-maskable-512.png`, 1 / 6, 0.8],
    [['city'], 1080, 1080, `${shared}/opening_city.webp`],
    ...['lips', 'cocktail', 'dice'].map(name => [[`card_${name}`], 440, 680, `${shared}/card_${name}.webp`]),
];

const drawings = Object.fromEntries([...new Set(jobs.flatMap(job => job[0]))].map(name =>
    [name, 'data:image/svg+xml;base64,' + fs.readFileSync(path.join(__dirname, 'icon', `${name}.svg`)).toString('base64')]));

async function draw(jobs, drawings) {
    const done = [];
    for (const [names, width, height, file, crop = 0, last = 1] of jobs) {
        const canvas = document.createElement('canvas');
        canvas.width = width;
        canvas.height = height;
        const pen = canvas.getContext('2d');
        const grow = 1 / (1 - 2 * crop);
        for (const [index, name] of names.entries()) {
            const picture = new Image(width * grow, height * grow);
            picture.src = drawings[name];
            await picture.decode();
            const size = index === names.length - 1 ? last : 1;
            const [w, h] = [width * grow * size, height * grow * size];
            pen.drawImage(picture, (width - w) / 2, (height - h) / 2, w, h);
        }
        done.push([file, canvas.toDataURL(file.endsWith('.png') ? 'image/png' : 'image/webp', 0.92)]);
    }
    document.body.textContent = 'READY' + JSON.stringify(done) + 'END';
}

const work = fs.mkdtempSync(path.join(os.tmpdir(), 'app-icon-'));
const page = path.join(work, 'page.html');
fs.writeFileSync(page, `<body><script>(${draw})(${JSON.stringify(jobs)}, ${JSON.stringify(drawings)})</script></body>`);
const dom = execFileSync(chrome, ['--headless=new', '--disable-gpu', `--user-data-dir=${path.join(work, 'chrome')}`,
    '--virtual-time-budget=20000', '--dump-dom', pathToFileURL(page).href], { maxBuffer: 1 << 28, stdio: ['ignore', 'pipe', 'ignore'] }).toString();
const found = dom.match(/READY(\[.*\])END/);
if (!found) throw new Error('Chrome did not finish the drawings');
for (const [file, data] of JSON.parse(found[1])) {
    const target = path.join(root, file);
    fs.mkdirSync(path.dirname(target), { recursive: true });
    fs.writeFileSync(target, Buffer.from(data.split(',')[1], 'base64'));
    console.log(file, fs.statSync(target).size);
}
