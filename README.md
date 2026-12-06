# API de Autenticação e Autorização (JWT + RBAC + Swagger)

Projeto da disciplina **Desenvolvimento de APIs e Backend – Semana 7 (Segurança, Autenticação e Documentação de APIs)**.

API REST em **Java 17 + Spring Boot 3** com cadastro de usuários, senhas protegidas com **BCrypt**, login com **JWT**, **middleware de autenticação**, **controle de acesso por perfil (RBAC)** e documentação **Swagger/OpenAPI**.

## Tecnologias

Spring Web · Spring Data JPA · Spring Security · Bean Validation · PostgreSQL · jjwt 0.12 · springdoc-openapi 2.6 · JUnit 5 + MockMvc

## Como executar

1. Crie o banco no PostgreSQL:
   ```sql
   CREATE DATABASE api_seguranca;
   ```
2. Copie `.env.example` para `.env` (na raiz) e ajuste os valores. **O `.env` não vai para o GitHub** (está no `.gitignore`):
   ```
   JWT_SECRET=um-segredo-com-no-minimo-32-caracteres
   ADMIN_EMAIL=admin@ceuma.com
   ADMIN_SENHA=Admin@12345
   ```
3. Rode pelo IntelliJ (classe `ApiSegurancaApplication`) ou pelo terminal:
   ```bash
   mvn spring-boot:run
   ```
4. Abra o Swagger: **http://localhost:8080/api-docs**

> **Sem PostgreSQL?** Rode com banco em memória: `mvn spring-boot:run -Dspring-boot.run.profiles=h2` (ainda precisa do `JWT_SECRET` no `.env`).
>
> **No IntelliJ**, o Spring lê o `.env` a partir do diretório de trabalho; garanta que o *Working directory* da configuração de execução seja a raiz do projeto.

Testes automatizados: `mvn test` (usam H2 e cobrem registro, login, 401, 403 e 204).

## Endpoints

| Método | Rota | Acesso | Descrição | Respostas |
|---|---|---|---|---|
| POST | `/register` | Público | Cadastra usuário (perfil sempre `comum`) | 201, 400, 409 |
| POST | `/login` | Público | Valida credenciais e devolve o JWT | 200, 400, 401 |
| GET | `/perfil` | Autenticado | Dados do usuário logado | 200, 401 |
| GET | `/usuarios` | Somente `admin` | Lista usuários | 200, 401, 403 |
| DELETE | `/usuarios/{id}` | Somente `admin` | Remove usuário | 204, 401, 403, 404 |
| GET | `/api-docs` | Público | Swagger UI | 200 |

O primeiro `admin` é criado automaticamente a partir de `ADMIN_EMAIL`/`ADMIN_SENHA` do `.env`. O `/register` nunca aceita escolher perfil, senão qualquer pessoa se cadastraria como admin.

## Testando pelo Swagger

1. `POST /register` → cria um usuário comum.
2. `POST /login` → copie o valor de `token`.
3. Clique em **Authorize** (cadeado), cole o token (sem a palavra `Bearer`) e confirme.
4. `GET /perfil` → 200. `DELETE /usuarios/1` → **403** (usuário comum).
5. Faça login com o admin do `.env`, autorize com o novo token e repita o `DELETE` → **204**.

### Exemplo com curl

```bash
curl -X POST localhost:8080/register -H "Content-Type: application/json" \
  -d '{"nome":"Vinícius","email":"vinicius@email.com","senha":"Senha@123"}'

curl -X POST localhost:8080/login -H "Content-Type: application/json" \
  -d '{"email":"vinicius@email.com","senha":"Senha@123"}'

curl localhost:8080/perfil -H "Authorization: Bearer <token>"
```

Padrão de erro (mesmo da Semana 5):

```json
{
  "status": 403,
  "error": "Forbidden",
  "message": "Acesso negado: esta rota exige o perfil admin",
  "details": [],
  "timestamp": "2026-12-06T15:30:00Z"
}
```

## Estrutura do projeto

