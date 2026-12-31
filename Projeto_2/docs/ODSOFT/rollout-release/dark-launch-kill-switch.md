# *Dark launch* e *kill switch* do `lms-lendings`

**Autor:** Gonçalo Neto · **Issue:** [`#50`](https://github.com/RafaelBrandao04/psoft-project-2026-1/issues/50) (`ISSUE-21`) · **Critério:** ODSOFT `4.3` · **Campanha:** `C-REL-TEAM` do [protocolo de medição](../measurement/measurement-protocol.md)

A funcionalidade nova é a **elegibilidade para empréstimo** (`GET /api/lendings/eligibility?readerNumber=&isbn=`): diz se um leitor pode requisitar um livro e até quando, sem criar o empréstimo. O `isbn` é opcional; sem ele, ficam de fora as políticas que dependem do género do livro. Está implantada e corre com dados reais, mas o público não a vê. Pode ser desligada em qualquer momento, sem novo *deployment*.

| Artefacto | Função |
|---|---|
| [`features/`](../../../services/lms-lendings/src/main/java/pt/psoft/g1/psoftg1/features/) | Interruptor: estado, histórico e API de gestão |
| [`lendingmanagement/eligibility/`](../../../services/lms-lendings/src/main/java/pt/psoft/g1/psoftg1/lendingmanagement/eligibility/) | A funcionalidade, a decisão de quem a vê e a execução em sombra |
| [`feature.sh`](../../../infra/release/dark-launch/feature.sh) | Consultar e mudar o estado num ambiente |
| [`campaigns/rollout-release/dark-launch/`](../../../campaigns/rollout-release/dark-launch/) | `run-dark-launch.sh` (uma execução medida) e resultados |

## 1. Mecanismo

```mermaid
stateDiagram-v2
    [*] --> Escura: deployment
    Escura --> Pública: public
    Pública --> Escura: dark
    Escura --> Desligada: kill
    Pública --> Desligada: kill
    Desligada --> Escura: on, se estava escura
    Desligada --> Pública: on, se estava pública
```

| Estado | Público | Bibliotecário com o cabeçalho de pré-visualização | Execução em sombra |
|---|---|---|---|
| Escura (inicial) | `404` | `200` | Sim |
| Pública | `200`, só para o próprio leitor | `200` | Não |
| Desligada | `404` | `404` | Não |

**Duas formas de a experimentar em produção sem a expor**
- **Rota restrita.** Só responde a quem tem o papel de bibliotecário **e** envia `X-LMS-Preview: lending-eligibility`. Os outros recebem o mesmo `404` de uma rota que não existe, e a rota não aparece no OpenAPI.
- **Sombra.** Depois de cada empréstimo real, aceite ou recusado, o código novo calcula o que teria respondido e compara. O resultado só vai para as métricas (`feature_shadow_comparisons_total`: `match`, `mismatch`, `error`, `dropped`). Corre numa *thread* própria com fila de 100: não atrasa nem falha um empréstimo e, com carga a mais, descarta comparações.

**Interruptor.** O estado está na base de dados do serviço, partilhada pelas réplicas. Cada mudança exige um motivo e fica no histórico com revisão, autor e hora.

```bash
# Em Projeto_2/infra/release/dark-launch/
./feature.sh production status
./feature.sh production kill "respostas erradas"   # desliga para todos
./feature.sh production on   "corrigido"           # volta à exposição que tinha
./feature.sh production public "aprovado"
./feature.sh production history
```

## 2. Decisões

| Decisão | Alternativa | Porquê |
|---|---|---|
| Ler o estado em cada pedido, sem *cache* | *Cache* de 0,5 a 2 s, como nas *flags* do [gradual](gradual-release.md) e do [beta](beta-release.md) | Depois de confirmado o corte, nenhum pedido novo vê a funcionalidade. Custa uma leitura por chave primária, e só nos pedidos da funcionalidade |
| Estado no `lms-lendings` | Reutilizar a API de *flags* do `lms-authnusers` | O interruptor funciona mesmo com os outros serviços parados. O preço é haver mais um modelo de *flags* no projeto |
| Ligar e expor são campos separados | Um só campo com três valores | Voltar a ligar repõe a exposição anterior; nunca a alarga por engano |
| Papel do JWT **e** cabeçalho | Só o cabeçalho | Um cabeçalho não é segredo: qualquer cliente o pode enviar. Serve só para que os bibliotecários não vejam a funcionalidade sem querer |
| Código novo ao lado do que cria empréstimos | Extrair já uma parte comum | O código em uso não muda enquanto a funcionalidade não está provada; a sombra mostra se os dois concordam |
| Usar as políticas em vigor (`LendingPolicyService`), como o empréstimo real | As da configuração, como na primeira versão | Os bibliotecários podem mudar as políticas em execução. Com as da configuração, a resposta ficava errada a partir da primeira mudança |
| `If-Match` opcional | Obrigatório | Uma emergência não deve falhar por falta de uma leitura prévia. Quem o envia recebe `409` se o estado mudou entretanto |

## 3. Resultados

### 3.1 Campanha oficial

Três execuções de 31/12/2026, com o protocolo `v1.0-frozen`, no *staging* local (Swarm, 2 réplicas do `lms-lendings`), com empréstimos e consultas reais em simultâneo. Reproduzir: `./campaigns/rollout-release/dark-launch/run-dark-launch.sh staging <n>`, cerca de 1 min.

Cada execução percorre seis estados: escura, desligada, escura, pública, desligada, escura. Em cada um, verifica o que vê cada audiência, pelo *gateway* e diretamente em cada réplica.

| Execução | Verificações | Confirmação de cada mudança | Pedidos com o estado antigo depois da confirmação | Falhas no tráfego de fundo |
|---|---:|---:|---:|---:|
| [r1](../../../campaigns/rollout-release/dark-launch/results/20261231-155914_dark-launch_r1/dark-launch.json) | 159 de 159 | 7 a 336 ms | 0 de 1855 | 0 de 484 |
| [r2](../../../campaigns/rollout-release/dark-launch/results/20261231-160014_dark-launch_r2/dark-launch.json) | 159 de 159 | 6 a 27 ms | 0 de 1975 | 0 de 475 |
| [r3](../../../campaigns/rollout-release/dark-launch/results/20261231-160113_dark-launch_r3/dark-launch.json) | 159 de 159 | 6 a 11 ms | 0 de 2197 | 0 de 475 |

- **Antes e depois do corte.** Com a funcionalidade pública e em uso, o leitor passou de `200` para `404` nas duas réplicas.
- **Sem *deployment*.** Os contentores, as horas de arranque e a versão do serviço no Swarm são os mesmos antes e depois (`replicas-before.txt`, `replicas-after.txt`).
- **Sombra.** As 6300 comparações feitas desde o último arranque das réplicas, que incluem os empréstimos da campanha de A/B do mesmo dia, concordaram com o empréstimo real, sem divergências, erros ou descartes. O *staging* não tinha políticas alteradas; esse caso só está coberto pelos testes de integração.
- **Custo da sombra.** Cada comparação demorou em média 9 ms. No ensaio tinha dado 60 ms, com as réplicas acabadas de arrancar e só 53 comparações: com mais comparações, o valor desceu para o da primeira versão. Corre fora do pedido, por isso não atrasa o empréstimo.
- **Sem sombra quando não deve.** Com a funcionalidade desligada ou pública, não houve comparações novas.
- **Resto do serviço.** As outras rotas responderam sempre como antes da mudança.

### 3.2 Ensaios preliminares

Feitos a 29 e 30/12/2026, antes do congelamento do protocolo. A r1 a r4 são da primeira versão, com as políticas da configuração; a r5 e a r6 são da versão atual, que usa as políticas em vigor.

| Execução | Verificações | Confirmação de cada mudança | Pedidos com o estado antigo depois da confirmação | Falhas no tráfego de fundo |
|---|---:|---:|---:|---:|
| [r1](../../../campaigns/rollout-release/dark-launch/results/20261229-184204_dark-launch_r1/dark-launch.json) | 159 de 159 | 15 a 395 ms | 0 de 1572 | 0 de 487 |
| [r2](../../../campaigns/rollout-release/dark-launch/results/20261229-184310_dark-launch_r2/dark-launch.json) | 159 de 159 | 10 a 59 ms | 0 de 1986 | 22 de 595 |
| [r3](../../../campaigns/rollout-release/dark-launch/results/20261229-184523_dark-launch_r3/dark-launch.json) | 159 de 159 | 8 a 100 ms | 0 de 2247 | 0 de 464 |
| [r4](../../../campaigns/rollout-release/dark-launch/results/20261229-184621_dark-launch_r4/dark-launch.json) | 159 de 159 | 7 a 66 ms | 0 de 2585 | 0 de 459 |
| [r5](../../../campaigns/rollout-release/dark-launch/results/20261230-131006_dark-launch_r5/dark-launch.json) | 159 de 159 | 9 a 315 ms | 0 de 871 | 0 de 487 |
| [r6](../../../campaigns/rollout-release/dark-launch/results/20261230-131113_dark-launch_r6/dark-launch.json) | 159 de 159 | 13 a 71 ms | 0 de 1300 | 0 de 465 |

**A execução 2 foi perturbada.** O Docker da máquina parou cerca de 7 s: as quatro bases de dados, independentes entre si, falharam o *health check* no mesmo intervalo. Uma réplica do `lms-lendings` demorou mais 12 s a recuperar, sem causa confirmada, e 22 pedidos de fundo expiraram. As verificações passaram na mesma. Os dados foram mantidos e fizeram-se mais duas execuções, que não repetiram o problema.

## 4. Riscos e compromissos

| Risco | Controlo | O que fica por resolver |
|---|---|---|
| Exposição indevida do *endpoint* | Escondido por omissão, papel obrigatório, mesma resposta de uma rota inexistente. Verificado por réplica | Quem lê o repositório sabe que existe. Uma conta de bibliotecário comprometida vê a funcionalidade e pode torná-la pública |
| Fuga por outros canais | Fora do OpenAPI; as métricas não passam pelo *gateway* | O nome da funcionalidade aparece nas métricas, visíveis na rede interna |
| A sombra afetar os clientes | *Thread* única, fila limitada, só leituras, limite de 5 s | Partilha a base de dados e o CPU da réplica. Não serve para código com efeitos, como enviar mensagens |
| Confiar demais na sombra | Conta também erros e comparações descartadas, desde o arranque | Só compara os casos que o tráfego traz. O tráfego do ensaio não gerou nenhuma recusa: essa comparação só está coberta por testes unitários |
| O corte não funcionar quando é preciso | Ensaiado com tráfego; não depende de outros serviços | Precisa do *gateway*, da base de dados e de um *token* válido. Sem base de dados, a funcionalidade falha fechada, tal como o resto do serviço |
| Pedidos em curso | — | Um pedido que já passou a verificação termina com o estado antigo |
| *Flag* esquecida no código | Um só ponto de decisão | É preciso retirá-la (abaixo) |

**Quando retirar.** Depois de duas semanas pública sem ser desligada, sai o `@Hidden`, o interruptor da funcionalidade, a sombra e o cabeçalho. Se for abandonada, sai o pacote `eligibility/` inteiro. O histórico das mudanças fica na base de dados.

**Quando usar cada mecanismo**

| Problema | Resposta | Porquê |
|---|---|---|
| A versão nova não arranca ou bloqueia | *Rollback* automático do [Rolling Update](rolling-update.md) | O *health check* vê a falha |
| A funcionalidade responde mal, mas o serviço está saudável | *Kill switch* | O Swarm não vê respostas erradas; o corte demora menos de 1 s, contra minutos de um *deployment* |
| Falta saber se o código novo está certo | *Dark launch* | Usa dados reais sem afetar ninguém |
| Falta saber se é útil para as pessoas | [Beta](beta-release.md), [gradual](gradual-release.md) ou [A/B](ab-testing.md) | No *dark launch* não há utilizadores que a avaliem |

## 5. Limites

- Tráfego sintético, um só nó e cerca de 1 min por execução. Os tempos de corte são desta máquina.
- A sombra prova que os dois códigos concordam, não que ambos estão certos.
- Falta repetir no servidor real da [`#45`](../provisioning/remote-and-rollback.md).
