/**
 * Continuous traffic on lms-lendings through the gateway (ISSUE-21 / #50, C-REL-TEAM). Constant arrival rate, two
 * scenarios:
 *   reads   8/s   5 GET /avgDuration (the gateway may repeat them on the other replica) : 3 POST /search (never repeated)
 *   lend    1/s   POST /api/lendings by a librarian, then PATCH by the reader who returns it: 2 writes, never repeated
 * Each reader ends with no active lending, so the traffic can run for as long as needed.
 *
 * Env: BASE_URL, DURATION (30m: the campaign stops it), LMS_LIBRARIAN_USER/PASSWORD (bootstrap users by default).
 */
import http from 'k6/http';
import exec from 'k6/execution';
import { measurementOptions, pickBootstrapIsbn, loginJwt, authHeaders, recordStatusClass } from '../common/k6-helpers.js';

const BASE = (__ENV.BASE_URL || 'http://gateway').replace(/\/+$/, '');
const LENDINGS = `${BASE}/api/lendings`;
const DURATION = __ENV.DURATION || '30m';
const TIMEOUT = '10s';
const READERS = [['manuel@gmail.com', 'Manuelino123!'], ['joao@gmail.com', 'Joaoratao!123'],
  ['pedro@gmail.com', 'Pedrodascenas!123']];

export const options = measurementOptions({
  reads: { executor: 'constant-arrival-rate', exec: 'reads', rate: 8, timeUnit: '1s', duration: DURATION,
    preAllocatedVUs: 16, maxVUs: 100, gracefulStop: '5s' },
  lend: { executor: 'constant-arrival-rate', exec: 'lend', rate: 1, timeUnit: '1s', duration: DURATION,
    preAllocatedVUs: 3, maxVUs: 12, gracefulStop: '5s' },
});

export function setup() {
  const librarian = loginJwt(BASE, __ENV.LMS_LIBRARIAN_USER || 'maria@gmail.com',
    __ENV.LMS_LIBRARIAN_PASSWORD || 'Mariaroberta!123');
  const readers = READERS.map(([user, password]) => {
    const token = loginJwt(BASE, user, password);
    const own = http.get(`${BASE}/api/readers`, { headers: authHeaders(token), tags: { phase: 'setup' } });
    if (own.status !== 200) { throw new Error(`Reader of ${user} not found: HTTP ${own.status}`); }
    return { number: own.json('readerNumber'), token };
  });
  return { librarian, readers };
}

export function reads(data) {
  const i = exec.scenario.iterationInTest;
  const res = i % 8 < 5
    ? http.get(`${LENDINGS}/avgDuration`,
      { headers: authHeaders(data.librarian), timeout: TIMEOUT, tags: { name: 'average' } })
    : http.post(`${LENDINGS}/search`, JSON.stringify({ page: { number: 1, limit: 5 }, query: { returned: false } }),
      { headers: authHeaders(data.librarian), timeout: TIMEOUT, tags: { name: 'search' } });
  recordStatusClass(res);
}

export function lend(data) {
  const i = exec.scenario.iterationInTest;
  const reader = data.readers[i % data.readers.length];
  const created = http.post(LENDINGS, JSON.stringify({ isbn: pickBootstrapIsbn(i), readerNumber: reader.number }),
    { headers: authHeaders(data.librarian), timeout: TIMEOUT, tags: { name: 'lend' } });
  recordStatusClass(created);
  if (created.status !== 201) { return; }
  recordStatusClass(http.patch(`${LENDINGS}/${created.json('lendingNumber')}`, null,
    { headers: authHeaders(reader.token), timeout: TIMEOUT, tags: { name: 'return' } }));
}
