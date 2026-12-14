// Starts every game over several phones on a running server, here the phone's own one in the shrunk
// release build, where a class stripped by mistake would only show at run time.
// Usage: node all-games.js ws://host:port/ws
const fs = require('fs');
const path = require('path');

const games = fs.readFileSync(path.join(__dirname, 'online-games.txt'), 'utf8').split(/\s+/).filter(Boolean);
const seats = ['Anna', 'Bela', 'Cili', 'Dani', 'Gabi'].map((name) => ({ name, language: 'HU' }));
const socket = new WebSocket(process.argv[2]);
let room = null;
let failed = null;

socket.onmessage = (event) => {
  const message = JSON.parse(event.data);
  if (message.type === 'room') room = message;
  if (message.type === 'failed') failed = message.reason;
};
socket.onclose = () => {
  failed = failed || 'connection closed';
};

const sleep = (millis) => new Promise((done) => setTimeout(done, millis));

// The server drops a device that talks too fast.
async function send(message) {
  await sleep(150);
  socket.send(JSON.stringify(message));
}

async function until(done, millis = 15000) {
  for (let waited = 0; waited < millis; waited += 50) {
    if (done()) return true;
    await sleep(50);
  }
  return false;
}

(async () => {
  await new Promise((open, error) => {
    socket.onopen = open;
    socket.onerror = () => error(new Error('no connection'));
  });
  await send({ type: 'create', seats, version: 1 });
  if (!(await until(() => room))) throw new Error(`no room: ${failed}`);
  const stuck = [];
  for (const game of games) {
    failed = null;
    await send({ type: 'start', game, profile: {} });
    await until(() => failed || room.game?.game === game);
    if (room.game?.game !== game) stuck.push(`${game} (${failed || 'no answer'})`);
    await send({ type: 'endGame' });
    if (!(await until(() => !room.game))) throw new Error(`${game} did not end: ${failed}`);
  }
  if (stuck.length) throw new Error(`did not start: ${stuck.join(', ')}`);
  console.log(`${games.length} games started`);
  process.exit(0);
})().catch((error) => {
  console.log(error.message);
  process.exit(1);
});
