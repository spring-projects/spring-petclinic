# 7. Gestão de Releases, Marcos e Cronograma

> Seção da Pessoa 5. Complementa as baselines da seção 4 com o procedimento executável de lançamento e retorno.

## 7.1 Objetivo e escopo

Uma release estável é identificada por uma tag Git imutável no formato `vX.Y.Z`. Para cada tag, o Jenkins publica a imagem Docker `X.Y.Z` e atualiza `latest` no Docker Hub. O deploy validado neste trabalho é um container Docker local executado pelo daemon Docker-in-Docker acessado pelo Jenkins. Não há publicação para Render ou Railway e nenhuma credencial externa é versionada.

A rastreabilidade da entrega é:

```text
tag Git vX.Y.Z -> build Jenkins da tag -> imagem Docker Hub usuario/petclinic-cicd:X.Y.Z -> container petclinic-production
```

O Dockerfile usa Java 17 em uma imagem de execução, executa como usuário sem privilégios e expõe `GET /actuator/health` como health check. O JAR é produzido anteriormente pelo estágio Build; assim, a imagem da release contém o mesmo artefato Maven que passou pelas etapas de teste.

## 7.2 Pré-requisitos

Antes do primeiro lançamento, a responsável pela P5 configura no Jenkins uma credencial do tipo **Username with password**:

| Campo | Valor |
|---|---|
| ID | `dockerhub-petclinic` |
| Username | usuário do Docker Hub que hospedará a imagem |
| Password | Docker Hub access token com permissão de escrita no repositório |

O token é criado no Docker Hub, inserido somente no cofre de credenciais do Jenkins e nunca adicionado ao repositório, ao `Jenkinsfile` ou a logs. O repositório Docker Hub deve se chamar `petclinic-cicd` sob esse usuário.

O ambiente local é iniciado uma vez pelo responsável da P2:

```bash
docker compose -f docker-compose.jenkins.yml up -d --build
```

O container de produção é criado pelo daemon Docker-in-Docker. Para torná-lo acessível no computador que executa o Compose, o serviço `docker` publica a porta interna 8080 na porta 8082 do host. Depois de um deploy saudável, a aplicação fica em <http://localhost:8082>.

## 7.3 Procedimento de lançamento

1. Confirmar que o commit da `main` passou por PR aprovado, que os testes e a auditoria da seção 6 estão verdes e que `pom.xml` e `CHANGELOG.md` já representam a versão final.
2. Criar e publicar a tag anotada na `main`:

   ```bash
   git checkout main
   git pull --ff-only origin main
   git tag -a v1.0.0 -m "Release 1.0.0"
   git push origin v1.0.0
   ```

3. A descoberta de tags do job Multibranch inicia o `Jenkinsfile`. O estágio **Lançamento** somente aceita tags `vX.Y.Z`.
4. O estágio constrói `usuario/petclinic-cicd:X.Y.Z`, autentica com a credencial `dockerhub-petclinic`, publica a tag de versão e `latest`, e executa `ci/deploy.sh` com a imagem versionada.
5. `ci/deploy.sh` baixa a imagem publicada e inicia primeiro uma candidata sem porta pública. O script aguarda o health check do Actuator por até 120 segundos. Só depois remove o container de produção anterior e inicia `petclinic-production`, publicando a porta 8080 do container.
6. Confirmar no log do Jenkins a mensagem `Deploy concluído` e abrir <http://localhost:8082/actuator/health>. A resposta esperada contém `"status":"UP"`.

A tag e a imagem de versão não são sobrescritas. Uma correção posterior usa uma nova versão PATCH, por exemplo `v1.0.1`.

## 7.4 Rollback

O rollback não altera tags existentes nem reescreve o histórico Git. Ele faz um novo deploy da imagem correspondente à última baseline saudável. O script também restaura automaticamente a imagem anterior se a nova não ficar saudável após a troca.

Para um rollback deliberado, execute no mesmo ambiente Docker do Jenkins:

```bash
ci/deploy.sh <usuario-dockerhub>/petclinic-cicd:<versao-anterior>
```

Exemplo:

```bash
ci/deploy.sh meu-usuario/petclinic-cicd:1.0.0
```

O script valida a candidata antes de expor a porta pública. Se ela estiver saudável, substitui `petclinic-production`; se falhar, o container que estava em execução é preservado. Registre o motivo, a versão retornada e o resultado do health check no PR ou issue que acompanha o incidente. A correção segue depois pelo fluxo normal de PR e gera uma nova tag, e não a movimentação de `latest` ou de uma tag de release.

## 7.5 Marcos

| Marco | Critério de conclusão | Evidência | Responsável |
|---|---|---|---|
| M1 — Empacotamento | `./mvnw package` gera o JAR e `docker build -t petclinic-cicd:local .` cria a imagem | log do Maven e imagem local | P5 |
| M2 — Candidata | tag `vX.Y.Z-rc.N` criada após aceite verde | tag Git e build Jenkins | P1 e P4 |
| M3 — Release estável | tag `vX.Y.Z`, imagem `X.Y.Z` e `latest` publicadas | log Lançamento e Docker Hub | P1 e P5 |
| M4 — Deploy | `petclinic-production` saudável e endpoint `/actuator/health` acessível | log do script e resposta HTTP | P5 |
| M5 — Rollback validado | imagem da release anterior pode ser reimplantada e ficar saudável | log do script e resposta HTTP | P5 |

## 7.6 Cronograma

| Momento | Atividade | Dependência |
|---|---|---|
| Após a integração do P4 | Executar o pipeline completo até o aceite | testes de unidade, integração, cobertura e aceite verdes |
| Antes da apresentação | Configurar a credencial Docker Hub, construir a imagem e validar M1 e M4 | Jenkins e Docker-in-Docker disponíveis |
| Fechamento da entrega | Criar `v1.0.0`, publicar imagem e registrar evidências | auditorias funcional e física aprovadas |
| Antes da demo | Executar um rollback para a imagem anterior ou para a mesma imagem de teste e registrar o resultado | ao menos uma imagem versionada publicada |
| Após correção | Criar nova tag PATCH, nunca mover uma tag existente | PR aprovado e pipeline verde |
