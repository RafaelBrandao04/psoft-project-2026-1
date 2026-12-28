# ODSOFT — Documentação de Entrega e Operação do Projeto 2

## 1. Enquadramento

### 1.1 Contexto, problema e objetivo ([enunciado](../enunciado/ODSOFT%202026-2027%20Project%202%20for%20Students.pdf))
O LMS passa a ser distribuído, a partir de dois microserviços fornecidos (`lms-books`, `lms-authnusers`). Cada serviço evolui sozinho, no código e no *deployment*, o que traz riscos de interfaces incompatíveis e de *releases* acopladas. A entrega tem de ser verificada em desenvolvimento, *staging* e produção, incluindo atualizações e recuperação de falhas de *health check*. É preciso também evidência de como as mudanças afetam desempenho, disponibilidade e uso de recursos. Não é pedida reengenharia arquitetural.

**Objetivo:** *suportar o deployment e a release independentes de cada aplicação.*

### 1.2 Requisitos
| # | Requisito não funcional |
|---|---|
| NFR1 | +25% de desempenho com procura alta (> `Y` pedidos/período) |
| NFR2 | Uso parcimonioso de *hardware*; os picos são raros |
| NFR3 | Cada aplicação mantém ou melhora a capacidade de *deploy* e *release*, sem *downtime* |
| NFR4 | *Deployment* independente de cada aplicação |
| NFR5 | Ambientes de desenvolvimento, *staging* e produção |
| NFR6 | *Rollback* automático em produção quando a política de *health check* falha |
| NFR7 | Avaliar a continuidade do serviço durante uma atualização e durante falhas parciais controladas |

**Funcionais:**
- Cada serviço corre pelo menos com duas instâncias em produção e duas em *staging*.
- Um dos serviços exige notificação e aprovação manual antes da promoção.

O enunciado chama "A" ao serviço com aprovação; a grelha chama "A" ao automático (3.1) e "B" ao aprovado (3.2). O grupo segue a grelha: `lms-books` é o A (automático) e `lms-authnusers` o B (email + aprovação).

### 1.3 Evidências que ODSOFT entrega ([`C1`](../enunciado/C1%20Objectives%20and%20responsibilities.pdf))
- Pipelines e configuração de infraestrutura versionados.
- Verificação de contratos do consumidor e do fornecedor, integrada na CI/CD.
- O protocolo de medição, definido e justificado **antes** das campanhas.
- As definições das campanhas automatizadas, os resultados brutos, os resumos e a interpretação operacional.

## 2. Mapa da documentação e dos artefactos

```text
Projeto_2/
├── ci/service-pipeline.groovy          Passos partilhados dos pipelines (carregado por cada Jenkinsfile)
├── services/<serviço>/Jenkinsfile      Pipeline de CI por serviço (lms-books, lms-authnusers, lms-readers)
├── services/<serviço>/pom.xml          Testes, cobertura, mutação e análise estática (limiares como propriedades)
├── infra/                              Compose/Swarm, Traefik, scripts de rollout, init das BD, dev-up.sh
├── infra/rollout/canary/               Canary do lms-books: stack Swarm, canary.sh, validação, job Jenkins
├── infra/release/beta/                 Release beta do lms-books: audiências, critérios, beta.sh, job Jenkins
├── campaigns/                          Scripts comuns de recolha e sumarização; tráfego e resultados das campanhas
└── docs/ODSOFT/
    ├── odsoft-documentation.md         ÍNDICE MESTRE (este documento)
    ├── system-fixes/system-fixes.md    Correções aos serviços fornecidos e ao ambiente para a base funcionar
    ├── pipelines/ci-pipelines.md       Critério 1 (1.1, 1.2, 1.3, 1.5) e 2.2: CI, gates, falhas controladas, registo
    ├── pipelines/cdc-contracts.md      Critério 1.4 (e ARQSOFT 2.3): CDC / Pact Broker, falhas breaking, can-i-deploy e análise crítica
    ├── rollout-release/canary-rollout.md   3.8 (canary, Rafael) e 4.2: rollout, revogação automática, resultados
    ├── rollout-release/beta-release.md     4.4 (beta, Rafael): audiências, inclusão/exclusão, critérios de progressão
    ├── measurement/measurement-protocol.md   Protocolo de medição repetível (C1) e cenários de avaliação
    └── measurement/availability-campaign.md  NFR6 e NFR7 (Rafael): atualização, falhas parciais, rollback, resultados e análise
```

As estratégias de rollout e *release* (critérios 3.8 e 4) ficam em `rollout-release/`; as restantes pastas dos critérios 2.1 e 3 são criadas com as respetivas issues.

## 3. Síntese por critério da grelha

