/**
 * Synthetic readers of the A/B experiment (ISSUE-24 / #53, C-REL-TEAM), through the gateway. Two steps, chosen by STEP:
 *   prepare  registers READERS readers. 90 % of them borrow and return one book, spread evenly by the BOOKS, so that
 *            the order of popularity does not change; the genre of that book is the genre the reader likes. The other
 *            10 % have no history.
 *   use      each reader sees the recommendations 3 times and may borrow a book, which is returned.
 *
 * What a reader does depends only on the books in the answer, never on the variant, which the reader does not know:
 *   with a book of the genre he likes, borrows it with probability P_LIKED; without it, borrows one of the others with
 *   P_OTHER; who borrows none of them still borrows any other book with P_ELSEWHERE.
 * These values are an assumption of the campaign, not a measure of real readers.
 *
 * Prints one JSON line per reader (raw data). Env: STEP, PREFIX, READERS, PASSWORD, BOOKS ("isbn|genre;..."), BASE_URL
 */
import http from 'k6/http';
import exec from 'k6/execution';
import { sleep } from 'k6';
import { measurementOptions, loginJwt, authHeaders, recordStatusClass } from '../../common/k6-helpers.js';

const BASE = (__ENV.BASE_URL || 'http://gateway').replace(/\/+$/, '');
const LENDINGS = `${BASE}/api/lendings`;
const READERS = Number(__ENV.READERS);
const STEP = __ENV.STEP;
const BOOKS = __ENV.BOOKS.split(';').map((line) => { const [isbn, genre] = line.split('|'); return { isbn, genre }; });
const P_LIKED = 0.5, P_OTHER = 0.1, P_ELSEWHERE = 0.1;

export const options = measurementOptions({
  [STEP]: { executor: 'shared-iterations', exec: STEP, vus: Number(__ENV.VUS || 8), iterations: READERS,
    maxDuration: '10m' },
});

const hasHistory = (i) => i % 10 !== 9;
const favourite = (i) => BOOKS[(i - Math.floor(i / 10)) % BOOKS.length];
const username = (i) => `${__ENV.PREFIX}-${String(i).padStart(4, '0')}@example.com`;
const pick = (list) => list[Math.floor(Math.random() * list.length)];

export function setup() {
  return { librarian: loginJwt(BASE, __ENV.LMS_LIBRARIAN_USER || 'maria@gmail.com',
    __ENV.LMS_LIBRARIAN_PASSWORD || 'Mariaroberta!123') };
}

function lend(librarian, isbn, readerNumber) {
  return http.post(LENDINGS, JSON.stringify({ isbn, readerNumber }),
    { headers: authHeaders(librarian), tags: { name: 'lend' } });
}

function giveBack(token, lending) {
  recordStatusClass(http.patch(`${LENDINGS}/${lending.json('lendingNumber')}`, null,
    { headers: authHeaders(token), tags: { name: 'return' } }));
}

export function prepare(data) {
  const i = exec.scenario.iterationInTest;
  // The API takes the form as multipart, which k6 only sends when there is a file or the body is built by hand
  const fields = { username: username(i), password: __ENV.PASSWORD, fullName: 'Leitor Sintetico',
    birthDate: '2000-01-01', phoneNumber: '912345678', gdpr: 'true' };
  const body = Object.keys(fields).map((name) => `--form\r\nContent-Disposition: form-data; name="${name}"\r\n\r\n${
    fields[name]}\r\n`).join('') + '--form--\r\n';
  let registered;
  // 503 while the accounts service is busy: this is only the preparation, nothing here is measured
  for (let attempt = 0; attempt < 10; attempt++) {
    registered = http.post(`${BASE}/api/readers`, body,
      { headers: { 'Content-Type': 'multipart/form-data; boundary=form' }, tags: { name: 'register' } });
    if (registered.status !== 503) { break; }
    sleep(1);
  }
  if (registered.status !== 201) { throw new Error(`register: HTTP ${registered.status} ${registered.body}`); }
  if (!hasHistory(i)) { return; }
  const reader = registered.json('readerNumber');
  let lending;
  // 404 until the event of the registration reaches lms-lendings
  for (let attempt = 0; attempt < 40; attempt++) {
    lending = lend(data.librarian, favourite(i).isbn, reader);
    if (lending.status !== 404) { break; }
    sleep(0.25);
  }
  if (lending.status !== 201) { throw new Error(`first lending: HTTP ${lending.status} ${lending.body}`); }
  giveBack(loginJwt(BASE, username(i), __ENV.PASSWORD), lending);
}

export function use(data) {
  const i = exec.scenario.iterationInTest;
  const token = loginJwt(BASE, username(i), __ENV.PASSWORD);
  const reader = http.get(`${BASE}/api/readers`, { headers: authHeaders(token), tags: { name: 'me' } })
    .json('readerNumber');
  const ms = [];
  let items = [];
  for (let view = 0; view < 3; view++) {
    const answer = http.get(`${LENDINGS}/recommendations`,
      { headers: authHeaders(token), tags: { name: 'recommendations' } });
    recordStatusClass(answer);
    if (answer.status !== 200) { throw new Error(`recommendations: HTTP ${answer.status}`); }
    ms.push(Math.round(answer.timings.duration * 100) / 100);
    items = answer.json('items');
    sleep(0.2);
  }
  const liked = hasHistory(i) ? favourite(i).genre : null;
  const matching = items.filter((book) => book.genre === liked);
  let chosen = null;
  if (Math.random() < (matching.length ? P_LIKED : P_OTHER)) {
    chosen = pick(matching.length ? matching : items);
  } else if (Math.random() < P_ELSEWHERE) {
    chosen = pick(BOOKS.filter((book) => !items.some((shown) => shown.isbn === book.isbn)));
  }
  let status = null;
  if (chosen) {
    const lending = lend(data.librarian, chosen.isbn, reader);
    recordStatusClass(lending);
    status = lending.status;
    if (status === 201) { giveBack(token, lending); }
  }
  console.log(JSON.stringify({ i, reader, history: hasHistory(i), liked, shown: items.map((book) => book.isbn),
    liked_shown: matching.length, borrowed: chosen && chosen.isbn, status, ms }));
}
