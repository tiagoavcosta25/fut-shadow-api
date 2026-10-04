# FUT Shadow — Testing Guide

## 1. Tipos de testes

### Unit Test

Testa uma unidade pequena de código, normalmente uma classe ou método, de forma isolada.

**Objetivo:** validar regras de negócio rapidamente e perceber exatamente onde uma falha acontece.

**Características:**
- não arranca a aplicação Spring inteira;
- dependências externas são normalmente mocked;
- muito rápido;
- ideal para services e lógica pura.

**Ferramentas / dependências:**
- JUnit 5
- Mockito
- AssertJ ou assertions do JUnit
- normalmente já disponíveis através de `spring-boot-starter-test`

Exemplo típico:

```text
AuthService
→ UserRepository mocked
→ PasswordEncoder mocked ou real
```

---

### Component Test

Testa uma parte limitada da aplicação com algum suporte do framework.

No FUT Shadow, será especialmente útil para testar controllers e a camada HTTP sem arrancar toda a aplicação.

**Objetivo:** validar routing, JSON, validation, status codes e comportamento HTTP.

**Características:**
- carrega apenas uma parte do Spring;
- dependências que não pertencem ao componente testado podem ser mocked;
- mais rápido que um integration test;
- muito útil para controllers.

**Ferramentas / dependências:**
- JUnit 5
- Spring Test
- MockMvc
- Mockito
- `@WebMvcTest`
- `spring-boot-starter-test`

Exemplo típico:

```text
AuthController real
→ AuthService mocked
→ request HTTP simulada com MockMvc
```

---

### Integration Test

Testa várias camadas reais da aplicação a trabalhar em conjunto.

**Objetivo:** confirmar que Spring, services, repositories, Hibernate, Liquibase e PostgreSQL funcionam corretamente entre si.

**Características:**
- arranca grande parte ou toda a aplicação;
- usa implementações reais;
- é mais lento;
- encontra problemas que unit/component tests não conseguem encontrar.

**Ferramentas / dependências:**
- JUnit Jupiter
- `@SpringBootTest`
- `@AutoConfigureMockMvc`
- MockMvc ou cliente HTTP de teste
- Testcontainers
- `@Testcontainers`
- `@Container`
- `@ServiceConnection`
- PostgreSQL real em container
- Liquibase
- `spring-boot-starter-test`
- `spring-boot-testcontainers`
- `testcontainers-junit-jupiter`
- `testcontainers-postgresql`

Exemplo típico:

```text
HTTP request
→ Controller real
→ Service real
→ Repository real
→ Hibernate
→ PostgreSQL real
```

---

### End-to-End Test (E2E)

Testa o sistema quase da mesma forma que um utilizador real o utiliza.

**Objetivo:** garantir que os vários sistemas envolvidos funcionam corretamente em conjunto.

**Características:**
- cobre uma grande parte do produto;
- mais lento e mais difícil de manter;
- deve ser usado apenas nos fluxos mais importantes.

**Ferramentas possíveis:**
- Playwright
- browser automation
- API real de staging
- extensão carregada num browser de teste

---

### Smoke Test

É uma verificação rápida de que a aplicação ou uma funcionalidade principal está operacional.

**Objetivo:** responder rapidamente à pergunta:

```text
"Isto está vivo e o caminho principal funciona?"
```

Pode ser manual ou automatizado.

Exemplo:

```text
arrancar API
→ POST /auth/register
→ receber 201
→ confirmar user criado
```

---

### Regression Test

É um teste criado para garantir que um bug já corrigido não volta a aparecer.

Não é necessariamente um nível diferente de teste: pode ser unit, component ou integration.

**Exemplo:**

Se existir um bug onde passwords demasiado pequenas devolvem `403` em vez de `400`, depois de corrigir deve existir um teste que garanta permanentemente:

```text
password inválida
→ 400 Bad Request
```

---

### Security Test

Valida regras relacionadas com autenticação, autorização e segurança.

Pode ser implementado como component test ou integration test.

**Exemplos:**

```text
endpoint protegido sem JWT
→ rejeitado

JWT expirado
→ rejeitado

session revogada
→ rejeitada

endpoint público
→ continua acessível
```

---

## 2. Exemplo aplicado ao FUT Shadow

Imagina o fluxo:

```text
POST /auth/register
```

com:

```json
{
  "email": "user@example.com",
  "password": "password123"
}
```

### Unit Test

Testa apenas `AuthService.register()`.

```text
email não existe
→ password é hashed
→ UserRepository.save() é chamado
```

Outro:

```text
email já existe
→ EmailAlreadyExistsException
```

Não existe PostgreSQL real nem request HTTP.

---

### Component Test

Testa `AuthController`.

```text
POST /auth/register
password demasiado pequena
→ 400 Bad Request
```

ou:

```text
request válida
→ AuthService é chamado
→ 201 Created
→ response contém uid + email
```

O `AuthService` pode estar mocked.

---

### Integration Test

Testa o fluxo quase completo:

```text
POST /auth/register
        ↓
AuthController
        ↓
AuthService
        ↓
UserRepository
        ↓
Hibernate
        ↓
PostgreSQL Testcontainer
```

Depois confirma:

```text
201 Created
user existe realmente na DB
email foi normalizado
password_hash != password original
UUID foi criado
```

---

### E2E Test

Mais tarde:

```text
Extensão abre
→ login
→ recebe tokens
→ chama /api/bootstrap
→ licença é validada
→ extensão fica READY
```

Aqui já estás a testar extensão + API + DB como um sistema completo.

---

## 3. Testes recomendados para o FUT Shadow

### Unit Tests — muito importantes

