/**
 * Módulo k6 partilhado pelas campanhas do Projeto 2 (ISSUE-18 / #47).
 *
 * Garante:
 *  - Exportação obrigatória de `p(99)` em `--summary-export` (`SUMMARY_TREND_STATS`);
 *  - Discriminação de respostas HTTP por classe (`2xx`, `4xx`, `5xx`, transporte `status=0`)
 *    para cálculo rigoroso de disponibilidade (M3/M4) em `summarize-run.py`;
 *  - Contagem à parte dos `4xx` inesperados (ex.: `404`/`405` do gateway sem réplicas), para a disponibilidade útil (M4u);
 *  - Exclusão dos pedidos do `setup()` (login) das métricas de medição (`measurementOptions`);
 *  - Dataset de bootstrap comum entre o monólito Projeto_1 e os microserviços Projeto_2;
 *  - Helper de autenticação JWT reutilizável no `setup()` do k6.
 */
import http from 'k6/http';
import { Counter } from 'k6/metrics';

export const SUMMARY_TREND_STATS = ['avg', 'min', 'med', 'max', 'p(90)', 'p(95)', 'p(99)'];

// O k6 só exporta uma submétrica se houver um threshold sobre ela. Estes são sempre verdadeiros.
const MEASURE_SUBMETRICS = {
  'http_reqs{phase:measure}': ['count>=0'],
  'http_req_duration{phase:measure}': ['max>=0'],
  'http_req_failed{phase:measure}': ['rate>=0'],
};

/**
 * Constrói as `options` do k6 marcando os cenários com `phase:measure`. O `summarize-run.py` usa só esses pedidos,
 * porque o `http_reqs` global inclui o login feito no `setup()`, que distorce a contagem e a latência máxima.
 *
 * @param {Record<string, object>} scenarios Cenários k6
 * @param {Record<string, string[]>} [thresholds] Ex.: { 'http_req_duration{phase:measure}': ['p(95)<300'] }
 */
export function measurementOptions(scenarios, thresholds = {}) {
  const tagged = {};
  for (const name of Object.keys(scenarios)) {
    const scenario = scenarios[name];
    tagged[name] = Object.assign({}, scenario, {
      tags: Object.assign({}, scenario.tags, { phase: 'measure' }),
    });
  }
  return {
    summaryTrendStats: SUMMARY_TREND_STATS,
    scenarios: tagged,
    thresholds: Object.assign({}, MEASURE_SUBMETRICS, thresholds),
  };
}

// Conjunto base de 10 ISBNs presentes no perfil `bootstrap` de Projeto_1 e lms-books
export const BOOTSTRAP_ISBNS = [
  '9789720706386',
  '9789723716160',
  '9789895612864',
  '9782722203402',
  '9789722328296',
  '9789895702756',
  '9789897776090',
  '9789896379636',
  '9789896378905',
  '9789896375225',
];

export const httpStatus2xx = new Counter('http_status_2xx');
export const httpStatus4xx = new Counter('http_status_4xx');
export const httpStatus5xx = new Counter('http_status_5xx');
export const httpStatusTransport = new Counter('http_status_transport');
export const httpStatusUnexpected4xx = new Counter('http_status_unexpected_4xx');

/**
 * Classifica o código HTTP devolvido por uma resposta k6 nos contadores canónicos do protocolo.
 *
 * O tráfego das campanhas só pede recursos que existem, com credenciais válidas. Por isso qualquer `4xx` conta como
 * resposta errada (M4u), exceto os códigos que o cenário declara como esperados.
 * @param {import('k6/http').RefinedResponse} res
 * @param {number[]} [expected4xx] Ex.: [404] numa funcionalidade ainda escondida para aquele utilizador
 */
export function recordStatusClass(res, expected4xx = []) {
  const status = res && typeof res.status === 'number' ? res.status : 0;
  // Soma 0 quando não há erro: o k6 só exporta contadores usados, e "0 inesperados" tem de se distinguir de "não medido"
  httpStatusUnexpected4xx.add(status >= 400 && status < 500 && !expected4xx.includes(status) ? 1 : 0);
  if (status === 0) {
    httpStatusTransport.add(1);
  } else if (status >= 200 && status < 300) {
    httpStatus2xx.add(1);
  } else if (status >= 400 && status < 500) {
    httpStatus4xx.add(1);
  } else if (status >= 500) {
    httpStatus5xx.add(1);
  }
}

/**
 * Seleciona um ISBN de bootstrap de forma determinística a partir de um índice inteiro.
 * @param {number} index
 * @returns {string}
 */
export function pickBootstrapIsbn(index) {
  const safeIdx = Math.abs(Math.trunc(index)) % BOOTSTRAP_ISBNS.length;
  return BOOTSTRAP_ISBNS[safeIdx];
}

/**
 * Efetua login em `/api/public/login` e devolve o token JWT (cabeçalho `Authorization`).
 * As credenciais devem ser passadas por variáveis de ambiente (`LMS_USERNAME` / `LMS_PASSWORD`)
 * ou parâmetros explícitos, nunca hardcoded em resultados.
 *
 * @param {string} authBaseUrl Ex.: http://localhost:8084 ou http://localhost:8080 (P1)
 * @param {string} username
 * @param {string} password
 * @returns {string} Token Bearer sem prefixo "Bearer "
 */
export function loginJwt(authBaseUrl, username, password) {
  const url = `${authBaseUrl.replace(/\/+$/, '')}/api/public/login`;
  const payload = JSON.stringify({ username, password });
  const res = http.post(url, payload, {
    headers: { 'Content-Type': 'application/json' },
    tags: { operation: 'login', phase: 'setup' },
  });

  if (res.status !== 200) {
    throw new Error(`Falha de autenticação em ${url}: HTTP ${res.status}`);
  }

  const rawHeader = res.headers['Authorization'] || res.headers['authorization'] || '';
  const token = rawHeader.replace(/^Bearer\s+/i, '').trim();
  if (!token) {
    throw new Error(`Resposta de login em ${url} sem cabeçalho Authorization.`);
  }
  return token;
}

/**
 * Constrói os cabeçalhos HTTP autenticados padrão.
 * @param {string} token
 * @param {Record<string, string>} [extra]
 * @returns {Record<string, string>}
 */
export function authHeaders(token, extra = {}) {
  return Object.assign(
    {
      Authorization: `Bearer ${token}`,
      'Content-Type': 'application/json',
    },
    extra
  );
}
