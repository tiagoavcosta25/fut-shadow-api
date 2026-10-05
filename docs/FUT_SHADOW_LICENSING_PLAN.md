# FUT Shadow — Licensing Plan

## Objetivo

O sistema de licensing deve permitir emitir e validar licenças para um utilizador FUT Shadow.

A licença **não deve ser ativada diretamente pelo frontend só porque o utilizador pediu**. Quando houver pagamentos, a ativação deverá acontecer a partir de um evento confiável do provider de pagamento — normalmente um **webhook/callback server-to-server**.

Fluxo mental:

```text
User paga
    ↓
Payment provider
    ↓
webhook/callback para FUT Shadow API
    ↓
backend valida autenticidade do evento
    ↓
backend identifica user + produto/template
    ↓
LicenseService emite a licença
```

O frontend pode iniciar o checkout, mas **não decide se o pagamento foi concluído**.

---

## Modelo atual

### `license_types`

Representa uma categoria de licença.

Exemplos:

```text
BETA
PREMIUM
```

Campos principais:

```text
uid
code
claim_policy
created_at
```

`claim_policy`:

```text
SINGLE_USE
REUSABLE
```

### `license_templates`

Representa uma campanha/oferta concreta com janela temporal absoluta.

Exemplos:

```text
BETA_WAVE_1
PREMIUM_LAUNCH_2026
```

Campos principais:

```text
uid
code
license_type_uid
valid_from
expires_at
created_at
```

Regra:

```text
expires_at > valid_from
```

Um template pertence a um `LicenseType`.

### `licenses`

Representa uma licença concreta emitida para um user.

Campos:

```text
uid
license_template_uid
user_uid
created_at
revoked_at
```

Uma licença está ativa quando:

```text
revoked_at == null
AND now >= template.valid_from
AND now < template.expires_at
```

Não é necessário guardar um campo `ACTIVE` / `EXPIRED`: esse estado é derivado.

### `user_license_claims`

Serve principalmente para aplicar políticas `SINGLE_USE`.

PK:

```text
(user_uid, license_type_uid)
```

Exemplo:

```text
LicenseType: BETA
claim_policy: SINGLE_USE

Templates:
- BETA_WAVE_1
- BETA_WAVE_2
```

Se o user reclamar `BETA_WAVE_1`, fica registado:

```text
(user, BETA)
```

Mesmo que apareça `BETA_WAVE_2`, já não pode reclamar novamente esse tipo.

---

# Estrutura Java inicial

```text
license/
├── License.java
├── LicenseRepository.java
├── LicenseService.java
├── LicenseTemplate.java
├── LicenseTemplateRepository.java
├── LicenseType.java
├── LicenseTypeRepository.java
├── UserLicenseClaim.java
├── UserLicenseClaimRepository.java
└── ClaimPolicy.java
```

Ordem sugerida de implementação:

```text
1. ClaimPolicy
2. LicenseType
3. LicenseTemplate
4. License
5. UserLicenseClaim
6. Repositories
7. LicenseService
```

---

# Responsabilidade do `LicenseService`

O `LicenseService` deve conter a lógica de domínio da emissão.

Por exemplo:

```java
License issueLicense(
    UUID userUid,
    String templateCode
)
```

Fluxo:

```text
procurar LicenseTemplate
    ↓
template existe?
    ↓
está dentro da janela valid_from / expires_at?
    ↓
obter LicenseType
    ↓
claim_policy == SINGLE_USE?
    ↓
verificar user_license_claims
    ↓
se permitido:
    - criar claim, quando necessário
    - criar License
```

Importante: `issueLicense(...)` é uma operação de domínio.

**Não significa que devas expor imediatamente:**

```text
POST /api/licenses/claim
```

para qualquer cliente poder emitir licenças.

---

# Integração com pagamentos

## Regra principal

A emissão de uma licença paga deve ser acionada por um evento confiável do provider.

Exemplo:

```text
Extension / Website
    ↓
cria checkout
    ↓
Stripe / Paddle / Lemon Squeezy / outro provider
    ↓
pagamento confirmado
    ↓
WEBHOOK
    ↓
FUT Shadow API
    ↓
LicenseService.issueLicense(...)
```

O callback do browser após pagamento pode servir para UX:

```text
"Pagamento concluído"
```

mas **não deve ser a prova autoritativa de pagamento**.

A prova deve vir do webhook/callback autenticado do provider.

## Estrutura futura possível

Quando escolheres o provider:

```text
billing/
├── PaymentWebhookController.java
├── PaymentService.java
├── PaymentProviderClient.java
└── ...
```

O fluxo seria:

```text
PaymentWebhookController
    ↓
validar assinatura do provider
    ↓
PaymentService
    ↓
resolver:
- qual user?
- qual produto/template?
- evento já foi processado?
    ↓
LicenseService.issueLicense(...)
```

A lógica de licensing continua em `license/`.

A lógica específica de Stripe/Paddle/etc. fica em `billing/`.

---

# Idempotência do webhook

Webhooks podem ser enviados mais do que uma vez.

Exemplo:

```text
payment.succeeded #123
→ recebido
→ licença emitida

payment.succeeded #123
→ provider repete evento
```

O segundo evento **não pode emitir uma segunda licença acidentalmente**.

Quando a integração de pagamentos for implementada, deve existir alguma forma de guardar o identificador externo do evento/transação processada.

Conceptualmente:

```text
external_event_id UNIQUE
```

ou:

```text
external_payment_id UNIQUE
```

Assim:

```text
evento já processado?
├── sim → ignorar / responder 2xx
└── não → processar e guardar
```

Não é necessário desenhar esta tabela já se o provider ainda não foi escolhido.

---

# Segurança

Nunca confiar num request do frontend como:

```json
{
  "paid": true,
  "license": "PREMIUM"
}
```

para emitir uma licença.

O cliente controla esse payload.

A cadeia de confiança deve ser:

```text
payment provider
→ assinatura/verificação do webhook
→ backend
→ LicenseService
```

Também não confiar apenas num `paymentId` enviado pelo cliente sem o confirmar no provider/backend.

---

# Primeiro milestone de licensing

Para avançar rápido, implementar primeiro o domínio sem payment provider:

```text
LicenseType
→ LicenseTemplate
→ License
→ UserLicenseClaim
→ LicenseService.issueLicense(...)
```

Testar manualmente/internamente que:

```text
REUSABLE
→ pode emitir de acordo com a regra definida

SINGLE_USE
→ primeira claim funciona
→ segunda claim do mesmo LicenseType é rejeitada

revoked_at
→ licença deixa de ser considerada ativa

valid_from / expires_at
→ estado ativo é derivado corretamente
```

Depois, quando escolheres o provider de pagamento:

```text
webhook/callback
→ chama a mesma lógica de LicenseService
```

Assim o domínio de licensing não fica acoplado ao provider de pagamentos.

---

# Ordem recomendada a partir de agora

```text
1. Implementar entities de licensing
2. Implementar repositories
3. Implementar LicenseService.issueLicense(...)
4. Implementar consulta de licença ativa do user
5. Só depois integrar billing/payment provider
6. Webhook confirmado → issueLicense(...)
7. Mais tarde usar licença em /api/bootstrap
```

O ponto importante é:

```text
Payment provider decide se houve pagamento
LicenseService decide se uma licença pode ser emitida
License representa o direito que o user possui
```
