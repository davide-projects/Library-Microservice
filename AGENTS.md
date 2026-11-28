# AGENTS.md — Istruzioni di progetto

Questo file vale per tutti gli agenti OpenCode che lavorano in questo repository. Lo stato delle fasi e in `TODO.md`, il flusso git e in `VERSIONING.md`, architettura e comandi sono in `README.MD`: qui non vengono duplicati.

## Principi

- Si modifica il codice solo su richiesta esplicita. Il lavoro resta modulare: layer separati, nessuna logica di business nei controller, nessuna dipendenza JPA ai confini delle porte, nessun token o password nei log.
- Le operazioni git sono manuali e appartengono all'utente: gli agenti non fanno commit, merge, tag o push.
- Gli agenti **propongono** report e correzioni; non spuntano checkbox in `TODO.md` e non applicano modifiche senza conferma.
- Un controllo non eseguibile si dichiara `NON VERIFICABILE`: non si dà per buono cio' che non e' stato verificato.
- I secret restano fuori dal repo: solo placeholder nei file tracciati, valori reali in `.env` o variabili d'ambiente. Il valore non va mai stampato.

## Agenti di progetto

Le definizioni stanno in `.opencode/agents/*.md`. Sono agenti `subagent`: si attivano su richiesta, non in automatico. Ognuno ha una sola responsabilita'.

| Agente | Scopo | Quando invocarlo | Limite |
|---|---|---|---|
| `phase-review` | Verifica i criteri di accettazione della fase corrente e propone le checkbox | Fine di ogni fase | Sola lettura; non spunta nulla |
| `test-runner` | Esegue Maven e riassume fallimenti e test flaky | Prima di commit o merge | Solo `mvnw`; niente git |
| `api-contract` | Confronta controller, collection Postman ed OpenAPI | Dopo modifiche agli endpoint | Sola lettura; non inventa la spec |
| `migration-guard` | Valida numerazione, coerenza JPA e `ddl-auto` | Prima di una migrazione | Sola lettura; non riscrive migration |
| `security-review` | Controlla autorizzazioni, JWT, secret, CORS e dipendenze | Prima di un merge in `dev` | Emette un verdetto, non fa merge |
| `release` | Propone la sequenza git di rilascio | Solo con i gate H2-H4 superati | Proposal-only; git resta manuale |

## Invocazione

Chiedere all'agente principale, per esempio: "usa `test-runner` sul modulo auth-service". OpenCode deve essere avviato con la cartella del repository come Location: con un servizio condiviso partito da un'altra cartella gli agenti di progetto non compaiono. Non esistono ancora comandi slash dedicati; la loro aggiunta e' eventuale.

## Riferimenti

- Fasi e stato dei task: `TODO.md`
- Flusso git, messaggi di commit e release: `VERSIONING.md`
- Architettura, endpoint, test e struttura del repo: `README.MD`
