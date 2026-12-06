# 📚 Apulia Library — Microservices Project

Ecosistema di microservizi per la gestione di una biblioteca digitale, sviluppato con **Java 21** e **Spring Boot 3.4.1**.

---

## Architettura

Il progetto e' composto da quattro microservizi indipendenti (identita' e tre di business) piu' un API Gateway d'ingresso, organizzati in un progetto Maven multi-modulo:

| Servizio | Descrizione | Porta interna | Health check | Accessibile dall'esterno |
|---|---|---|---|---|---|
| API Gateway | Gateway d'ingresso e autenticazione JWT (HS256) | `8080` | `/actuator/health` (pubblico, senza token) | **Si'** |
| Config Server | Configurazione centralizzata (Spring Cloud Config) | `8888` | `/actuator/health` | Solo health check |
| Auth Service | Identita': emissione, rotazione e revoca dei token JWT | `8084` | `/actuator/health` | No (instradamento dal gateway in Fase B) |
| Book Service | Gestione del catalogo libri | `8081` | `/actuator/health` | No (solo via gateway) |
| Member Service | Gestione degli utenti iscritti | `8082` | `/actuator/health` | No (solo via gateway) |
| Loan Service | Gestione dei prestiti | `8083` | `/actuator/health` | No (solo via gateway) |
| MySQL | Database relazionale | `3306` | — | No (solo rete interna Docker) |

> **Nota:** L'unico punto di ingresso e' il **API Gateway sulla porta `8080`**. I microservizi non sono direttamente raggiungibili dall'esterno.
>
> **Nota:** `identity-common` non compare in tabella perche' non e' un servizio: e' la libreria Maven condivisa (validazione JWT downstream), senza container e senza porta.

## Health Check

Ogni microservizio espone l'endpoint `/actuator/health` di Spring Boot Actuator (verifica database, disco, ping). Il Config Server e' accessibile sulla porta `8888`, mentre per i microservizi interni l'health check e' visibile solo dalla rete Docker interna (es. da config-server). L'API Gateway espone `/actuator/health` come endpoint pubblico (`permitAll`), senza richiedere token; gli altri endpoint attuatori restano autenticati.

---

## Tecnologie utilizzate

