# ARQSOFT — System-as-is: avaliação da arquitetura atual

> Enunciado P2, 1.1: *"The current architecture must be assessed to identify bottlenecks, failure propagation, and limitations to independent deployment."*

**Ponto de partida:** o monólito do P1 ([`Projeto_1/`](../../../../Projeto_1/)) e os dois microserviços fornecidos pelos docentes ([`lms-books`](../../../services/lms-books/) e [`lms-authnusers`](../../../services/lms-authnusers/)). Este documento resume os problemas encontrados no código e remete para a análise de cada um nas iterações ADD que os tratam.

## 1. Gargalos de desempenho e escalabilidade

Detalhe e evidência: [ADD Iteração 1, secção 1.1](../system-to-be/ADD/add-iteracao-1-perf-apiled.md).

| # | Gargalo | Onde |
|---|---|---|
| B1 | Um só processo e uma só BD para todos os domínios: leituras e escritas disputam ligações e *threads* | Monólito |
| B2 | Estatísticas (top 5, médias por género) calculadas com *joins* sobre empréstimos a cada pedido | Monólito |
| B3 | Pesquisa por `LIKE '%x%'`, sem índice possível, na operação que mais pesa no *mix* de carga | Monólito |
| B4 | Chamadas síncronas às fontes bibliográficas no caminho de escrita, na mesma JVM que as leituras | Monólito |
| B5 | Fotografias em disco local: as instâncias não são intercambiáveis | Monólito e `lms-books` |
| B6 | Uma BD por instância, sincronizadas por filas temporárias: cópias divergentes, sem fonte de verdade | `lms-books` fornecido |

O *mix* de carga do [protocolo de medição](../../ODSOFT/measurement/measurement-protocol.md) tem 90% de leituras do catálogo, por isso o gargalo dominante em pico é B1–B3.

As opções do P1 que levaram a esta arquitetura estão no [SAD do P1](../../../../Projeto_1/docs/ARQSOFT/arqsoft-documentation.md), nas [arquiteturas de referência](../../../../Projeto_1/docs/ARQSOFT/system-to-be/reference-architectures.md) e nas [táticas](../../../../Projeto_1/docs/ARQSOFT/system-to-be/architectural-tactics.md).

## 2. Propagação de falhas

Detalhe e evidência: [ADD Iteração 2, secção 1.1](../system-to-be/ADD/add-iteracao-2-avail-compat.md).

| # | Problema | Onde |
|---|---|---|
| P1 | BD partilhada com relações JPA entre domínios: um *lock* ou uma queda da BD para tudo | Monólito |
| P2 | Controladores que chamam vários domínios e uma API externa no mesmo pedido | Monólito |
| P3 | Notificações por eventos em memória: um *crash* entre o *commit* e o envio perde a notificação | Monólito |
| P4 | *Dual-write* (BD + broker sem Outbox), erros engolidos e filas *auto-delete* | `lms-books` fornecido |
| P5 | Sem mensageria, Outbox nem *health checks* | `lms-authnusers` fornecido |

## 3. Limitações ao deployment independente

| # | Limitação | Evidência | Consequência |
|---|---|---|---|
| D1 | Os cinco domínios são um só artefacto com um só pipeline | [`Projeto_1/pom.xml`](../../../../Projeto_1/pom.xml), [`Projeto_1/.Jenkinsfile`](../../../../Projeto_1/.Jenkinsfile) | Qualquer alteração reimplanta tudo; não é possível escalar só o catálogo. |
| D2 | Esquema único com chaves estrangeiras entre domínios (P1) | `ReaderDetails` → `Reader`, `Genre` | Alterar um domínio obriga a migrar o esquema comum e a coordenar o deploy de todos. |
| D3 | Réplicas do `lms-books` com BD própria (B6) | `application-instance1/2.properties` | Acrescentar uma réplica é criar uma BD nova e vazia. |
| D4 | Eventos sem versão e consumidores estritos (P4) | `new ObjectMapper()` em `BookRabbitmqController` | Um produtor que acrescente um campo parte os consumidores: os deploys têm de ser coordenados. |
| D5 | Serviços fornecidos sem pipeline, com imagens inexistentes ou `:latest` e BD criadas à mão | [ODSOFT `system-fixes`](../../ODSOFT/system-fixes/system-fixes.md) | Nenhum serviço podia ser construído e implantado de forma repetível. |

## 4. Vista Arquitetural do ponto de partida (N2)

![VA_N2.png](Vista%20Arquitetural/VA_N2.png)

- **Quatro pontos de entrada, sem *gateway*:** o cliente tem de conhecer o monólito, cada instância do `lms-books` e o `lms-authnusers`.
- **`lms-books` fornecido:** duas instâncias, cada uma com a sua BD, que se tentam manter iguais através de filas *auto-delete* (B6, P4, D3).
- **`lms-authnusers` fornecido:** isolado, sem mensageria nem Outbox (P5).
- **Monólito:** o interior é o do P1, descrito nas vistas do P1: [módulos (VA N3)](../../../../Projeto_1/docs/ARQSOFT/system-to-be/Vista%20Arquitetural/VA_N3.png), [camadas (VA N4)](../../../../Projeto_1/docs/ARQSOFT/system-to-be/Vista%20Arquitetural/VA_N4.png) e [vista física (VF N2)](../../../../Projeto_1/docs/ARQSOFT/system-to-be/Vista%20Fisica/VF_N2.png).

## 5. Do system-as-is para o system-to-be

| Grupo de problemas | ASR (`C2`) | Tratado em |
|---|---|---|
| B1–B6, D1, D3 | `ASR-PERF`, `ASR-ELAST`, restrição `ASR-API-LED` | [ADD Iteração 1](../system-to-be/ADD/add-iteracao-1-perf-apiled.md) (CQRS, Polyglot Persistence, Strangler Fig) e Iteração 3 (`#34`) |
| P1–P5, D2, D4 | `ASR-AVAIL`, `ASR-COMPAT` | [ADD Iteração 2](../system-to-be/ADD/add-iteracao-2-avail-compat.md) (Database-per-Service, Outbox, Domain Events, CDC) |
| D5 | — (operação) | ODSOFT: [pipelines](../../ODSOFT/pipelines/ci-pipelines.md) e [`system-fixes`](../../ODSOFT/system-fixes/system-fixes.md) |