```
src/main/java/com/ceuma/seguranca
├── config/       SecurityConfig (rotas + RBAC), OpenApiConfig (Bearer no Swagger), DataInitializer (admin inicial)
├── controller/   AuthController (/register, /login), UsuarioController (/perfil, /usuarios)
├── dto/          RegisterRequest, LoginRequest, TokenResponse, UsuarioResponse (sem senha), ErroResponse
├── exception/    GlobalExceptionHandler + exceções customizadas
├── model/        Usuario, Perfil
├── repository/   UsuarioRepository
├── security/     JwtAuthenticationFilter (middleware de autenticação), RestAuthenticationEntryPoint (401), RestAccessDeniedHandler (403)
└── service/      AuthService, JwtService
```

Mapeamento com o enunciado:

| Exigência | Onde está |
|---|---|
| Tabela Usuarios (nome, e-mail único, senha, perfil) | `model/Usuario.java` |
| Hash de senha antes de salvar | `AuthService.registrar` + `BCryptPasswordEncoder` |
| Login comparando hash e gerando JWT (id + perfil) | `AuthService.login` + `JwtService.gerar` |
| Middleware de autenticação | `security/JwtAuthenticationFilter` |
| Middleware de autorização (403) | `SecurityConfig` (`hasRole("ADMIN")`) + `RestAccessDeniedHandler` |
| Swagger com Bearer Auth em `/api-docs` | `OpenApiConfig` + `application.properties` |
| Segredo fora do código | `JWT_SECRET` no `.env` |
| Nunca retornar a senha | `UsuarioResponse` não possui o campo |

## Documentação complementar

Modelo de banco, rotas e diagramas (caso de uso, classes e atividades): [`docs/DOCUMENTACAO_BANCO_E_DIAGRAMAS.md`](docs/DOCUMENTACAO_BANCO_E_DIAGRAMAS.md)

## Parte 4 – Reflexão

**Por que armazenar senhas em texto plano (ou com criptografia reversível) é uma das maiores falhas de segurança?**

Se o banco for invadido, vazar por um backup mal protegido ou for acessado por alguém de dentro da empresa, todas as senhas ficam expostas de uma vez. Como muita gente reutiliza a mesma senha em vários serviços, o estrago passa do sistema: o atacante consegue entrar em e-mails, bancos e redes sociais dos usuários. A criptografia reversível não resolve, porque quem rouba o banco normalmente rouba também a chave, e então decifra tudo.

O **hash** é de mão única: a senha vira uma sequência da qual não é possível voltar ao valor original. No login, o sistema faz o hash da senha enviada e compara com o hash salvo. O BCrypt ainda usa **salt** (valor aleatório por senha), então senhas iguais geram hashes diferentes, e é propositalmente lento, o que dificulta ataques de força bruta e de tabelas pré-calculadas. Num vazamento, o atacante recebe só hashes, que dão muito mais trabalho para quebrar e não servem para logar diretamente.

**Por que o Swagger/OpenAPI não é uma "formalidade"?**

Ele registra o **contrato da API**: rotas, parâmetros, corpos de requisição, schemas de resposta e códigos de status. Isso padroniza a comunicação entre as equipes de back-end e front-end e evita erros de integração, porque todos consultam a mesma fonte, gerada a partir do próprio código. Também deixa claro **quais rotas são públicas, quais exigem token e quais exigem perfil admin**, o que ajuda a revisar a segurança e a achar rotas expostas sem querer. Com o esquema Bearer configurado, qualquer pessoa da equipe testa as rotas protegidas na própria interface, sem montar requisições à mão, o que agiliza testes e a entrada de novos desenvolvedores.

## Boas práticas aplicadas

- Senha nunca é retornada nem logada; só o hash BCrypt vai ao banco.
- `JWT_SECRET` fica no `.env` (fora do Git); a aplicação não sobe sem ele ou com menos de 32 caracteres.
- Mensagem única "E-mail ou senha inválidos", sem revelar se o e-mail existe.
- Token com expiração (`JWT_EXPIRATION_MINUTES`, padrão 60).
- Em produção, usar **HTTPS**: sem ele o token pode ser interceptado na rede. Em `localhost` o HTTP é aceitável.