- Java 21
- Spring Boot 3.4.1
- Spring Boot Starter WebFlux (API Gateway)
- Spring Web (Microservizi)
- Spring Data JPA + Hibernate
- Hibernate Envers (audit delle entita' `book`, `members`, `loans`)
- MongoDB (eventi di sicurezza login/access-denied; URI configurabile con `MONGODB_URI`)
- Spring Security (tutti i microservizi: CORS ristretto, CSRF disabilitato)
- Spring Cloud Config (Config Server + Client)
- Spring Retry (config client con fail-fast)
- Spring Cloud Gateway (API Gateway routing + JWT HS256 filter)
- Spring Boot Actuator (health check su tutti i microservizi)
- Spring Validation
- Springdoc OpenAPI 2.8.9
- JUnit 5 + Mockito + AssertJ (test)
- MySQL 8 (containerizzato)
- Flyway (migrazioni database)
- Bucket4j (rate limiting sul gateway)
- Lombok
- Maven (struttura multi-modulo)
- logstash-logback-encoder (logging strutturato JSON, Fase D1)
- Docker & Docker Compose

---

## API Gateway (Porta `8080`)

L'**API Gateway** agisce come punto di ingresso unico per tutte le richieste esterne ed esegue il routing dinamico verso i microservizi interni. Inoltre, implementa un filtro di sicurezza che valida token **JWT HS256** firmati con un secret condiviso (`JWT_SECRET`).

### Autenticazione
Tutte le chiamate instradate tramite il Gateway sulla porta `8080` richiedono un token **JWT HS256** valido, trasmesso tramite l'header HTTP `Authorization`:
```http
Authorization: Bearer <jwt>
```

Il token si ottiene da `POST /auth/login` sul servizio auth-service (l'emissione via endpoint di sviluppo `GET /auth/token` e' stata dismessa in Fase B, vedi `TODO.md` B1):

```bash
curl -X POST http://localhost:8080/auth/login
```

Risposta:

```json
{
  "token": "<jwt>",
  "expiresAt": "2026-08-05T12:00:00Z"
}
```

In caso di token mancante, malformato, scaduto o firmato con un secret diverso, il gateway restituisce `401 Unauthorized` con header `WWW-Authenticate: Bearer`.

### Rate Limiting
Il gateway applica un rate limit di **10 richieste ogni 60 secondi** per IP client. Al superamento, restituisce `429 Too Many Requests` con body JSON contenente messaggio esplicativo, `retryAfterSeconds` e `resetTime` (ISO-8601):

```json
{
  "status": 429,
  "error": "Too Many Requests",
  "message": "Rate limit exceeded. Please wait 60 seconds before retrying.",
  "retryAfterSeconds": 60,
  "resetTime": "2026-06-24T08:07:08.997289330Z"
}
```

### Regole di Routing

| Path Sorgente (Gateway) | Destinazione |
|---|---|
| `/book` e `/book/**` | `http://book-service:8081` |
| `/members` e `/members/**` | `http://member-service:8082` |
| `/loans` e `/loans/**` | `http://loan-service:8083` |

### Consultazione revisioni audit

Gli amministratori possono consultare le revisioni Envers delle entita' tramite:

| Endpoint | Revisione |
|---|---|
| `GET /book/{id}/revisions` | Libro |
| `GET /members/{id}/revisions` | Membro |
| `GET /loans/{id}/revisions` | Prestito |

Ogni voce include numero e data della revisione, tipo (`ADD`, `MOD`, `DEL`) e snapshot
dell'entita', compresi i campi di auditing. La cancellazione logica produce una revisione
`MOD` con `deletedAt` valorizzato. Gli endpoint richiedono il ruolo `ADMIN`.

---

## Docker & Docker Compose

L'intero ecosistema puo' essere compilato e avviato tramite Docker. Il database MySQL e' incluso nei servizi Docker.

### Prerequisiti

Prima di avviare, creare il file `.env` nella root del progetto (una copia di `.env.example`):

```bash
cp .env.example .env
```

Il file `.env` contiene le credenziali sensibili (MySQL, secret JWT del gateway e URI MongoDB) ed e' escluso da git.
Il MongoDB indicato da `MONGODB_URI` deve essere raggiungibile da `auth-service` e `api-gateway`.
Il container MongoDB sara' aggiunto in E1; fino ad allora e' necessario fornire un MongoDB esterno.

### Build delle immagini e compilazione jar

Da root del progetto, compila i progetti con Maven e builda i container:

```bash
# Compilazione dei jar
.\mvnw.cmd package -DskipTests

# Build delle immagini docker
docker-compose build
```

### Avvio dei microservizi
Per avviare l'intera architettura:

```bash
docker-compose up -d
```

### Verifica stato dei container

```bash
docker-compose ps
```

Per vedere i log di un servizio (ad esempio l'api-gateway):

```bash
docker-compose logs api-gateway
```

### Configurazione centralizzata

Il servizio **Config Server** (porta `8888`) centralizza la configurazione di tutti i microservizi. I file YAML si trovano in `config-repo/` e sono montati come volume nel container config-server per aggiornamenti senza rebuild.

Ogni microservizio carica la configurazione all'avvio tramite `spring.config.import=configserver:http://config-server:8888` con retry automatico (fail-fast, max 10 tentativi).

La configurazione condivisa (`config-repo/application.yml`) include:
- `ddl-auto: validate` per Hibernate
- `validate-on-migrate: false` per Flyway (aggiornamenti checksum manuali)
- logging `WARN` e Swagger disabilitato
- Parametri SSL MySQL (useSSL=false, allowPublicKeyRetrieval=true) via HikariCP properties

### Stop & Cleanup

```bash
docker-compose down
# Per rimuovere anche i volumi (database compreso):
docker-compose down -v
```

---

## Auth Service (Porta interna `8084`)

Microservizio di identita': emette, rinnova e revoca i token JWT usati dal resto dell'ecosistema. Espone solo chiamate `POST` e risponde con `Cache-Control: no-store` (un token in cache e' una sessione regalata).

### Endpoints

| Metodo | Endpoint | Descrizione |
|---|---|---|
| POST | `/auth/login` | `username` + `password` → coppia access/refresh |
| POST | `/auth/refresh` | `refreshToken` → nuova coppia (rotazione del refresh) |
| POST | `/auth/logout` | Revoca l'access token in `Authorization` e, se presente, il refresh nel body (`204`, idempotente) |

Risposta di login e refresh:

```json
{
  "accessToken": "<jwt>",
  "refreshToken": "<jwt>",
  "tokenType": "Bearer",
  "expiresIn": 900
}
```

L'access token dura 15 minuti e porta i claim `sub` (username), `roles`, `jti` e `uid`; il refresh token dura 7 giorni e ha un `jti` distinto, senza ruoli.

Errori nel formato `{code, message}`: `400 VALIDATION_ERROR`, `401 INVALID_CREDENTIALS`, `401 INVALID_TOKEN`, `401 TOKEN_REUSE_DETECTED`, `401 MISSING_ACCESS_TOKEN`.

> Gli endpoint sono raggiungibili sulla rete interna Docker; l'instradamento pubblico dal gateway e' previsto in Fase B (B1).

---

## Book Service (Porta interna `8081` / Gateway `8080`)

Microservizio dedicato alla gestione del catalogo libri.

### Endpoints (tramite Gateway `8080` con Auth Header)

| Metodo | Endpoint | Descrizione |
|---|---|---|
| GET | `/book` | Lista libri; `?includeDeleted=true` per ADMIN |
| GET | `/book/{id}` | Libro per ID; `?includeDeleted=true` per ADMIN |
| GET | `/book/search` | Ricerca per titolo e/o autore (es. `?title=1984`); `includeDeleted=true` per ADMIN |
| POST | `/book` | Crea libro |
| PUT | `/book/{id}` | Aggiorna libro |
| PATCH | `/book/{id}` | Aggiornamento parziale (con `BookPatchDTO` validato) |
| DELETE | `/book/{id}` | Elimina logicamente; `409 Conflict` se ci sono prestiti attivi |

---

## Member Service (Porta interna `8082` / Gateway `8080`)

Microservizio dedicato alla gestione degli utenti iscritti alla biblioteca.

### Endpoints (tramite Gateway `8080` con Auth Header)

| Metodo | Endpoint | Descrizione |
|---|---|---|
| GET | `/members` | Lista membri; `?includeDeleted=true` per ADMIN |
| GET | `/members/{id}` | Membro per ID; `?includeDeleted=true` per ADMIN |
| POST | `/members` | Crea membro (firstName, lastName, city, phone) |
| PUT | `/members/{id}` | Aggiorna membro |
| DELETE | `/members/{id}` | Elimina logicamente |

---

## Loan Service (Porta interna `8083` / Gateway `8080`)

Microservizio dedicato alla gestione dei prestiti. Interagisce internamente via REST con Book Service e Member Service per validare e arricchire i dati dei prestiti.

### Endpoints (tramite Gateway `8080` con Auth Header)

| Metodo | Endpoint | Descrizione |
|---|---|---|
| GET | `/loans` | Lista prestiti; `?includeDeleted=true` per ADMIN |
| GET | `/loans/{id}` | Prestito per ID; `?includeDeleted=true` per ADMIN |
| GET | `/loans/details` | Lista prestiti arricchiti con dettagli libro e membro; `includeDeleted=true` per ADMIN |
| GET | `/loans/details/{id}` | Dettaglio singolo prestito arricchito; `?includeDeleted=true` per ADMIN |
| GET | `/loans/active/{bookId}` | Controllo interno dei prestiti attivi per il Book Service (ADMIN) |
| POST | `/loans` | Crea prestiti (multipli: `memberId` + `bookIds`) |
| PATCH | `/loans/{id}/return` | Restituisce libro (imposta returnDate) |
| DELETE | `/loans/{id}` | Elimina logicamente |

Per tutti e tre i servizi i record eliminati logicamente sono esclusi dalle letture predefinite.
I membri e i libri eliminati non possono essere selezionati per nuovi prestiti.

---

> **Nota:** Il branch `backup` funge da backup snapshot allineato a `prod` e `dev`.

---

## Struttura progetto

```
Library-Microservice-Architecture/
├── pom.xml                    (parent multi-modulo)
├── docker-compose.yml         (configurazione orchestratore docker)
├── .env.example               (template variabili d'ambiente)
├── mysql/
│   └── init.sql               (script inizializzazione database)
├── config-repo/               (configurazione centralizzata YAML)
│   ├── application.yml        (condivisa tra tutti i servizi)
│   ├── api-gateway.yml
│   ├── auth-service.yml
│   ├── book-service.yml
│   ├── member-service.yml
│   └── loan-service.yml
├── config-server/             (Config Server)
│   ├── Dockerfile
│   └── src/main/
├── api-gateway/               (API Gateway del sistema)
│   ├── Dockerfile
│   └── src/main/
├── identity-common/           (libreria condivisa: validazione JWT)
│   └── src/
├── audit-common/              (libreria condivisa: entity di audit e colonne temporali)
│   └── src/
├── security-audit/             (libreria condivisa: eventi di sicurezza su MongoDB)
│   └── src/
├── auth-service/              (Identita': login, refresh, logout)
│   ├── Dockerfile
│   └── src/main/
├── book-service/              (Catalogo libri)
│   ├── Dockerfile
│   └── src/main/
├── member-service/            (Gestione iscritti)
│   ├── Dockerfile
│   └── src/main/
├── loan-service/              (Gestione prestiti)
│   ├── Dockerfile
│   └── src/main/
└── postman/                   (collection e test manuali)
```

---

## Agenti di automazione

Il progetto usa agenti OpenCode di progetto (cartella `.opencode/agents/`) per automatizzare le procedure ripetute a ogni fase. Sono introdotti a fine Fase A e usati da Fase B in poi.

| Agente | Scopo | Quando usarlo |
|---|---|---|
| `orchestratore` | Agente principale impostato come `default_agent` in `.opencode/opencode.jsonc`: sceglie il subagent giusto in base alla richiesta e ne riassume il report | All'apertura della sessione, descrivendo il problema |
| `phase-review` | Verifica i criteri di accettazione della fase corrente (compile, test, endpoint, migrazioni) e l'allineamento di `README.md`/`TODO.md`/OpenAPI con il repository; propone aggiornamenti senza applicarli | Fine di ogni fase |
| `test-runner` | Esegue `.\mvnw.cmd test` sul modulo o sull'intero reactor, riassume fallimenti e flaky test | Prima di ogni commit/merge |
| `api-contract` | Confronta i controller con la collection `postman/` e l'OpenAPI, segnalando drift su route/metodi/status/payload | Dopo modifiche agli endpoint |
| `migration-guard` | Valida le migrazioni Flyway (numerazione, coerenza con le entity JPA, `ddl-auto: validate`) | Prima del commit di una migrazione |
| `security-review` | Controlla `permitAll`, validazione JWT, secret fuori dal repo, header/CORS e dipendenze vulnerabili | Prima di un merge in `dev` |
| `release` | Propone, senza eseguire, il flusso di `VERSIONING.md` (feature → dev → prod, tag, backup); le operazioni git restano manuali | Solo dopo H2–H4 |

I sei subagent sono richiamabili anche con i comandi slash di `.opencode/commands/`: `/test`, `/fase`, `/contratto`, `/migrazione`, `/sicurezza`, `/rilascio`. Ogni comando lancia l'agente corrispondente in background e gli passa `$ARGUMENTS` (modulo, fase, endpoint o altro contesto).

> Gli agenti **propongono** modifiche e report; non spuntano checkbox né fanno merge automaticamente. La configurazione sara' versionata in `.opencode/` e documentata in `AGENTS.md`.
>
> **Stato:** agenti A+1-A+8 e `orchestratore` presenti in `.opencode/agents/`, `default_agent` configurato, sei comandi slash in `.opencode/commands/` e `AGENTS.md` aggiornato; le checkbox A+1-A+8 sono state spuntate a cura dell'utente al completamento della Fase A+.

---

## Test

La suite usa **JUnit 5 + Mockito + AssertJ** con Spring Boot Test (`MockMvc` per i servizi servlet, `WebTestClient` per il gateway reattivo, `@DataJpaTest` su H2 per la persistenza).

| Modulo | Cosa copre |
|---|---|
| `auth-service` | Generazione/validazione JWT, encoding BCrypt, login valido e non valido, refresh con rotazione, revoca `jti`, contratto HTTP |
| `identity-common` | Parsing e validazione del token nei servizi downstream |
| `api-gateway` | Autorizzazione B6: 401 senza token e con token scaduto, 403 con ruolo insufficiente, 200 con ruolo corretto |
| `book-service`, `member-service`, `loan-service` | Pattern di resilienza (rate limiter, bulkhead, circuit breaker) |

### Esecuzione

```bash
# Intero reactor
.\mvnw.cmd test

# Un modulo con le sue dipendenze (es. auth-service + identity-common)
.\mvnw.cmd -pl auth-service -am test

# Una singola classe di test
.\mvnw.cmd -pl auth-service -am test "-Dtest=AuthServiceTest" "-Dsurefire.failIfNoSpecifiedTests=false"
```

> Su PowerShell gli argomenti `-D` vanno **quotati**: senza virgolette la shell spezza `-Dsurefire...` in due token e Maven risponde con `Unknown lifecycle phase`.

### Configurazione di test

`auth-service/src/test/resources/` isola i test dall'infrastruttura: il Config Server e' disattivato (`spring.config.import=`, `spring.cloud.config.enabled=false`) e il database e' H2 in memoria con Flyway disabilitato e `ddl-auto: create-drop`. Il contratto `security.jwt` (issuer, secret, TTL) e' dichiarato in `application-test.yml`, perche' nei test `config-repo/` non esiste.

`api-gateway/src/test/resources/application.yml` disattiva analogamente il Config Server: i test di autorizzazione non caricano `config-repo/` e usano un `JwtProperties` di test con secret e issuer propri.

> Nota ambiente: su JDK successivi al 24 Mockito non riesce a strumentare classi concrete (Byte Buddy si ferma a Java 24). I test usano mock di **interfacce** e oggetti reali per le classi di dominio, quindi girano senza flag JVM aggiuntivi.

---

## Resilienza (Resilience4j)

Il progetto implementa pattern di resilienza tramite **Resilience4j** per gestire guasti e sovraccarico.

### Loan Service — Circuit Breaker + Retry (chiamate outgoing)

Il loan-service chiama via REST book-service e member-service. Su queste chiamate sono applicati:

| Pattern | Configurazione | Effetto |
|---|---|---|
| **Circuit Breaker** | `sliding-window-size=10`, `minimum-number-of-calls=5`, `failure-rate-threshold=50%`, `wait-duration-in-open-state=30s`, `permitted-number-of-calls-in-half-open-state=3` | Dopo il 50% di errori in una finestra di 10 chiamate (minimo 5), il circuito si apre per 30 secondi. In half-open state, 3 chiamate di prova decidono se chiudere o riaprire |
| **Retry** | `max-attempts=3`, `wait-duration=500ms` | Ritenta fino a 3 volte le chiamate che falliscono con `5xx` o `ResourceAccessException` |
| **Time Limiter** | `timeout-duration=4s` | Timeout massimo di 4 secondi per ogni chiamata |

**Ignora 404**: Gli errori `404 Not Found` sono trattati come errori funzionali (`ValidationException`) e NON attivano il circuit breaker.

**Fallback**: In caso di circuito aperto o errori dopo i retry, il servizio restituisce `503 Service Unavailable`.

### Book Service & Member Service — Bulkhead + Rate Limiter (protezione inbound)

I servizi leaf (book-service e member-service) non effettuano chiamate HTTP outgoing. Sono protetti da sovraccarico inbound tramite:

| Pattern | Configurazione | Effetto |
|---|---|---|
| **Bulkhead** (semaforo) | `max-concurrent-calls=10`, `max-wait-duration=500ms` | Limita a 10 le chiamate contemporanee al service layer. L'undicesima chiamata simultanea attende fino a 500ms, poi riceve `503 Bulkhead Full` |
| **Rate Limiter** | `limit-for-period=100`, `limit-refresh-period=1s` | Massimo 100 richieste al secondo. La 101esima riceve `429 Too Many Requests` senza attendere |

### Test sui pattern di resilienza

```bash
# Esegue i test di resilienza per tutti i moduli
.\mvnw.cmd test

# Singoli moduli
.\mvnw.cmd test -pl loan-service
.\mvnw.cmd test -pl book-service
.\mvnw.cmd test -pl member-service
```

---

## Test con Postman (Resilienza)

> **Prerequisito**: I servizi devono essere avviati (tramite `docker-compose up -d`). Tutte le richieste devono passare dal **Gateway sulla porta `8080`** con header:
> ```
> Authorization: Bearer <jwt>
> ```
> Ottieni un JWT con `POST /auth/login` (auth-service) e usalo via gateway; l'endpoint di sviluppo `GET /auth/token` e' stato rimosso.

### Rate Limiter (book-service)

La configurazione di produzione limita a **100 richieste/secondo**. Per testare con Postman:

1. **Riduci temporaneamente il limite** modificando `config-repo/book-service.yml`:
   ```yaml
   ratelimiter:
     instances:
       bookService:
         limit-for-period: 3
   ```
2. **Riavvia book-service**: `docker-compose restart book-service`
3. Invia **5 richieste GET rapide** a `http://localhost:8080/book`
   - Le prime 3 ≈ `200 OK`
   - La 4ª e 5ª ≈ `429 Too Many Requests`
     ```json
     {
       "status": 429,
       "error": "Too Many Requests",
       "message": "Book service is receiving too many requests. Please try again later."
     }
     ```
4. **Ripristina** la configurazione originale e riavvia.

> **Nota**: Con il valore di default `limit-for-period=100` è difficile raggiungere il limite con richieste manuali. Abbassalo per il test.

### Bulkhead (book-service)

Il bulkhead limita le **chiamate concorrenti** (non la frequenza). Con Postman è complesso perché servono richieste **veramente simultanee**.

**Opzione 1 — Usa `curl` (PowerShell/cmd)**:

1. Modifica `config-repo/book-service.yml` per valori piú stretti:
   ```yaml
   bulkhead:
     instances:
       bookService:
         max-concurrent-calls: 2
         max-wait-duration: 0
   ```
2. Riavvia: `docker-compose restart book-service`
3. Esegui in PowerShell:
   ```powershell
   $token = (Invoke-RestMethod -Uri "http://localhost:8080/auth/login").token
   $url = "http://localhost:8080/book"
   $headers = @{ Authorization = "Bearer $token" }
   1..15 | ForEach-Object -Parallel {
       try {
           $r = Invoke-WebRequest -Uri $url -Headers $headers -UseBasicParsing
           Write-Output "OK $($r.StatusCode)"
       } catch {
           Write-Output "ERR $($_.Exception.Response.StatusCode.value__)"
       }
   } -ThrottleLimit 15
   ```
   Dovresti vedere circa 2 `200 OK` e 13 `503` (Bulkhead Full).

**Opzione 2 — Apache Bench**:

```bash
ab -n 15 -c 15 -H "Authorization: Bearer <jwt>" http://localhost:8080/book
```

Con `max-concurrent-calls=2`, circa 13 richieste su 15 riceveranno `503`.

### Circuit Breaker (loan-service)

Il loan-service chiama book-service e member-service per arricchire i dettagli dei prestiti.
Se un servizio downstream non risponde, dopo i retry il circuit breaker si apre e risponde con `503 Service Unavailable`.

**Per testare con Postman o PowerShell**:

1. Assicurati che tutti i servizi siano avviati
2. Fai una GET a `{{baseUrl}}/loans/details` per verificare che funzioni (dovresti ricevere `200` con la lista dei prestiti arricchiti)
3. Ferma book-service:
   ```bash
   docker compose stop book-service
   ```
4. Fai una GET a `{{baseUrl}}/loans/details`:
   - Dopo alcuni tentativi (retry + apertura CB) → `503 Service Unavailable`
   ```json
   {
     "status": 503,
     "error": "SERVICE_UNAVAILABLE",
     "message": "Book service is currently unavailable. Please try again later."
   }
   ```
5. Riavvia book-service:
   ```bash
   docker compose start book-service
   ```
6. Dopo 30 secondi (wait-duration-in-open-state), il CB torna a half-open e poi closed → `200 OK`

> **Nota**: Il circuito si apre dopo 5 fallimenti (minimum-number-of-calls) nel ritentare book-service. Ogni chiamata viene ritentata 3 volte (Retry) prima di considerarla fallita.

---

## Licenza

Vedi il file `LICENSE` nella repository.

---

## Autore

**Davide** — Apulia Library Project
