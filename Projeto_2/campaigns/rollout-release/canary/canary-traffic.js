/**
 * Continuous user traffic through the gateway during a canary rollout of lms-books (ISSUE-20 / #49, C-REL-TEAM).
 * Constant arrival rate (open model, no coordinated omission), with the operation mix of the measurement protocol
 * (section 4.2), chosen in a fixed rotation so two runs send the same requests:
 *   50 % GET /api/books/{isbn} · 25 % POST /api/books/search · 15 % GET /api/authors?name= · 10 % POST copies of
 *   the probe book (writes on the command side, never on the bootstrap dataset).
 *
 * Env: BASE_URL, RATE (req/s, 10), DURATION (30m; run-canary.sh stops it when the rollout ends), PROBE_ISBN,
 *      LMS_READER_USER/PASSWORD, LMS_LIBRARIAN_USER/PASSWORD (test users of the bootstrap profile by default).
 */
import http from 'k6/http';
import { check } from 'k6';
import exec from 'k6/execution';
import { measurementOptions, pickBootstrapIsbn, loginJwt, authHeaders, recordStatusClass } from '../../common/k6-helpers.js';

const BASE = (__ENV.BASE_URL || 'http://host.docker.internal:8100').replace(/\/+$/, '');
const RATE = parseInt(__ENV.RATE || '10', 10);
const PROBE_ISBN = __ENV.PROBE_ISBN || '9780306406157';
const TITLES = ['O', 'A', 'Os', 'C'];
const AUTHORS = ['Manuel', 'J R R', 'Antoine', 'Freida'];

export const options = measurementOptions({
  users: {
    executor: 'constant-arrival-rate',
    rate: RATE,
    timeUnit: '1s',
    duration: __ENV.DURATION || '30m',
    preAllocatedVUs: 2 * RATE,
    maxVUs: 10 * RATE,
  },
});

export function setup() {
  return {
    reader: loginJwt(BASE, __ENV.LMS_READER_USER || 'manuel@gmail.com', __ENV.LMS_READER_PASSWORD || 'Manuelino123!'),
    librarian: loginJwt(BASE, __ENV.LMS_LIBRARIAN_USER || 'maria@gmail.com',
      __ENV.LMS_LIBRARIAN_PASSWORD || 'Mariaroberta!123'),
  };
}

export default function (data) {
  const i = exec.scenario.iterationInTest;
  const slot = i % 20;
  let res;
  if (slot < 10) {
    res = http.get(`${BASE}/api/books/${pickBootstrapIsbn(i)}`,
      { headers: authHeaders(data.reader), tags: { operation: 'book_by_isbn' } });
  } else if (slot < 15) {
    const body = JSON.stringify({ page: { number: 1, limit: 5 }, query: { title: TITLES[i % TITLES.length] } });
    res = http.post(`${BASE}/api/books/search`, body, { headers: authHeaders(data.reader), tags: { operation: 'search' } });
  } else if (slot < 18) {
    res = http.get(`${BASE}/api/authors?name=${encodeURIComponent(AUTHORS[i % AUTHORS.length])}`,
      { headers: authHeaders(data.reader), tags: { operation: 'authors_by_name' } });
  } else {
    res = http.post(`${BASE}/api/books/${PROBE_ISBN}/copies`, null,
      { headers: authHeaders(data.librarian), tags: { operation: 'add_copy' } });
  }
  recordStatusClass(res);
  check(res, { 'status 2xx': (r) => r.status >= 200 && r.status < 300 });
}