Usar para:

```text
AuthService
LicenseService
SessionService
RefreshTokenService
JwtService
version policy
claim policy
```

**Porquê:** estas classes vão conter regras de negócio importantes e os testes são rápidos.

Exemplos:

```text
email duplicado é rejeitado
password correta faz match
licença expirada não é considerada ativa
SINGLE_USE não pode ser reclamado duas vezes
refresh token revogado é rejeitado
```

---

### Component Tests — úteis sobretudo para controllers

Usar para:

```text
AuthController
LicenseController
BootstrapController
DeviceController
```

**Porquê:** permitem testar facilmente:

```text
status HTTP
request validation
JSON
headers
error responses
Spring Security a nível HTTP
```

Exemplos:

```text
password curta → 400
email inválido → 400
duplicate email → 409
/auth/register não exige JWT
/api/bootstrap sem JWT → rejeitado
```

---

### Integration Tests — essenciais nos fluxos críticos

Usar PostgreSQL real através de Testcontainers.

Prioridade para:

```text
register
login
JWT authentication
refresh-token rotation
logout/revocation
licence claiming
bootstrap
Liquibase migrations
JPA repositories
```

**Porquê:** o backend depende bastante da interação entre Spring Security, JPA, PostgreSQL e Liquibase.

Os unit tests não conseguem garantir que essas peças estão corretamente integradas.

---

### Security Tests — essenciais antes de produção

Testar:

```text
rotas protegidas sem token
token inválido
token expirado
session revogada
refresh token reutilizado
device revogado
licença inválida
admin endpoint sem permissão
```

**Porquê:** erros nestas regras podem permitir acesso indevido mesmo que a lógica funcional esteja correta.

---

### Smoke Tests — úteis durante desenvolvimento e deploy

Manter alguns checks simples:

```text
/actuator/health responde
register funciona
login funciona
bootstrap responde para um user válido
```

**Porquê:** dão feedback rápido de que a aplicação está operacional.

---

### E2E Tests — poucos, mas importantes mais tarde

Criar quando existir integração real entre extensão e backend.

Fluxos ideais:

```text
register/login
→ bootstrap
→ extensão READY
```

e:

```text
token expirado
→ refresh
→ bootstrap continua a funcionar
```

**Porquê:** são caros e lentos, por isso devem cobrir apenas os fluxos mais importantes.

---

## 4. Estrutura e convenções atuais

Para manter os níveis de teste claramente separados:

```text
src/test/java/com/futshadow/api/
├── unit/
│   ├── auth/
│   ├── license/
│   └── session/
│
├── component/
│   ├── auth/
│   ├── license/
│   └── bootstrap/
│
└── integration/
    ├── auth/
    ├── license/
    └── bootstrap/
```

Exemplo atual:

```text
unit/auth/AuthServiceTest.java
unit/auth/AuthControllerTest.java

component/auth/AuthControllerTest.java

integration/auth/RegisterIT.java
```

Todos continuam dentro de `src/test/java`.

As classes usam tags JUnit para permitir execução por grupo:

```java
@Tag("unit")
@Tag("component")
@Tag("integration")
```

Convenção de nomes:

```text
*Test.java
→ unit/component
→ executados normalmente pelo Maven Surefire

*IT.java
→ integration
→ executados explicitamente enquanto o Failsafe não estiver configurado
```

### Execução

Suite normal:

```bash
./mvnw test
```

Apenas unit tests:

```bash
./mvnw test -Dgroups=unit
```

Apenas component tests:

```bash
./mvnw test -Dgroups=component
```

Integration tests:

```bash
./mvnw test -Dtest=*IT -Dgroups=integration
```

Em Windows usa `mvnw.cmd` em vez de `./mvnw`.

Requisitos:

```text
unit
→ sem PostgreSQL
→ sem Docker

component
→ sem PostgreSQL
→ sem Docker

integration
→ Docker obrigatório
→ PostgreSQL é criado pelo Testcontainers
→ PostgreSQL local não precisa de estar ligado
```

Mais tarde pode ser introduzido Maven Failsafe para tornar a convenção:

```text
mvn test
→ unit + component

mvn verify
→ unit + component + integration
```

---

## 5. Padrão atual de Integration Test

O primeiro integration test do projeto é o fluxo de register.

Estrutura:

```text
@Tag("integration")
@Testcontainers
@SpringBootTest
@AutoConfigureMockMvc
RegisterIT
```

PostgreSQL:

```java
@Container
@ServiceConnection
static final PostgreSQLContainer postgres =
        new PostgreSQLContainer("postgres:17");
```

Fluxo exercitado:

```text
MockMvc
→ Spring Security
→ JSON / validation
→ AuthController
→ AuthService
→ PasswordEncoder
→ UserRepository
→ Hibernate
→ PostgreSQL Testcontainer
```

O teste deve validar não apenas o `201 Created`, mas também o estado persistido:

```text
user existe na DB
email correto/normalizado
password raw não foi guardada
PasswordEncoder.matches(raw, hash) == true
UUID foi gerado
```

Isto também verifica implicitamente que:

```text
Liquibase consegue criar o schema
Hibernate consegue validá-lo
a aplicação arranca contra PostgreSQL real
```

---

## 6. Mockito e Java agent

Os testes usam Mockito. Para evitar self-attach dinâmico do Mockito/Byte Buddy em Java moderno, o build carrega `mockito-core` explicitamente como `-javaagent` através do Maven Surefire.

`-Xshare:off` pode ser usado na JVM de testes para evitar o warning de Class Data Sharing causado pelo agent.

Esta configuração é apenas de test runtime; não altera a JVM usada pela aplicação em produção.
