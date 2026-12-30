# Servidor Docker remoto, *health checks* e *rollback* automático

**Autor:** Gonçalo Neto · **Issue:** [`#45`](https://github.com/RafaelBrandao04/psoft-project-2026-1/issues/45) (`ISSUE-16`) · **Critérios:** ODSOFT `3.3` e `3.7` · **Requisito:** NFR6

Parte dos ambientes descritos em [environments.md](environments.md).

| Artefacto | Função |
|---|---|
| [`server-setup.sh`](../../../infra/environments/server-setup.sh) | Prepara um servidor Ubuntu: Docker, utilizador `deploy`, Swarm e limite dos logs |
| [`remote.sh`](../../../infra/environments/remote.sh) | Corre qualquer comando dos ambientes contra o Docker do servidor, por SSH |
| [`stack.yml`](../../../infra/environments/stack.yml) | *Health checks* e política de atualização e *rollback* |
| [`rollback-test.sh`](../../../infra/environments/rollback-test.sh) | Lança versões com falhas diferentes, com tráfego contínuo, e mede o resultado |
| [`Jenkinsfile`](../../../infra/environments/Jenkinsfile) | `SERVER=remote` faz o mesmo a partir do Jenkins |

## 1. Deployment remoto

```bash
# No servidor, uma vez, como root (a chave pública é a do pipeline)
bash server-setup.sh pipeline.pub

# Na máquina que faz o deployment, em Projeto_2/infra/environments/
export REMOTE_HOST=<servidor> REMOTE_SSH_PORT=<porta> REMOTE_KEY=<chave privada> REMOTE_KNOWN_HOSTS=<ficheiro>
./remote.sh ./environment.sh up production
./remote.sh ./verify.sh production
```

O `remote.sh` abre uma ligação SSH com dois túneis, um para o *socket* do Docker e outro para o *gateway*, corre o comando e fecha-a. Os scripts são os mesmos do ambiente local, e nada é copiado para o servidor.

| Decisão | Alternativa | Porquê |
|---|---|---|
| Túnel SSH para o *socket* | API do Docker por TCP com TLS | Usa a porta SSH que já existe. Não há mais nenhum serviço exposto nem uma autoridade de certificação para gerir |
| Um túnel por comando | `DOCKER_HOST=ssh://` | O cliente Docker abre uma ligação SSH por operação, e os scripts fazem dezenas. O túnel dá também acesso ao *gateway* quando a porta não é pública |
| Chave do servidor obrigatória | `StrictHostKeyChecking=no`, como no P1 | Sem ela, um servidor falso recebia as credenciais do registo |

**Segurança**
- A chave do pipeline só abre túneis: `restrict` e o comando forçado impedem uma *shell*. O utilizador `deploy` não tem palavra-passe nem `sudo`.
- Quem chega ao *socket* do Docker controla o servidor. A chave tem, por isso, o valor de uma chave de *root*: fica só nas credenciais do Jenkins.
- Durante o comando, o túnel fica acessível a qualquer processo da máquina que faz o deployment.
- As palavras-passe e as chaves JWT são geradas durante o `up` e seguem pelo túnel para os *Docker secrets* do servidor.

**No Jenkins:** propriedades globais `LMS_REMOTE_HOST` e `LMS_REMOTE_SSH_PORT`; credenciais `lms-remote-ssh-key` (utilizador `deploy` e chave) e `lms-remote-known-hosts` (a linha que o `server-setup.sh` escreve no fim).

## 2. *Health checks* e política de *rollback*

| Camada | O que verifica | O que faz quando falha |
|---|---|---|
| Actuator | `/actuator/health/readiness`: a aplicação arrancou e aceita pedidos | — |
| Swarm (`healthcheck`) | O Actuator, de 5 em 5 s; 6 falhas seguidas condenam a réplica | Substitui a réplica; durante uma atualização, conta como falha |
| Traefik | O Actuator, de 2 em 2 s | Deixa de enviar pedidos à réplica |
| Swarm (`update_config`) | As réplicas novas durante 120 s | Volta à versão anterior (`failure_action: rollback`) |

| Parâmetro | Valor | Porquê |
|---|---|---|
| `order` | `start-first` | A réplica antiga só sai quando a nova está pronta |
| `parallelism` | 1 | Só uma réplica é posta em risco de cada vez |
| Prazo de arranque | 300 s (`start_period` 270 s + 6 × 5 s) | 1,5 vezes o arranque mais lento medido (199 s, com as 10 réplicas Java a arrancar ao mesmo tempo) |
| Deteção de uma réplica que deixa de responder | 30 s se recusar a ligação; 48 s se bloquear, porque cada verificação espera mais 3 s | Tolera pausas curtas sem reiniciar réplicas saudáveis |
| Paragem ordenada (`stop_grace_period`) | 20 s | A réplica continua a responder durante 5 s, enquanto o *gateway* deixa de a usar, e os pedidos em curso têm depois 12 s para acabar. Uma réplica bloqueada gasta sempre os 20 s |
| `delay` e `monitor` | 120 s | Uma réplica bloqueada só conta como falhada ao fim de cerca de 70 s (48 + 20), mais o tempo que levou a bloquear. O `delay` impede que a segunda réplica seja trocada antes disso; o `monitor` faz o mesmo antes de aceitar a atualização. Em desenvolvimento são 10 s (`UPDATE_SOAK`) |

**A base de dados não entra na *readiness*.** Se falhar, todas as réplicas ficariam não saudáveis ao mesmo tempo, e reiniciá-las não resolvia nada.

## 3. Falsos positivos

A primeira política desistia aos 120 s. No primeiro arranque de produção completo, com 10 JVM a competir pelo CPU, o `lms-authnusers` só ficou pronto perto dos 113 s e o Swarm **reverteu uma versão boa**. Num reinício do servidor seria pior: as réplicas seriam mortas antes de acabarem de arrancar e recomeçariam, sem nunca estabilizar.

Os dois erros não custam o mesmo. Demorar a rejeitar uma versão má não afeta os utilizadores, porque a anterior continua a servir. Rejeitar uma versão boa bloqueia a entrega e, num reinício, pára o sistema. Por isso o prazo de arranque é largo e a deteção depois do arranque é curta.

## 4. Resultados

Ensaios de 28/12/2026. O servidor foi **simulado**: um Ubuntu 24.04 com SSH e o seu próprio Docker (29.10.2), dentro de um contentor na máquina de desenvolvimento. A ligação, a instalação e o Swarm são os reais. O que fica por provar é uma máquina diferente, com a sua rede e o seu *hardware*.

### 4.1 Deployment remoto

| Ensaio | Resultado |
|---|---|
| `server-setup.sh` num Ubuntu limpo, e outra vez a seguir | Pronto em 23 s; a repetição não altera nada |
| Produção completa criada do zero por SSH | Pronto em 569 s, 2 réplicas de cada serviço, [todas as verificações passam](evidence/remote-production.txt) |
| Servidor com uma chave diferente da esperada | Ligação recusada |
| Cliente com uma chave não autorizada | Ligação recusada |
| Pedir uma *shell* com a chave do pipeline | Recusado |
| Ligação SSH cortada a meio de um comando | Restabelecida em cerca de 2 s; o comando continuou |
| `down` e novo `up`, com as 10 réplicas Java a arrancar ao mesmo tempo | Pronto em 238 s, com os dados e os segredos anteriores |

### 4.2 *Rollback* em produção

Atualizações do `lms-authnusers` com 2 réplicas e *logins* contínuos pelo *gateway*. Os outros serviços foram desligados durante o ensaio, para caberem no servidor simulado. Reproduzir: `./rollback-test.sh production`, cerca de 25 min. Dados: [CSV](evidence/rollback-scenarios.csv), [registo](evidence/rollback-scenarios.txt).

| Versão lançada | Esperado | Resultado | Decisão | Pedidos falhados |
|---|---|---|---|---|
| Termina ao arrancar | Reverter | Revertida | 5 s | 0 de 21 |
| Fica pronta e depois bloqueia | Reverter | Revertida | 145 s | 1 de 466 |
| Corre, mas noutra porta: nunca fica pronta | Reverter | Revertida | 302 s | 0 de 708 |
| Arranca 30 s mais devagar e pára 15 s depois de pronta | Aceitar | Aceite | 485 s | 3 de 1003 |
| Boa | Aceitar | Aceite | 426 s | 0 de 913 |

"Decisão" é o tempo desde o pedido de atualização até o Swarm começar a reverter ou dar a atualização como concluída.

### 4.3 O que os ensaios mudaram na política

| Versão da política | Problema medido | Correção |
|---|---|---|
| Desistir aos 120 s | Uma versão boa foi revertida quando tudo arrancou ao mesmo tempo | Prazo de 300 s |
| `monitor` de 60 s, sem `delay`, paragem de 40 s | A versão que bloqueia foi **aceite**: a falha só contou aos 91 s, já com as duas réplicas trocadas. 361 de 645 pedidos falharam | `delay` e `monitor` de 90 s, paragem de 20 s. O mesmo caso passou a 1 falha em 466 |
| `delay` e `monitor` de 90 s | Uma versão que bloqueia 20 s depois de pronta só contou como falhada quando a vigilância acabava: 1097 de 4122 pedidos falharam ([ensaio da `#50`](../rollout-release/rolling-update.md#22-o-que-os-ensaios-mudaram)) | 120 s. O mesmo caso passou a 27 e 24 falhas |

O preço é o tempo: uma atualização boa demora cerca de 8 min nesta máquina, dos quais 4 são de vigilância. Os resultados de 4.2 são anteriores a esta última mudança.

## 5. Limites

- **Falta o servidor real** (VM do DEI ou *cloud*) e correr o *job* no Jenkins. As imagens foram copiadas para o servidor simulado, porque as do GHCR são privadas; no servidor real vêm do registo, com as credenciais do pipeline.
- **Memória do servidor:** cerca de 4,5 GB por ambiente completo. Atualizar todos os serviços de uma vez precisa de mais 2 GB: com 7,6 GB partilhados com outros contentores, o servidor simulado esgotou a memória e deixou de responder. Atualizar um serviço de cada vez (`deploy`) evita-o.
- **Falhas depois da vigilância.** Os 120 s cobrem bloqueios até cerca de 50 s depois de a réplica ficar pronta. Se for mais tarde, o Swarm reinicia as réplicas mas não volta à versão anterior.
- **Erros funcionais.** Um *health check* não vê respostas erradas. Isso cabe aos testes pós-deployment (`#46`) e à revogação do [canary](../rollout-release/canary-rollout.md).
- **Base de dados.** O *rollback* repõe a imagem, não o esquema. As alterações ao esquema têm de ser compatíveis com a versão anterior.
- **Sem TLS** no *gateway*: entre o cliente e o servidor, as palavras-passe dos utilizadores seguem sem cifra, a menos que o *proxy* do DEI ou outro o trate.

