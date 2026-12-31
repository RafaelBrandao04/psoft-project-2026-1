/**
 * Continuous user traffic of the availability campaign (ISSUE-27 / #56, C-AVAIL), at constant arrival rates (open
 * model). One k6 scenario per service, so the results show which users a failure reaches and which it does not:
 *   catalog_read 8/s  books by ISBN, search and authors (lms-books query side, MongoDB)
 *   book_create  1/s  a new book with its own ISBN (lms-books command side, PostgreSQL and Outbox): every confirmed
 *                     write can be looked up afterwards, and no later event can hide a lost one
 *   readers_read 2/s  the reader's own data (lms-readers)
 *   login        1/s  lms-authnusers; the other scenarios use tokens obtained before the measurement
 *   lending     1/s  only with LENDINGS=true: a librarian lends a book and its reader returns it (lms-lendings), 2 writes
 *
 * Env: BASE_URL, DURATION (30m; run-availability.sh stops it), RUN_SEED (5 digits, start of the ISBNs of the run),
 *      LMS_READER_USER/PASSWORD, LMS_LIBRARIAN_USER/PASSWORD (test users of the bootstrap profile by default).
 */
import http from 'k6/http';
import { check } from 'k6';
import { Counter } from 'k6/metrics';
import exec from 'k6/execution';
import { measurementOptions, pickBootstrapIsbn, loginJwt, authHeaders, recordStatusClass } from '../common/k6-helpers.js';

const BASE = (__ENV.BASE_URL || 'http://host.docker.internal:8110').replace(/\/+$/, '');
const SEED = (__ENV.RUN_SEED || '00000').padStart(5, '0');
const READER = [__ENV.LMS_READER_USER || 'manuel@gmail.com', __ENV.LMS_READER_PASSWORD || 'Manuelino123!'];
const LIBRARIAN = [__ENV.LMS_LIBRARIAN_USER || 'maria@gmail.com', __ENV.LMS_LIBRARIAN_PASSWORD || 'Mariaroberta!123'];
// The lendings go round these readers, who end with nothing lent
const LENDING_READERS = [READER, ['joao@gmail.com', 'Joaoratao!123'], ['pedro@gmail.com', 'Pedrodascenas!123']];
const LENDINGS = __ENV.LENDINGS === 'true';
const TITLES = ['O', 'A', 'Os', 'C'];
const AUTHORS = ['Manuel', 'J R R', 'Antoine', 'Freida'];
// A user does not wait longer than this: a slower answer counts as a failed request
const TIMEOUT = '10s';

const unavailable = new Counter('http_503');
const unavailableRetryAfter = new Counter('http_503_retry_after');

function scenario(rate, fn) {
  return {
    executor: 'constant-arrival-rate', exec: fn, rate, timeUnit: '1s', duration: __ENV.DURATION || '30m',
    preAllocatedVUs: 5 * rate, maxVUs: 15 * rate, gracefulStop: '10s',
  };
}

export const options = measurementOptions(Object.assign({
  catalog_read: scenario(8, 'catalogRead'),
  book_create: scenario(1, 'bookCreate'),
  readers_read: scenario(2, 'readersRead'),
  login: scenario(1, 'login'),
}, LENDINGS ? { lending: scenario(1, 'lending') } : {}));

export function setup() {
  const data = { reader: loginJwt(BASE, ...READER), librarian: loginJwt(BASE, ...LIBRARIAN), readers: [] };
  if (LENDINGS) {
    data.readers = LENDING_READERS.map(([user, password]) => {
      const token = loginJwt(BASE, user, password);
      const own = http.get(`${BASE}/api/readers`, { headers: authHeaders(token), tags: { phase: 'setup' } });
      if (own.status !== 200) { throw new Error(`Reader of ${user} not found: HTTP ${own.status}`); }
      return { number: own.json('readerNumber'), token };
    });
  }
  return data;
}

function record(res) {
  recordStatusClass(res);
  if (res.status === 503) {
    unavailable.add(1);
    if (res.headers['Retry-After']) unavailableRetryAfter.add(1);
  }
  check(res, { 'status 2xx': (r) => r.status >= 200 && r.status < 300 });
}

const params = (token, operation, extra = {}) => ({
  headers: authHeaders(token), timeout: TIMEOUT, tags: Object.assign({ operation }, extra),
});

export function catalogRead(data) {
  const i = exec.scenario.iterationInTest;
  const slot = i % 18;
  if (slot < 10) {
    record(http.get(`${BASE}/api/books/${pickBootstrapIsbn(i)}`, params(data.reader, 'catalog_read')));
  } else if (slot < 15) {
    const body = JSON.stringify({ page: { number: 1, limit: 5 }, query: { title: TITLES[i % TITLES.length] } });
    record(http.post(`${BASE}/api/books/search`, body, params(data.reader, 'catalog_read')));
  } else {
    record(http.get(`${BASE}/api/authors?name=${encodeURIComponent(AUTHORS[i % AUTHORS.length])}`,
      params(data.reader, 'catalog_read')));
  }
}

function isbn13(seed, n) {
  const digits = `978${seed}${String(n).padStart(4, '0')}`;
  const sum = digits.split('').reduce((acc, d, i) => acc + Number(d) * (i % 2 ? 3 : 1), 0);
  return digits + ((10 - (sum % 10)) % 10);
}

export function bookCreate(data) {
  const n = exec.scenario.iterationInTest;
  const isbn = isbn13(SEED, n);
  const boundary = 'lmsavailability';
  const fields = { title: `Availability ${SEED} ${n}`, genre: 'Infantil', authors: '1', description: 'Availability campaign' };
  const body = Object.keys(fields)
    .map((k) => `--${boundary}\r\nContent-Disposition: form-data; name="${k}"\r\n\r\n${fields[k]}\r\n`).join('') + `--${boundary}--\r\n`;
  const p = params(data.librarian, 'book_create', { isbn });
  p.headers['Content-Type'] = `multipart/form-data; boundary=${boundary}`;
  record(http.put(`${BASE}/api/books/${isbn}`, body, p));
}

export function readersRead(data) {
  record(http.get(`${BASE}/api/readers`, params(data.reader, 'readers_read')));
}

export function login() {
  const body = JSON.stringify({ username: READER[0], password: READER[1] });
  record(http.post(`${BASE}/api/public/login`, body,
    { headers: { 'Content-Type': 'application/json' }, timeout: TIMEOUT, tags: { operation: 'login' } }));
}

export function lending(data) {
  const i = exec.scenario.iterationInTest;
  const reader = data.readers[i % data.readers.length];
  const created = http.post(`${BASE}/api/lendings`, JSON.stringify({ isbn: pickBootstrapIsbn(i), readerNumber: reader.number }),
    params(data.librarian, 'lending_write'));
  record(created);
  if (created.status !== 201) { return; }
  record(http.patch(`${BASE}/api/lendings/${created.json('lendingNumber')}`, null, params(reader.token, 'lending_write')));
}
