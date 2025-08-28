
# Image API (Spring Boot) — Imgur Uploads with OAuth2, Encrypted Tokens, and Tests

A secure REST API that lets authenticated users upload images to **Imgur**, list them, and delete them.
It supports both **anonymous uploads** (Client-ID) and **authorized uploads** via **Imgur OAuth2** with tokens
encrypted at rest. Includes WireMock integration tests and Docker Compose for Postgres.

## ⚙️ Tech Stack

- Java 17, Spring Boot 3 (Web, Security, Data JPA, Validation, Actuator)
- WebClient (reactive) for Imgur
- **Resilience4j** (`@Retry`, `@CircuitBreaker`) around Imgur calls
- **H2 in-memory** (dev) / **PostgreSQL** (Docker profile)
- **AES-GCM** field-level encryption for OAuth tokens (`SecretConverter`)
- **WireMock** end-to-end integration tests

---

## ✅ Quick Start (Dev, H2)

1) Export your Imgur creds (open a new terminal after setting on Windows):
```bash
# macOS / Linux
export IMGUR_CLIENT_ID="<YOUR_IMGUR_CLIENT_ID>"
export IMGUR_CLIENT_SECRET="<YOUR_IMGUR_CLIENT_SECRET>"
export IMGUR_REDIRECT_URI="http://localhost:8080/oauth/imgur/callback"
export IMGUR_TOKEN_SECRET="<32+ char random string>"

# Windows PowerShell
setx IMGUR_CLIENT_ID "<YOUR_IMGUR_CLIENT_ID>"
setx IMGUR_CLIENT_SECRET "<YOUR_IMGUR_CLIENT_SECRET>"
setx IMGUR_REDIRECT_URI "http://localhost:8080/oauth/imgur/callback"
setx IMGUR_TOKEN_SECRET "<32+ char random string>"
```
> `IMGUR_TOKEN_SECRET` is the **encryption key** for token-at-rest. Keep it secret and at least 32 chars.

2) Run the app:
```bash
mvn spring-boot:run
```
3) (Optional) H2 console: http://localhost:8080/h2-console (JDBC URL: `jdbc:h2:mem:imgdb`)

---

## 🔐 Auth to Your API

The API accepts either:
- **Basic Auth** (easiest for quick testing), or
- **JWT Bearer** (issue via `/api/v1/auth/login`).

### Register + login (JWT)
```bash
# Register
TOKEN=$(curl -s -X POST http://localhost:8080/api/v1/auth/login   -H "Content-Type: application/json"   -d '{"username":"alice","password":"pw123456"}' | jq -r .token)
```

---

## 🧰 Imgur OAuth2 (Authorization Code)

By default, uploads work anonymously using `Client-ID`. To upload as an Imgur user (albums, higher limits, etc.),
connect OAuth:

1) Open in your browser:
```
http://localhost:8080/oauth/imgur/login
```
2) Approve on Imgur → you’ll be redirected to:
```
http://localhost:8080/oauth/imgur/callback
```
This exchanges the `code` for tokens and saves them to DB (**encrypted**).

### How the client authenticates to Imgur
- If a token is present and valid: `Authorization: Bearer <access_token>`
- Else: `Authorization: Client-ID <clientId>`

### Where are tokens stored?
`imgur_tokens` table. Fields `accessToken` and `refreshToken` are encrypted with **AES-GCM** using `IMGUR_TOKEN_SECRET`.

---

## 🖼️ Image Endpoints

> All endpoints below require you to be authenticated to **your API** (Basic or JWT).

### Upload image
```bash
# Basic auth example:

curl -u alice:pw123456 -F "file=@./sample.png" -F "title=hello"   http://localhost:8080/api/v1/images


# Or with JWT:
curl -H "Authorization: Bearer $TOKEN"   -F "file=@./sample.png" -F "title=hello"   http://localhost:8080/api/v1/images
```
**Response (200):**
```json
{
  "id": 1,
  "link": "https://i.imgur.com/abc123.png",
  "title": "hello",
  "uploadedAt": "2025-08-27T00:00:00Z"
}
```

