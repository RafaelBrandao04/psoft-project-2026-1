/**
 * Script de carga k6 parametrizável — ISSUE-25 (#54)
 * Cobre ODSOFT 3.4 (C-LOAD-STG) e ARQSOFT 2.4 (EXP-PERF-01: P1 vs. P2 1 inst. vs. P2 >=2 réplicas).
 *
 * Mix padrão (measurement-protocol.md §4.2 — 90% leituras do catálogo, 10% auth/escritas):
 *  - Quando ENABLE_WRITES=true:
 *      - Cenário `catalog_mix` (98% da taxa RATE_RPS):
 *          50/98 (~51.0%) GET /api/books/{isbn}
 *          25/98 (~25.5%) POST /api/books/search
 *          15/98 (~15.3%) GET /api/authors?name=<prefix>
 *           8/98 (~8.2%)  POST /api/public/login
 *      - Cenário `catalog_writes` (2% da taxa RATE_RPS, single VU dedicado):
 *          PATCH /api/books/{WRITE_ISBN} (form-urlencoded + If-Match) para medir QA-PERF-02
 *          sem corridas de optimistic locking (409 Conflict).
 *  - Quando ENABLE_WRITES=false:
 *      - Apenas `catalog_mix` a 100% de RATE_RPS.
 *  - As operações saem intercaladas (MIX_STEP), sem mudar as proporções.
 *
 * Nota crítica de contrato HTTP:
 *  PUT/PATCH /api/books/{isbn} (P1 e P2 BookController) vinculam CreateBookRequest/UpdateBookRequest
 *  via parâmetros de formulário (sem @RequestBody JSON). Por isso enviamos
 *  application/x-www-form-urlencoded e NUNCA Content-Type: application/json.
 *
 * Segurança:
 *  As credenciais vêm exclusivamente de variáveis de ambiente (LMS_USERNAME / LMS_PASSWORD).
 */
import http from 'k6/http';
import { check } from 'k6';
import exec from 'k6/execution';
import { Trend } from 'k6/metrics';
import {
  BOOTSTRAP_ISBNS,
  authHeaders,
  loginJwt,
  measurementOptions,
  pickBootstrapIsbn,
  recordStatusClass,
} from '../common/k6-helpers.js';

const BASE_URL = (__ENV.BASE_URL || 'http://localhost:8300').replace(/\/+$/, '');
const AUTH_URL = (__ENV.AUTH_URL || BASE_URL).replace(/\/+$/, '');
const LMS_USERNAME = __ENV.LMS_USERNAME || '';
const LMS_PASSWORD = __ENV.LMS_PASSWORD || '';

const RATE_RPS = Math.max(1, Number(__ENV.RATE_RPS || '20'));
const DURATION = __ENV.DURATION || '120s';
// Perfil variável em patamares "segundos:req/s,..." (C-ELAST, #55). Vazio: taxa constante RATE_RPS durante DURATION.
const STAGES = (__ENV.STAGES || '')
  .split(',')
  .filter((part) => part.trim() !== '')
  .map((part) => {
    const [seconds, rps] = part.split(':').map(Number);
    if (!(seconds > 0) || !(rps > 0)) {
      throw new Error(`STAGES inválido: '${part}' (esperado segundos:req/s, ex.: 60:20,180:120,180:20)`);
    }
    return { seconds, rps };
  });
const MODE = (__ENV.MODE || 'measure').toLowerCase();
const ENABLE_WRITES = String(__ENV.ENABLE_WRITES || 'true').toLowerCase() !== 'false';
const WRITE_ISBN = __ENV.WRITE_ISBN || '9789720000019';
// Primo com 98 e com 100: percorre todos os buckets e deixa pelo menos 9 pedidos entre dois logins. Em blocos
// seguidos, os 8 logins de cada ciclo formavam fila no CPU (bcrypt) e media-se a rajada.
const MIX_STEP = 89;

