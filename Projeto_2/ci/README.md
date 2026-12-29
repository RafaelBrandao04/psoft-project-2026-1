# ci/

Código Jenkins (Groovy) partilhado entre os pipelines dos microserviços, ao estilo do `Projeto_1/deploy/jenkins-deploy.groovy`.
Cada serviço mantém o seu próprio `Jenkinsfile` em `services/<serviço>/` e só deve ser disparado por alterações na sua pasta (Included Regions).

- [`service-pipeline.groovy`](service-pipeline.groovy): build (`mvnw -B clean verify`), relatórios, contratos no Pact Broker (publicação, verificação do fornecedor, `can-i-deploy`/`record-deployment` para o deploy), *smoke tests* e validação pós-deploy (`smokeTest`/`postDeployValidation`), imagem versionada e publicação no registo.
- [`validation/`](validation/): suites portáveis em Python 3 (*stdlib*) para *smoke tests* em Dev/Staging (`smoke_test.py`) e validação pós-deploy/pós-exposição (`post_deploy_validation.py`), reutilizáveis por `#44`, `#48` e `#49`, com auto-testes (`test_validation_scripts.py`). O `canary-validation.sh` liga a validação pós-deploy ao `canary.sh` (`#49`) e o `blue-green-validation.sh` liga-a ao `blue-green.sh` (`#48`).
- Configuração dos jobs e condições de progressão: [docs/ODSOFT/pipelines/ci-pipelines.md](../docs/ODSOFT/pipelines/ci-pipelines.md) e [docs/ODSOFT/pipelines/smoke-and-validation.md](../docs/ODSOFT/pipelines/smoke-and-validation.md).
