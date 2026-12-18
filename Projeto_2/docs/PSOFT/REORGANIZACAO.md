# Reorganização do repositório (Projeto_1/ e Projeto_2/) — passo a passo

Isto é o que têm de fazer, pela ordem. A ordem conta: se fizerem push antes de mudar o Jenkins, o `lms-dev` arranca à procura de `.Jenkinsfile` na raiz e falha.

---

## Fase 1 — Rever as alterações antes do commit

1. Abram um terminal na raiz do repositório (`psoft-project-2026-1`).
2. Corram:
   ```bash
   git add -A
   git status
   ```
3. Confirmem na lista:
   - Aparecem muitas linhas `renamed: X -> Projeto_1/X`. São os ficheiros movidos e é o esperado.
   - Aparecem `new file:` para `README.md`, `psoft.code-workspace`, `.vscode/launch.json` e tudo em `Projeto_2/`.
   - **Não aparece** `Projeto_1/.env`, `Projeto_1/plantuml.jar` nem nada de `Other Docs`. Se aparecer, parem e avisem-me.
4. Se quiserem ver o que mudou nos ficheiros editados:
   ```bash
   git diff --cached -M -- Projeto_1/.Jenkinsfile Projeto_1/.Jenkinsfile_uat Projeto_1/.Jenkinsfile_prod .gitignore
   ```
5. Ainda **não** façam commit nem push. Primeiro vem a Fase 2.

---

## Fase 2 — Desligar temporariamente o job DEV no Jenkins

Isto evita que o push dispare um build com a configuração antiga.

1. Abram o Jenkins (`http://localhost:8080`).
2. Cliquem no job **`lms-dev`**.
3. No menu da esquerda, cliquem em **Configure**. No topo da página há um interruptor **Enabled**: desliguem-no e cliquem em **Save**. Em versões antigas há um botão **Disable Project** na página do job.
4. A página do job deve mostrar *"This project is currently disabled"*.

---

## Fase 3 — Commit e push

Na raiz do repositório:
```bash
git commit -m "chore: reorganizar repositório em Projeto_1/ e Projeto_2/"
git push origin main
```

---

## Fase 4 — Reconfigurar os três jobs no Jenkins

### 4.1 Job `lms-dev`

1. Abram o `lms-dev` e cliquem em **Configure**.
2. Na secção **Build Triggers**, vejam o que está ativo e tomem nota:
   - Se for **"GitHub hook trigger for GITScm polling"**, o filtro do passo 6 vai impedir que o job arranque com pushes só no P2.
   - Se for outro trigger, o filtro do passo 6 não impede o arranque. Nesse caso o job arranca, mas o stage *Detect P1 Changes* salta o build e o deploy.
3. Desçam até à secção **Pipeline**:
   - **Definition**: deve estar *Pipeline script from SCM*.
   - **SCM**: *Git*. Não mexam no URL, nas credenciais nem na branch (`*/main`).
4. Ainda dentro do bloco Git, encontrem **Additional Behaviours** e cliquem em **Add**.
5. Escolham **"Polling ignores commits in certain paths"**.
6. Aparecem dois campos:
   - **Included Regions**: escrevam `Projeto_1/.*`
   - **Excluded Regions**: deixem vazio.
7. Mais abaixo, no campo **Script Path**, troquem `.Jenkinsfile` por:
   ```
   Projeto_1/.Jenkinsfile
   ```
8. Deixem **Lightweight checkout** como estava.
9. Voltem a ligar o interruptor **Enabled** e cliquem em **Save**.

### 4.2 Job `lms-uat`

1. Abram o `lms-uat` e cliquem em **Configure**.
2. Na secção **Pipeline**, mudem o **Script Path** para:
   ```
   Projeto_1/.Jenkinsfile_uat
   ```
3. Cliquem em **Save**. Não é preciso *Included Regions*, porque este job só é disparado pelo `lms-dev`.

### 4.3 Job `lms-prod`

1. Abram o `lms-prod` e cliquem em **Configure**.
2. Mudem o **Script Path** para:
   ```
   Projeto_1/.Jenkinsfile_prod
   ```
3. Cliquem em **Save**.

### 4.4 (Opcional) Limpar o workspace antigo do DEV

No `lms-dev` há a opção **Wipe Out Current Workspace** no menu da esquerda. Remove o `target/` antigo que ficou na raiz do workspace do Jenkins. Não é obrigatório, mas evita confusão.

---

## Fase 5 — Primeiro build e aprovação de scripts

1. No `lms-dev`, cliquem em **Build Now**.
2. Abram o build (ex.: `#N`) e depois **Console Output**.
3. No stage *Detect P1 Changes* vai aparecer uma destas mensagens:
   - `>>> No changelog available (manual/first build): Project 1 will be built.` É o normal num build manual.
   - `Notice: could not read changelog (...)`. O Jenkins bloqueou o acesso ao changelog. Nesse caso:
     1. Vão a **Manage Jenkins → In-process Script Approval**.
     2. Aprovem (**Approve**) as assinaturas pendentes: `getChangeSets`, `getItems`, `getAffectedFiles`, `getPath`.
     3. Sem esta aprovação o pipeline funciona, mas faz o build do P1 sempre, sem filtrar.