| Critério (peso global) | Subcritério | Responsável (issue) | Documento | Estado |
|---|---|---|---|---|
| **1. Integração contínua** (10%) | 1.1 Análise estática | Rafael (`#42`) | [ci-pipelines](pipelines/ci-pipelines.md) | 🟢 Falha controlada: `lms-books-ci` #15 |
| | 1.2 Testes unitários | Rafael (`#42`) | [ci-pipelines](pipelines/ci-pipelines.md) | 🟢 Falha controlada: `lms-books-ci` #13 |
| | 1.3 Testes de mutação | Rafael (`#42`) | [ci-pipelines](pipelines/ci-pipelines.md) | 🟢 Falha controlada: `lms-books-ci` #14 |
| | 1.4 CDC e verificação do fornecedor | Todos (`#41`, coord. Daniel); integração no pipeline: Rafael | [cdc-contracts](pipelines/cdc-contracts.md), [ci-pipelines](pipelines/ci-pipelines.md#contratos-pact-broker) | 🟡 4 serviços no Broker + 2 falhas *breaking* + análise crítica; faltam RF2 (`#38`), a verificação dos *pacts* do `lms-lendings` por `lms-books` e `lms-readers` no Jenkins, e o gate CD (`#44`) |
| | 1.5 Imagem versionada | Rafael (`#42`) | [ci-pipelines](pipelines/ci-pipelines.md) | 🟢 |
| **2. Aprovisionamento** (20%) | 2.1 Ambiente como código | Gonçalo (`#43`) | — | 🔴 Base local: `infra/` e `dev-up.sh` |
| | 2.2 Registo de contentores | Rafael (`#42`) | [ci-pipelines](pipelines/ci-pipelines.md) | 🟢 |
| **3. Rollout / deployment** (45%) | 3.1 Serviço A automático em produção | Rafael (`#44`) | — | 🔴 |
| | 3.2 Serviço B com notificação e aprovação | Rafael (`#44`) | — | 🔴 |
| | 3.3 Servidor Docker remoto | Gonçalo (`#45`) | — | 🔴 |
| | 3.4 Carga em *staging* | Daniel (`#54`) | [measurement-protocol](measurement/measurement-protocol.md) | 🟡 Protocolo; campanhas por correr |
| | 3.5 Escala por scripts | Daniel (`#57`) | — | 🔴 |
| | 3.6 *Smoke tests* em dev e *staging* | Daniel (`#46`) | — | 🔴 |
| | 3.7 *Health checks* e *rollback* em produção | Gonçalo (`#45`) | — | 🔴 |
| | 3.8 Rollout por estudante | Daniel *blue/green* (`#48`), Rafael *canary* (`#49`), Gonçalo *rolling* (`#50`) | [canary-rollout](rollout-release/canary-rollout.md) (Rafael) | 🟡 Canary feito em Swarm local; *blue/green* e *rolling* por fazer |
| **4. Exposição / release** (45%) | 4.1 Exposição gradual sem interrupção | Daniel (`#52`) | — | 🔴 |
| | 4.2 Revogação automática | Rafael (`#49`) | [canary-rollout](rollout-release/canary-rollout.md) | 🟢 Falha induzida revogada automaticamente, localmente e no Jenkins (`lms-books-canary` #3, `UNSTABLE`); falta nos ambientes da `#43` |
| | 4.3 *Dark launch* e *kill switch* | Gonçalo (`#50`) | — | 🔴 |
| | 4.4 *Release* por estudante | Daniel gradual (`#52`), Rafael beta (`#51`), Gonçalo A/B (`#53`) | [beta-release](rollout-release/beta-release.md) (Rafael) | 🟡 Beta feita em Swarm local e no Jenkins (`lms-books-beta` #4 e #5), com inclusão e exclusão verificadas e progressão, retenção e redução automáticas; gradual e A/B por fazer |

Transversais: cenários de avaliação com o PO (`#31`, 🔴), protocolo de medição (`#47`, 🟡) e estabilização da base (`#30`, 🟢, [system-fixes](system-fixes/system-fixes.md)).

## 4. Rastreabilidade dos requisitos

| Requisito | Mecanismo | Evidência | Estado |
|---|---|---|---|
| NFR4 deployment independente | Um pipeline por serviço, filtrado pela pasta, com imagem própria no GHCR; `can-i-deploy` como *gate* | [ci-pipelines](pipelines/ci-pipelines.md); contratos (`#41`) | 🟡 |
| NFR5 dev / *staging* / prod | Stacks por ambiente com ≥2 réplicas | `#43` | 🔴 |
| NFR6 *rollback* automático | *Health checks* + política de *rollback* do Swarm | [availability-campaign](measurement/availability-campaign.md#32-atualização-e-rollback); produção: `#45` | 🟡 Medido em Swarm local: *rollback* automático sem pedidos falhados; falta no ambiente de produção |
| NFR3 sem *downtime* | Estratégias de rollout (3.8) e exposição gradual (4.1) | `#48`–`#52`; [canary-rollout](rollout-release/canary-rollout.md#3-resultados) | 🟡 Canary: 0 `5xx` e disponibilidade 100 % nas 5 execuções medidas; restantes estratégias por fazer |
| NFR1 desempenho | Campanhas de carga em *staging* + escala por scripts | `#54`, `#57`, [protocolo](measurement/measurement-protocol.md) | 🟡 |
| NFR2 *hardware* | Campanha de elasticidade (subida e descida da procura) | `#55` | 🔴 |
| NFR7 continuidade | Campanha de falha, atualização e recuperação | [availability-campaign](measurement/availability-campaign.md) (`#56`), [protocolo](measurement/measurement-protocol.md) | 🟢 9 cenários com 2 repetições em Swarm local; a repetir com o protocolo congelado |
| FR ≥2 instâncias | Réplicas nos stacks de *staging* e produção | `#43` | 🔴 |
| FR aprovação | Email ao autor do *trigger* com link para *staging* + `input` com *timeout* | `#44` | 🔴 |

## 5. Pendentes imediatos

- **1.4:** acrescentar contratos RF2 em `lms-readers` (`#38`), verificar no Jenkins os do `lms-lendings` e ligar `can-i-deploy` nos pipelines CD (`#44`).
- **2.1:** ambientes como código (`#43`), de que dependem a promoção (`#44`), o servidor remoto (`#45`) e as campanhas.