const PRE_ALLOCATED_VUS = Number(__ENV.PRE_ALLOCATED_VUS || Math.max(20, Math.ceil(RATE_RPS * 2)));
const MAX_VUS = Number(__ENV.MAX_VUS || Math.max(80, Math.ceil(RATE_RPS * 6)));

const P95_THRESHOLD_MS = Number(__ENV.P95_THRESHOLD_MS || '300');
const P99_THRESHOLD_MS = Number(__ENV.P99_THRESHOLD_MS || '600');
const ERR_RATE_THRESHOLD = Number(__ENV.ERR_RATE_THRESHOLD || '0.01');
const WRITE_P95_THRESHOLD_MS = Number(__ENV.WRITE_P95_THRESHOLD_MS || '300');
const ENFORCE_THRESHOLDS =
  MODE !== 'warmup' && String(__ENV.ENFORCE_THRESHOLDS || 'false').toLowerCase() === 'true';

// Filtros determinísticos compatíveis com LIKE (P1) e prefix search MongoDB (P2)
const SEARCH_FILTERS = [
  { genre: 'Infantil' },
  { genre: 'Fantasia' },
  { genre: 'Thriller' },
  { title: 'O ' },
  { authorName: 'Manuel' },
  { authorName: 'J R R' },
];

// Prefixos de autores presentes no Bootstrapper comum a P1 e P2
const AUTHOR_PREFIXES = [
  'Manuel',
  'Antoine',
  'Alexandre',
  'Filipe',
  'Ricardo',
  'Freida',
  'J R R',
  'Gardner',
  'Lisa',
];

// Métricas de latência por operação (QA-PERF-01 / QA-PERF-02)
export const opGetBookMs = new Trend('op_get_book_ms', true);
export const opSearchBooksMs = new Trend('op_search_books_ms', true);
export const opGetAuthorMs = new Trend('op_get_author_ms', true);
export const opLoginMs = new Trend('op_login_ms', true);
export const opWriteBookMs = new Trend('op_write_book_ms', true);

/**
 * Taxa em malha aberta, constante ou em patamares. Em patamares, a mudança é instantânea (etapa de 0 s): uma rampa
 * escondia o instante em que a procura muda, a partir do qual se mede o tempo de reação (M8).
 * @param {(rps: number) => number} per10s Pedidos por 10 s deste cenário para uma taxa total
 */
function arrivalRate(per10s) {
  if (STAGES.length === 0) {
    return { executor: 'constant-arrival-rate', rate: per10s(RATE_RPS), timeUnit: '10s', duration: DURATION };
  }
  return {
    executor: 'ramping-arrival-rate',
    startRate: per10s(STAGES[0].rps),
    timeUnit: '10s',
    stages: STAGES.flatMap(({ seconds, rps }) => [
      { target: per10s(rps), duration: '0s' },
      { target: per10s(rps), duration: `${seconds}s` },
    ]),
  };
}

function buildScenarios() {
  const mixShare = ENABLE_WRITES ? 9.8 : 10;

  const scenarios = {
    catalog_mix: {
      ...arrivalRate((rps) => Math.max(1, Math.round(rps * mixShare))),
      exec: 'catalogMix',
      preAllocatedVUs: PRE_ALLOCATED_VUS,
      maxVUs: MAX_VUS,
    },
  };

  if (ENABLE_WRITES) {
    // VU único dedicado ao WRITE_ISBN para eliminar corridas 409 em If-Match.
    scenarios.catalog_writes = {
      ...arrivalRate((rps) => Math.max(1, Math.round(rps * 0.2))),
      exec: 'catalogWrite',
      preAllocatedVUs: 1,
      maxVUs: 1,
    };
  }

  return scenarios;
}

function buildThresholds() {
  if (!ENFORCE_THRESHOLDS) {
    return {};
  }
  const thresholds = {
    'http_req_duration{phase:measure}': [
      `p(95)<=${P95_THRESHOLD_MS}`,
      `p(99)<=${P99_THRESHOLD_MS}`,
    ],
    'http_req_failed{phase:measure}': [`rate<=${ERR_RATE_THRESHOLD}`],
  };
  if (ENABLE_WRITES) {
    thresholds.op_write_book_ms = [`p(95)<=${WRITE_P95_THRESHOLD_MS}`];
  }
  return thresholds;
}

