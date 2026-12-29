/**
 * Continuous user traffic through the Traefik gateway during a Blue/Green rollout of lms-authnusers
 * (ISSUE-19 / #48, ODSOFT 3.8 + complementary 4.1, campaign C-ROLLOUT-REL of measurement-protocol.md).
 *
 * Open-loop constant-arrival-rate (no coordinated omission), tagged with `phase:measure` via k6-helpers.js.
 * Operation mix (deterministic rotation per iteration):
 *   80 % GET /api/users/me       (verifies JWT validation, PostgreSQL read, feature-flag path and X-Served-By slot)
 *   20 % POST /api/public/login  (verifies stateless authentication continuity across the Blue/Green cutover)
 *
 * Env: BASE_URL (default http://localhost:8130), RATE (default 10 req/s), DURATION (default 20m; stopped by
 *      run-blue-green.sh after POST_SECONDS), LMS_READER_USER/PASSWORD, LMS_LIBRARIAN_USER/PASSWORD.
 */
import http from 'k6/http';
import { check } from 'k6';
import exec from 'k6/execution';
import { Counter } from 'k6/metrics';
import {
  authHeaders,
  loginJwt,
  measurementOptions,
  recordStatusClass,
} from '../../common/k6-helpers.js';

const BASE = (__ENV.BASE_URL || 'http://localhost:8130').replace(/\/+$/, '');
const RATE = parseInt(__ENV.RATE || '10', 10);
const READER_USER = __ENV.LMS_READER_USER || 'manuel@gmail.com';
const READER_PASS = __ENV.LMS_READER_PASSWORD || 'Manuelino123!';
const LIB_USER = __ENV.LMS_LIBRARIAN_USER || 'maria@gmail.com';
const LIB_PASS = __ENV.LMS_LIBRARIAN_PASSWORD || 'Mariaroberta!123';

const slotBlueRequests = new Counter('slot_blue_requests');
const slotGreenRequests = new Counter('slot_green_requests');
const slotOtherRequests = new Counter('slot_other_requests');

export const options = measurementOptions({
  users: {
    executor: 'constant-arrival-rate',
    rate: RATE,
    timeUnit: '1s',
    duration: __ENV.DURATION || '20m',
    preAllocatedVUs: Math.max(10, 2 * RATE),
    maxVUs: Math.max(40, 10 * RATE),
  },
});

export function setup() {
  return {
    readerToken: loginJwt(BASE, READER_USER, READER_PASS),
    librarianToken: loginJwt(BASE, LIB_USER, LIB_PASS),
  };
}

export default function (data) {
  const i = exec.scenario.iterationInTest;
  const mod = i % 5;
  let res;

  if (mod < 4) {
    const token = mod % 2 === 0 ? data.readerToken : data.librarianToken;
    res = http.get(`${BASE}/api/users/me`, {
      headers: authHeaders(token),
      tags: { operation: 'own_account_read' },
    });
    recordStatusClass(res);

    const servedBy = String(res.headers['X-Served-By'] || res.headers['x-served-by'] || '');
    if (servedBy.includes('-blue-')) {
      slotBlueRequests.add(1);
    } else if (servedBy.includes('-green-')) {
      slotGreenRequests.add(1);
    } else {
      slotOtherRequests.add(1);
    }

    check(res, {
      'status 200': (r) => r.status === 200,
      'X-Served-By identifies slot': () => servedBy.includes('-blue-') || servedBy.includes('-green-'),
    });
  } else {
    const payload = JSON.stringify({ username: READER_USER, password: READER_PASS });
    res = http.post(`${BASE}/api/public/login`, payload, {
      headers: { 'Content-Type': 'application/json' },
      tags: { operation: 'public_login' },
    });
    recordStatusClass(res);
    check(res, {
      'login status 200': (r) => r.status === 200,
      'login returned Authorization': (r) => Boolean(r.headers['Authorization'] || r.headers['authorization']),
    });
  }
}