4. Esperem que o build acabe e verifiquem na página do build:
   - **Test Result**: os números de testes estão lá, como antes.
   - **Coverage**: aparecem os gráficos de cobertura unitária e de integração.
   - **Build Artifacts**: aparece `validated/app.jar` e `validated/release.properties`. O caminho tem de começar por `validated/` e **não** por `Projeto_1/validated/`.
5. O `lms-uat` deve arrancar sozinho. No **Console Output** dele confirmem:
   - `Copying artifacts from 'lms-dev' Build #N...` sem erro.
   - O deploy no UAT e o smoke test passam.
6. Quando o UAT pedir aprovação, escolham uma de duas opções:
   - Se não quiserem ir a produção agora, cliquem em **Abort**.
   - Se quiserem testar a cascata completa, cliquem em **Aceitar e promover** e confirmem que o `lms-prod` faz deploy e arquiva `final_artifact/**`.

---

## Fase 6 — Confirmar o filtro do monorepo

### Teste A: um push só no P2 não deve mexer no P1

1. Façam uma alteração mínima em `Projeto_2/README.md` (ex.: uma linha em branco).
2. Façam o push:
   ```bash
   git commit -am "test: alteração só no Projeto_2"
   git push
   ```
3. No Jenkins deve acontecer uma de duas coisas:
   - O `lms-dev` **não arranca** (é o que acontece com o trigger "GitHub hook trigger for GITScm polling"); ou
   - O `lms-dev` arranca e o console mostra `P1_CHANGED=false`. Nesse caso os stages *Build* e *Deploy DEV* aparecem como **skipped**, a cinzento, e o UAT não é disparado.

### Teste B: um push no P1 corre a cascata

1. Façam uma alteração mínima em `Projeto_1/README.md`.
2. Façam commit e push.
3. O `lms-dev` deve correr completo, com `P1_CHANGED=true`, e disparar o `lms-uat`.

---

## Fase 7 — VS Code

1. **File → Close Folder.**
2. **File → Open Workspace from File…** e escolham `psoft.code-workspace` na raiz do repositório.
3. No explorador devem aparecer 4 pastas: `Projeto_1`, `lms-authnusers`, `lms-books` e `repo`.
4. Carreguem **Ctrl+Shift+P**, escrevam **"Java: Clean Java Language Server Workspace"** e confirmem com **Reload and delete**. É preciso porque os projetos mudaram de sítio e a extensão Java guarda os caminhos antigos.
5. Esperem que a importação acabe (canto inferior direito). Na vista **Java Projects** devem aparecer `psoft-g1`, `LMSUsers` e `LMSBooks`.
6. Se os microserviços mostrarem erros de versão do Java (usam Java 21):
   1. **Ctrl+Shift+P → "Java: Configure Java Runtime"**.
   2. Confirmem que o JDK 21 (`C:\Program Files\Java\jdk-21`) aparece na lista e associem-no a `JavaSE-21`.
7. Testem o arranque do P1:
   - Abram **Run and Debug** (Ctrl+Shift+D), escolham **"P1 - PsoftG1Application"** e cliquem no ▶.
   - A aplicação deve arrancar em `http://localhost:8085`. É a porta definida no `.env`, por isso confirma que o `.env` em `Projeto_1/` foi lido. Se arrancar em `8080`, o `.env` não foi encontrado: avisem-me.
8. Testem os testes no VS Code:
   - Abram o **Testing** (ícone do frasco), procurem `PhotoTest` e corram-no.
   - Deve passar. Se falhar com erro de ficheiro não encontrado, o diretório de trabalho dos testes está errado: avisem-me.

---

## Fase 8 — O que cada colega tem de fazer depois do `git pull`

O git não move ficheiros que não segue, por isso cada pessoa tem de fazer isto à mão na sua máquina:

1. Fazer `git pull`.
2. Mover o `.env` pessoal da raiz para `Projeto_1/`:
   - Git Bash: `mv .env Projeto_1/.env`
   - PowerShell: `Move-Item .env Projeto_1\.env`
3. Se tiverem a pasta `Docs/Other Docs/` na raiz, movê-la para `Projeto_1/Docs/`. Continua a ser ignorada pelo git.
4. Se tiverem o `plantuml.jar` na raiz, movê-lo para `Projeto_1/`.
5. Apagar o `target/` antigo da raiz, se existir.
6. No VS Code, repetir a Fase 7.
7. Quem usar **IntelliJ**: **File → Open** e escolher a pasta `Projeto_1/`, porque o `psoft-g1.iml` está lá. Para os microserviços: **File → New → Module from Existing Sources** e escolher o `pom.xml` de cada serviço.
8. Se alguém tiver uma branch com trabalho antigo do P1, ao fazer merge com a `main` o git deve detetar os renames sozinho. Se houver conflitos, é só confirmar que as alterações ficam nos ficheiros dentro de `Projeto_1/`.