export const options = measurementOptions(buildScenarios(), buildThresholds());

function stripEtag(value) {
  if (!value) {
    return '';
  }
  return String(value).replace(/^W\//i, '').replace(/^"+|"+$/g, '').trim();
}

function getHeader(headers, name) {
  if (!headers) {
    return '';
  }
  const lower = name.toLowerCase();
  for (const key of Object.keys(headers)) {
    if (key.toLowerCase() === lower) {
      return headers[key];
    }
  }
  return '';
}

function extractAuthorNumber(bodyText) {
  try {
    const parsed = JSON.parse(bodyText);
    const items = Array.isArray(parsed) ? parsed : parsed.items || [];
    if (items.length > 0 && items[0].authorNumber !== undefined && items[0].authorNumber !== null) {
      return String(items[0].authorNumber);
    }
  } catch (_) {
    // tratado pelo caller
  }
  return '';
}

function ensureWriteBook(token) {
  const getHeaders = { Authorization: `Bearer ${token}` };
  let res = http.get(`${BASE_URL}/api/books/${WRITE_ISBN}`, {
    headers: getHeaders,
    tags: { operation: 'setup_get_write_book', phase: 'setup' },
  });

  if (res.status === 200) {
    return {
      writeEtag: stripEtag(getHeader(res.headers, 'ETag')) || '0',
      writeAuthorNumber: '',
    };
  }

  if (res.status !== 404) {
    throw new Error(`Falha ao consultar WRITE_ISBN ${WRITE_ISBN} no setup: HTTP ${res.status}`);
  }

  const authorRes = http.get(`${BASE_URL}/api/authors?name=Manuel`, {
    headers: getHeaders,
    tags: { operation: 'setup_get_author', phase: 'setup' },
  });
  if (authorRes.status !== 200) {
    throw new Error(`Falha ao obter autor de bootstrap no setup: HTTP ${authorRes.status}`);
  }
  const authorNumber = extractAuthorNumber(authorRes.body);
  if (!authorNumber) {
    throw new Error('Nenhum autor de bootstrap encontrado em GET /api/authors?name=Manuel.');
  }

  // PUT /api/books/{isbn} espera form-urlencoded (sem Content-Type: application/json)
  const createPayload = {
    title: 'Load Test Probe Book',
    genre: 'Infantil',
    description: 'Livro dedicado para escrita controlada em testes de carga (ISSUE-25).',
    authors: authorNumber,
  };
  const createRes = http.put(`${BASE_URL}/api/books/${WRITE_ISBN}`, createPayload, {
    headers: { Authorization: `Bearer ${token}` },
    tags: { operation: 'setup_create_write_book', phase: 'setup' },
  });

  if (createRes.status !== 201 && createRes.status !== 200) {
    throw new Error(
      `Falha ao criar WRITE_ISBN ${WRITE_ISBN} no setup: HTTP ${createRes.status} (${String(createRes.body || '').slice(0, 200)})`
    );
  }

  return {
    writeEtag: stripEtag(getHeader(createRes.headers, 'ETag')) || '0',
    writeAuthorNumber: authorNumber,
  };
}

export function setup() {
  if (!LMS_USERNAME || !LMS_PASSWORD) {
    throw new Error('Variáveis de ambiente LMS_USERNAME e LMS_PASSWORD são obrigatórias.');
  }

  const token = loginJwt(AUTH_URL, LMS_USERNAME, LMS_PASSWORD);
  let writeEtag = '';
  let writeAuthorNumber = '';

  if (ENABLE_WRITES) {
    const info = ensureWriteBook(token);
    writeEtag = info.writeEtag;
    writeAuthorNumber = info.writeAuthorNumber;
  }

  return {
    token,
    writeEtag,
    writeAuthorNumber,
  };
}

// Estado por VU (usado exclusivamente pelo VU único do cenário `catalog_writes`)
let currentWriteEtag = null;

export function catalogMix(data) {
  const iter = exec.scenario.iterationInTest;
  const totalBuckets = ENABLE_WRITES ? 98 : 100;
  const bucket = (iter * MIX_STEP) % totalBuckets;
  const headers = authHeaders(data.token);

  if (bucket < 50) {
    const isbn = pickBootstrapIsbn(iter);
    const res = http.get(`${BASE_URL}/api/books/${isbn}`, {
      headers: { Authorization: `Bearer ${data.token}` },
      tags: { op: 'get_book', phase: 'measure' },
    });
    opGetBookMs.add(res.timings.duration);
    recordStatusClass(res);
    check(res, { 'get_book 200': (r) => r.status === 200 });
  } else if (bucket < 75) {
    const filter = SEARCH_FILTERS[iter % SEARCH_FILTERS.length];
    const payload = JSON.stringify({
      page: { number: 1, limit: 10 },
      query: filter,
    });
    const res = http.post(`${BASE_URL}/api/books/search`, payload, {
      headers,
      tags: { op: 'search_books', phase: 'measure' },
    });
    opSearchBooksMs.add(res.timings.duration);
    recordStatusClass(res);
    check(res, { 'search_books 200': (r) => r.status === 200 });
  } else if (bucket < 90) {
    const prefix = AUTHOR_PREFIXES[iter % AUTHOR_PREFIXES.length];
    const res = http.get(`${BASE_URL}/api/authors?name=${encodeURIComponent(prefix)}`, {
      headers: { Authorization: `Bearer ${data.token}` },
      tags: { op: 'get_author', phase: 'measure' },
    });
    opGetAuthorMs.add(res.timings.duration);
    recordStatusClass(res);
    check(res, { 'get_author 200': (r) => r.status === 200 });
  } else {
    const payload = JSON.stringify({
      username: LMS_USERNAME,
      password: LMS_PASSWORD,
    });
    const res = http.post(`${AUTH_URL}/api/public/login`, payload, {
      headers: { 'Content-Type': 'application/json' },
      tags: { op: 'login', phase: 'measure' },
    });
    opLoginMs.add(res.timings.duration);
    recordStatusClass(res);
    check(res, { 'login 200': (r) => r.status === 200 });
  }
}

export function catalogWrite(data) {
  if (currentWriteEtag === null) {
    currentWriteEtag = data.writeEtag || '0';
  }

  const seq = exec.scenario.iterationInTest;
  const payload = {
    description: `load-write-probe-${MODE}-${seq}-${Date.now()}`,
  };

  // PATCH /api/books/{isbn} espera form-urlencoded + If-Match (sem Content-Type: application/json)
  const res = http.patch(`${BASE_URL}/api/books/${WRITE_ISBN}`, payload, {
    headers: {
      Authorization: `Bearer ${data.token}`,
      'If-Match': currentWriteEtag,
    },
    tags: { op: 'write_book', phase: 'measure' },
  });

  opWriteBookMs.add(res.timings.duration);
  recordStatusClass(res);
  check(res, { 'write_book 200': (r) => r.status === 200 });

  if (res.status === 200) {
    const nextEtag = stripEtag(getHeader(res.headers, 'ETag'));
    if (nextEtag) {
      currentWriteEtag = nextEtag;
    }
  } else if (res.status === 409 || res.status === 412) {
    // Em caso inesperado de divergência de versão, ressincroniza ETag fora da métrica principal.
    const refresh = http.get(`${BASE_URL}/api/books/${WRITE_ISBN}`, {
      headers: { Authorization: `Bearer ${data.token}` },
      tags: { op: 'write_etag_refresh', phase: 'setup' },
    });
    if (refresh.status === 200) {
      const refreshed = stripEtag(getHeader(refresh.headers, 'ETag'));
      if (refreshed) {
        currentWriteEtag = refreshed;
      }
    }
  }
}

