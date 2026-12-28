/**
 * Continuous traffic k6 script for Gradual Release (C-ROLLOUT-REL — ISSUE-23 / #52, ODSOFT 4.1 & 4.4).
 *
 * Uses open-loop `constant-arrival-rate` tagged with `phase:measure` via `campaigns/common/k6-helpers.js`.
 * Cohort login happens inside `setup()` (outside `phase:measure`).
 *
 * Required / optional environment variables:
 *   BASE_URL          Gateway base URL (default: http://localhost:8000)
 *   FLAG_KEY          Feature flag key (default: enhanced-account-profile)
 *   RATE_RPS          Target request arrival rate (default: 10)
 *   DURATION          Measurement duration (default: 150s)
 *   COHORT_SIZE       Number of cohort users rotated by k6 (default: 20)
 *   COHORT_PREFIX     Cohort email prefix (default: gradual-user)
 *   COHORT_DOMAIN     Cohort email domain (default: lms.test)
 *   LMS_COHORT_PASSWORD  Password for cohort accounts
 *   MAX_P95_MS        Latency threshold in ms (default: 300)
 */
import http from 'k6/http';
import { check } from 'k6';
import { Counter, Trend } from 'k6/metrics';
import {
  authHeaders,
  loginJwt,
  measurementOptions,
  recordStatusClass,
} from '../../common/k6-helpers.js';

const BASE_URL = (__ENV.BASE_URL || 'http://localhost:8000').replace(/\/+$/, '');
const FLAG_KEY = __ENV.FLAG_KEY || 'enhanced-account-profile';
const RATE_RPS = Number(__ENV.RATE_RPS || '10');
const DURATION = __ENV.DURATION || '150s';
const COHORT_SIZE = Math.max(1, Number(__ENV.COHORT_SIZE || '20'));
const COHORT_PREFIX = __ENV.COHORT_PREFIX || 'gradual-user';
const COHORT_DOMAIN = __ENV.COHORT_DOMAIN || 'lms.test';
const COHORT_PASSWORD = __ENV.LMS_COHORT_PASSWORD || 'GradualPass!123';
const MAX_P95_MS = Number(__ENV.MAX_P95_MS || '300');
const PRE_ALLOCATED_VUS = Math.max(10, Number(__ENV.PRE_ALLOCATED_VUS || Math.ceil(RATE_RPS * 2)));
const MAX_VUS = Math.max(PRE_ALLOCATED_VUS, Number(__ENV.MAX_VUS || Math.ceil(RATE_RPS * 10)));

const featureOnRequests = new Counter('feature_on_requests');
const featureOffRequests = new Counter('feature_off_requests');
const featureContractErrors = new Counter('feature_contract_errors');
const featureOnDuration = new Trend('feature_on_duration', true);
const featureOffDuration = new Trend('feature_off_duration', true);

export const options = measurementOptions(
  {
    gradual_release: {
      executor: 'constant-arrival-rate',
      rate: RATE_RPS,
      timeUnit: '1s',
      duration: DURATION,
      preAllocatedVUs: PRE_ALLOCATED_VUS,
      maxVUs: MAX_VUS,
    },
  },
  {
    'http_req_duration{phase:measure}': [`p(95)<${MAX_P95_MS}`],
    'http_status_5xx': ['count==0'],
    'http_status_transport': ['count==0'],
    'feature_contract_errors': ['count==0'],
  }
);

function pad3(n) {
  return String(n).padStart(3, '0');
}

export function setup() {
  const tokens = [];
  for (let i = 1; i <= COHORT_SIZE; i++) {
    const username = `${COHORT_PREFIX}-${pad3(i)}@${COHORT_DOMAIN}`;
    tokens.push(loginJwt(BASE_URL, username, COHORT_PASSWORD));
  }
  return { tokens };
}

export default function (data) {
  const idx = (__ITER + __VU) % data.tokens.length;
  const token = data.tokens[idx];

  const res = http.get(`${BASE_URL}/api/users/me`, {
    headers: authHeaders(token),
    tags: { operation: 'get_own_account', flag: FLAG_KEY },
  });
  recordStatusClass(res);

  if (res.status !== 200) {
    featureContractErrors.add(1);
    check(res, { 'status is 200': () => false });
    return;
  }

  const hdrFlag = res.headers['X-Feature-Flag'] || res.headers['x-feature-flag'] || '';
  const hdrEnabled = res.headers['X-Feature-Enabled'] || res.headers['x-feature-enabled'] || '';
  const isOn = hdrEnabled === 'true';

  let parsed = null;
  try {
    parsed = res.json();
  } catch (_) {
    parsed = null;
  }

  const hasSummary = Boolean(parsed && parsed.accountSummary !== undefined && parsed.accountSummary !== null);
  const expectedVersion = isOn ? 'v2' : 'v1';
  const contractOk = Boolean(
    parsed &&
      hdrFlag === FLAG_KEY &&
      parsed.profileVersion === expectedVersion &&
      hasSummary === isOn
  );

  if (!contractOk) {
    featureContractErrors.add(1);
  }

  if (isOn) {
    featureOnRequests.add(1);
    featureOnDuration.add(res.timings.duration);
  } else {
    featureOffRequests.add(1);
    featureOffDuration.add(res.timings.duration);
  }

  check(res, {
    'status is 200': (r) => r.status === 200,
    'feature flag header matches': () => hdrFlag === FLAG_KEY,
    'v1/v2 contract consistent': () => contractOk,
  });
}