### List my images
```bash
curl -H "Authorization: Bearer $TOKEN"   "http://localhost:8080/api/v1/images?page=0&size=20"
```

### Delete an image
```bash
curl -X DELETE -H "Authorization: Bearer $TOKEN"   http://localhost:8080/api/v1/images/1
```

---

## ⚙️ Configuration

You can set via env vars or `application.yml`:

```yaml
imgur:
  base-url: https://api.imgur.com/3
  client-id: ${IMGUR_CLIENT_ID}
  client-secret: ${IMGUR_CLIENT_SECRET:}
  redirect-uri: ${IMGUR_REDIRECT_URI:http://localhost:8080/oauth/imgur/callback}
  oauth:
    account: ${IMGUR_OAUTH_ACCOUNT:default}

# Token encryption key (>=32 chars). Prefer env var in prod.
security:
  crypto:
    token-secret: ${IMGUR_TOKEN_SECRET:PLEASE_CHANGE_ME_32B}

jwt:
  secret: ${JWT_SECRET:DEV_DEV_DEV_DEV_DEV_DEV_DEV_DEV_DEV_DEV_DEV_DEV_DEV_DEV_DEV_DEV}
  ttlSeconds: 3600
```

**Security config must permit:**
```
/oauth/imgur/**, /api/v1/auth/register, /api/v1/auth/login, /actuator/health, /h2-console/**
```

---

## 🧪 Tests

### Unit tests
```bash
mvn -q -Dtest=*Test test
```

### Integration test (WireMock)
```bash
mvn -q -Dtest=ImgurOAuthUploadIT test
```
What it does:
- Stubs Imgur OAuth `/oauth2/token`
- Fakes the callback `/oauth/imgur/callback?code=...`
- Uploads a file → verifies we send **Bearer** and get the expected Imgur link

---

## 🐳 Docker Compose (Postgres profile)

```bash
# set envs in your shell (IMGUR_CLIENT_ID, IMGUR_CLIENT_SECRET, IMGUR_TOKEN_SECRET, JWT_SECRET, ...)
docker compose up --build
# API: http://localhost:8080 (profile: postgres)
```

Default Postgres connection (override via env if needed):
- URL: `jdbc:postgresql://db:5432/imgdb`
- User: `imguser`
- Pass: `imgpass`

---

## 🔒 Security Notes

- **Never** log tokens. Mask to last 4 chars if you must.
- Rotate `IMGUR_TOKEN_SECRET` if exposed; you’ll need to re-authorize with Imgur.
- Store secrets in a proper secret manager in CI/CD.
- Limit who can hit `/oauth/imgur/login` in prod (e.g., behind your own auth gate).

---

## 🛠️ Troubleshooting

- `401/403` from your API → check Basic/JWT auth and that the user exists.
- `502`/`ImgurException` → Imgur outage or network; Resilience4j may open the circuit.
- Redirect mismatch → ensure your Imgur app **redirect URI** matches `IMGUR_REDIRECT_URI`.
- Token not used → ensure you visited `/oauth/imgur/login` at least once and tokens exist in DB.

---

## 📚 Endpoints Summary

- `POST /api/v1/auth/register` — register user
- `POST /api/v1/auth/login` — returns JWT `{ token }`
- `POST /api/v1/images` — multipart upload (`file`, `title?`)
- `GET /api/v1/images?page=&size=` — list images for current user
- `DELETE /api/v1/images/{id}` — delete if owned by user
- `GET /oauth/imgur/login` — start OAuth
- `GET /oauth/imgur/callback` — Imgur returns here; app exchanges code for tokens

---

## 🧩 Implementation Pointers

- `ImgurClient` builds `Authorization` dynamically: **Bearer** when token present, else **Client-ID**.
- `ImgurToken` JPA entity keeps tokens encrypted using `SecretConverter` (AES-GCM).
- `ImgurOAuthService` handles code exchange, refresh, and auto-refresh when <60s to expiry.
- Errors from Imgur surface as `ImgurException` → mapped to 502 by your global handler (recommended).

---

Happy shipping! If you need an OpenAPI/Swagger spec or Flyway migrations, we can add those next.
