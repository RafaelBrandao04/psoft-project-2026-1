/**
 * User traffic of the three cohorts during the beta release of the related books (ISSUE-22 / #51, ODSOFT 4.4).
 * One constant-arrival-rate scenario per cohort (internal, beta, public), each with its own users: every request is
 * tagged with the cohort, so the client side sees, per cohort, when the feature appears (200) or stays hidden (404).
 * Users who see it answer the feedback channel for a share of the visits; the answers are synthetic (USEFUL_PROB),
 * which is what the campaign can do without real readers (see beta-release.md, limits).
 * Requests and answers follow a fixed rotation, so two runs send the same requests.
 *
 * Env: BASE_URL, DURATION (30m; run-beta.sh stops it), PASSWORD, INTERNAL_USERS / BETA_USERS / PUBLIC_USERS
 *      (space separated, the traffic users of infra/release/beta/audience.env), RPM_INTERNAL / RPM_BETA /
 *      RPM_PUBLIC (requests per minute per cohort: 120 / 180 / 180), FEEDBACK_PROB (0.3), USEFUL_PROB (0.8).
 */
import http from 'k6/http';
import { check } from 'k6';
import exec from 'k6/execution';
import { Counter, Rate } from 'k6/metrics';
import { measurementOptions, pickBootstrapIsbn, loginJwt, authHeaders, recordStatusClass } from '../../common/k6-helpers.js';

const BASE = (__ENV.BASE_URL || 'http://host.docker.internal:8100').replace(/\/+$/, '');
const PASSWORD = __ENV.PASSWORD || 'Beta-Release!2026';
const FEEDBACK_PROB = parseFloat(__ENV.FEEDBACK_PROB || '0.3');
const USEFUL_PROB = parseFloat(__ENV.USEFUL_PROB || '0.8');
const COHORTS = {
  internal: { users: __ENV.INTERNAL_USERS || 'staff.01@lms.test staff.02@lms.test', rpm: __ENV.RPM_INTERNAL || '120' },
  beta: { users: __ENV.BETA_USERS || 'beta.01@lms.test beta.02@lms.test beta.03@lms.test', rpm: __ENV.RPM_BETA || '180' },
  public: { users: __ENV.PUBLIC_USERS || 'public.01@lms.test public.02@lms.test public.03@lms.test', rpm: __ENV.RPM_PUBLIC || '180' },
};

const exposed = new Rate('related_exposed');
const feedback = new Counter('related_feedback');

function scenario(cohort) {
  const rpm = parseInt(COHORTS[cohort].rpm, 10);
  return {
    executor: 'constant-arrival-rate',
    exec: `visit_${cohort}`,
    rate: rpm,
    timeUnit: '1m',
    duration: __ENV.DURATION || '30m',
    preAllocatedVUs: Math.max(2, Math.ceil(rpm / 30)),
    maxVUs: Math.max(10, Math.ceil(rpm / 6)),
    tags: { cohort },
  };
}

const thresholds = {};
for (const cohort of Object.keys(COHORTS)) {
  // k6 only exports a submetric that has a threshold: these always hold
  thresholds[`related_exposed{cohort:${cohort}}`] = ['rate>=0'];
  thresholds[`related_feedback{cohort:${cohort}}`] = ['count>=0'];
  thresholds[`http_req_duration{operation:related,cohort:${cohort}}`] = ['max>=0'];
}

export const options = Object.assign(
  measurementOptions({ internal: scenario('internal'), beta: scenario('beta'), public: scenario('public') }, thresholds),
  { setupTimeout: '120s' });

// 404 is the answer to a user outside the audience: expected, not a failure of the request
http.setResponseCallback(http.expectedStatuses({ min: 200, max: 299 }, 404));

export function setup() {
  const tokens = {};
  for (const cohort of Object.keys(COHORTS)) {
    tokens[cohort] = COHORTS[cohort].users.split(/\s+/).filter((u) => u).map((u) => loginJwt(BASE, u, PASSWORD));
  }
  return tokens;
}

// Deterministic fraction in [0, 1) of an iteration (multiplicative hash), so the feedback is the same in every run.
// Each decision uses its own multiplier: with one multiplier and an offset the two fractions would move together.
const FEEDBACK_HASH = 2654435761;
const USEFUL_HASH = 2246822519;
function fraction(i, multiplier) {
  return (((i + 1) * multiplier) % 4294967296) / 4294967296;
}

function visit(cohort, tokens) {
  const i = exec.scenario.iterationInTest;
  const token = tokens[i % tokens.length];
  const isbn = pickBootstrapIsbn(i + Math.floor(i / tokens.length));
  const res = http.get(`${BASE}/api/books/${isbn}/related?limit=5`,
    { headers: authHeaders(token), tags: { operation: 'related', cohort } });
  recordStatusClass(res, [404]); // 404 is the expected answer while the feature is hidden from this user
  exposed.add(res.status === 200, { cohort });
  check(res, { 'shown (200) or hidden (404)': (r) => r.status === 200 || r.status === 404 });
  if (res.status === 200 && fraction(i, FEEDBACK_HASH) < FEEDBACK_PROB) {
    const body = JSON.stringify({ useful: fraction(i, USEFUL_HASH) < USEFUL_PROB });
    const answer = http.post(`${BASE}/api/books/${isbn}/related/feedback`, body,
      { headers: authHeaders(token), tags: { operation: 'feedback', cohort } });
    recordStatusClass(answer);
    if (answer.status === 204) feedback.add(1, { cohort });
  }
}

export function visit_internal(data) { visit('internal', data.internal); }
export function visit_beta(data) { visit('beta', data.beta); }
export function visit_public(data) { visit('public', data.public); }
