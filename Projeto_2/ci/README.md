# ci/

Código Jenkins (Groovy) partilhado entre os pipelines dos microserviços, ao estilo do `Projeto_1/deploy/jenkins-deploy.groovy`.
Cada serviço mantém o seu próprio `Jenkinsfile` em `services/<serviço>/` e só deve ser disparado por alterações na sua pasta (Included Regions).

- [`service-pipeline.groovy`](service-pipeline.groovy): build (`mvnw -B clean verify`), relatórios, imagem versionada e publicação no registo.
- Configuração dos jobs e condições de progressão: [docs/ODSOFT/pipelines/ci-pipelines.md](../docs/ODSOFT/pipelines/ci-pipelines.md).
