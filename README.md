# Library Management System (LMS) — ARQSOFT & ODSOFT 2026-2027

Repositório do grupo para os projetos de **ARQSOFT** (Arquitetura de Software) e **ODSOFT** (Organização e Desenvolvimento de Software) do Mestrado em Engenharia Informática do ISEP.

Membros do grupo: [MEMBERS.md](MEMBERS.md)

## Estrutura

```
.
├── projeto1/      Projeto 1: monólito LMS (psoft-g1), Java 17, pipeline Jenkins DEV → UAT → PROD
├── projeto2/      Projeto 2: microserviços LMS, Java 21, deploy independente por serviço
│   ├── docs/        enunciado, documentação ARQSOFT e ODSOFT
│   ├── services/    um projeto Maven por microserviço
│   ├── infra/       docker compose, Traefik, Pact Broker, scripts de rollout
│   ├── ci/          código Jenkins partilhado entre pipelines dos serviços
│   └── campaigns/   campanhas de carga/falha/elasticidade e resultados
└── psoft.code-workspace   workspace VS Code multi-root (um folder por projeto Maven)
```

Cada projeto é independente: não há `pom.xml` na raiz. Os comandos Maven correm **dentro** da pasta do projeto (`projeto1/` ou `projeto2/services/<serviço>/`).

## Projeto 1

Ver [projeto1/README.md](projeto1/README.md).

```bash
cd projeto1
./mvnw clean verify
./mvnw spring-boot:run      # lê projeto1/.env, se existir
```

Pipelines Jenkins: `projeto1/.Jenkinsfile` (DEV), `projeto1/.Jenkinsfile_uat`, `projeto1/.Jenkinsfile_prod`.

## Projeto 2

Ver [projeto2/README.md](projeto2/README.md).

## Desenvolvimento no VS Code

Abrir **`psoft.code-workspace`** (*File → Open Workspace from File…*) em vez da pasta raiz. Assim cada projeto Maven tem o seu próprio `${workspaceFolder}`, e o Run/Debug e os testes correm com o diretório de trabalho correto (o P1 depende disso para encontrar `.env` e `uploads-psoft-g1/`).
