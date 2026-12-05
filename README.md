# alza36

**alza36** is a microlearning app. You choose a field you want to master (for example *microservices* or
*Kubernetes*), and every morning it sends you a short set of questions about it. When you get something wrong, an AI
tutor explains it in simple words, and **spaced repetition (SM-2)** brings questions back just before you would forget
them, so knowledge sticks with a few minutes a day.

The user interface and content are in Turkish; the code, comments and documentation are in English.

## Features

- **Your own fields:** describe what you want to learn; an AI checks the request and proposes 6–10 topics. Fields are
  private to the user who created them.
- **Placement quiz:** a short quiz sets your starting level per topic.
- **Daily set per field:** a mix of new questions and reviews, with its own notification time, size and on/off switch.
- **AI-generated, AI-verified questions:** one model writes the questions, a second model solves them *without
  seeing the answer*; only questions both agree on reach users.
- **"Explain it simply":** simple or deeper explanations of any answered question, plus follow-up questions to an AI
  tutor.
- **Web Push notifications** (RFC 8291 encryption + VAPID, no third-party push service).
- **Progress:** daily streak, last week and accuracy per field.
- **Installable PWA** (works on the phone home screen) with Google sign-in.
- **AI cost control:** monthly AI credits per user, charged by the real token cost of every LLM call.

## Tech stack

| Part | Technology |
|---|---|
| Backend | Java 21, Spring Boot 3.5, Spring Modulith, Spring AI (Anthropic Claude), Flyway |
| Data and queues | PostgreSQL 16, RabbitMQ 3.13 (with dead-letter queues) |
| Frontend | React 18, TypeScript, Vite, PWA (service worker for push) |
| Tests | JUnit 5, ArchUnit (architecture and code style rules), Vitest |

## Repository layout

```
.
├── backend/              Spring Boot application (REST API, workers, schedulers)
│   ├── src/main/resources/db/migration   Flyway migrations
│   └── config.example.yml                template for local secrets
├── frontend/             React PWA
├── docker-compose.yml    PostgreSQL + RabbitMQ for local development
└── CLAUDE.md / AGENTS.md project code style rules
```

## Quick start

### 1. Try the UI without a backend (demo mode)

Requires Node.js 20+.

```bash
cd frontend
npm install
npm run dev:demo        # opens http://localhost:5173 with sample questions running in the browser
```

### 2. Run the full app locally

Requires Java 21, Maven 3.9+, Node.js 20+ and Docker.

```bash
# 1. Start PostgreSQL and RabbitMQ
docker compose up -d

# 2. Start the backend with the dev profile (in a second terminal)
cd backend
mvn spring-boot:run -Dspring-boot.run.profiles=dev     # http://localhost:8080

# 3. Start the frontend (in a third terminal)
cd frontend
npm install
npm run dev                                             # http://localhost:5173, /api is proxied to :8080
```

Open http://localhost:5173 and sign in with any e-mail address: the dev profile enables a developer sign-in without
Google and uses a fixed session secret. Database migrations run automatically on startup. New users start with no
fields: create your first one from the home screen.

Without further configuration AI, Google sign-in and push notifications are off; the app still runs (question
generation only writes to the log). See [Configuration](#configuration) to turn them on.

RabbitMQ management UI: http://localhost:15672 (`guest` / `guest`, local only).

### Running the tests

```bash
cd backend && mvn verify                    # unit tests + architecture and code style checks
cd frontend && npm test && npm run build    # unit tests, code style check, type check and production build
```

## Configuration

No secrets are stored in this repository. Give them to the backend either as **environment variables** or in a local
file: copy `backend/config.example.yml` to `backend/config/application.yml` (git ignores `backend/config/`) and fill it
in. Spring Boot reads that file automatically when started from the `backend/` directory.

| Variable | Required | Purpose |
|---|---|---|
| `ALZA36_SESSION_SECRET` | outside the dev profile | Signs session tokens; at least 32 random characters. The app does not start without it. |
| `ALZA36_CHAT_MODEL` | no | `anthropic` turns AI on; default `none` (AI off). |
| `ANTHROPIC_API_KEY` | with AI on | Anthropic API key. |
| `GOOGLE_CLIENT_ID` | no | OAuth client id (web) for Google sign-in; empty turns Google sign-in off. |
| `ALZA36_VAPID_PUBLIC_KEY`, `ALZA36_VAPID_PRIVATE_KEY` | no | Web Push key pair; empty turns push off. |
| `ALZA36_VAPID_SUBJECT` | no | Contact for push services, e.g. `mailto:you@example.com`. |
| `ALZA36_DB_URL`, `ALZA36_DB_USER`, `ALZA36_DB_PASSWORD` | no | PostgreSQL connection; defaults match `docker-compose.yml`. |
| `ALZA36_RABBITMQ_HOST`, `ALZA36_RABBITMQ_PORT`, `ALZA36_RABBITMQ_USER`, `ALZA36_RABBITMQ_PASSWORD` | no | RabbitMQ connection; defaults match `docker-compose.yml`. |
| `ALZA36_API` (frontend) | no | Backend address for `npm run dev`; default `http://localhost:8080`. |

The defaults for the database and RabbitMQ are local development credentials only; set real ones in any shared
environment. Other settings (models, quotas, credit prices, daily set mix) are in
`backend/src/main/resources/application.yml`.

### Enabling AI

```bash
export ALZA36_CHAT_MODEL=anthropic
export ANTHROPIC_API_KEY=sk-ant-...        # your own key, never commit it
mvn spring-boot:run -Dspring-boot.run.profiles=dev
```

Models are set in `application.yml` under `alza36.generation` (`writer`, `verifier`), `alza36.tutoring.tutor` and
`alza36.curation.designer`. Using a different model for the writer and the verifier is deliberate: two models are
less likely to make the same mistake. The code depends only on Spring AI's `ChatModel` abstraction; switching
providers only needs a different starter in the pom.

Reviewing rejected questions is the best way to improve the prompts:

```sql
SELECT prompt, review_note FROM question WHERE status = 'REJECTED' ORDER BY created_at DESC;
```

### Enabling Google sign-in

1. [Google Cloud Console](https://console.cloud.google.com/apis/credentials) > Credentials > Create OAuth client ID >
   **Web application**.
2. Add the app's address to "Authorized JavaScript origins": `http://localhost:5173` in development,
   `https://your-domain` in production.
3. Give the client id to the backend: `export GOOGLE_CLIENT_ID=1234567890-abc.apps.googleusercontent.com`.

### Enabling push notifications

Without keys push is off and the backend logs a ready-to-use new key pair on startup. Generate it once and keep it:
changing the keys invalidates every stored subscription and users have to turn notifications on again.

```bash
export ALZA36_VAPID_PUBLIC_KEY=B...      # from the log line
export ALZA36_VAPID_PRIVATE_KEY=...      # keep it secret
export ALZA36_VAPID_SUBJECT=mailto:you@example.com
```

The service worker only runs in the built frontend, so use `npm run build && npm run preview` to try notifications.
Browsers only allow push over HTTPS or on `localhost`; trying it on a phone needs the app served over HTTPS.

### Trying the API with curl

```bash
# Developer sign-in (dev profile): get a token
T=$(curl -s -H "Content-Type: application/json" -d '{"email":"demo@alza36.local"}' \
  localhost:8080/api/auth/dev | python3 -c 'import sys,json;print(json.load(sys.stdin)["token"])')

curl -s -H "Authorization: Bearer $T" localhost:8080/api/me
curl -s -H "Authorization: Bearer $T" localhost:8080/api/my-fields
curl -s -H "Authorization: Bearer $T" localhost:8080/api/credits
```

## Architecture

A single application (Spring Boot 3.5) with RabbitMQ for job queues. Code is laid out by layer first, then by
feature; a feature's controller, model and service live in sub-packages of the same name (e.g. `api/learning`,
`model/learning`, `service/learning`).

```
com.alza36
├── api            REST controllers (HTTP only: validation, calling a service)
│   └── catalog, credit, curation, learning, notification, tutoring, user
├── model          records, enums, events and queue messages (Question, DailySet, QuestionPoolLow, …)
│   └── catalog, credit, curation, generation, learning, notification, tutoring, user
├── service        business logic
│   ├── catalog        questions and topics: reading (QuestionCatalog), status changes (QuestionLifecycle), editing fields (FieldEditor), generation lock
│   ├── credit         monthly AI credits per user; every LLM call is charged by its real token cost
│   ├── learning       topic selection, placement quiz, daily set and settings per field, answers, SM-2, progress and streaks
│   ├── tutoring       "Explain": simple/deeper explanations, follow-up questions, daily quota
│   ├── curation       users requesting their own field or replacing a topic: the AI checks the request
│   ├── generation     AI question generation and verification ── RabbitMQ: question.generate, question.verify
│   ├── notification   morning notifications ── RabbitMQ: notification.send
│   ├── user           Google sign-in, accounts, "today" in the user's time zone
│   └── <feature>/internal   repositories, config, LLM details (only that feature's services use them)
└── shared         job queue, web helpers, error types, messages, AI client (knows no feature)
```

`ArchitectureTests` keeps this layout: dependencies only go `api → service → model`, `internal` packages are only
used by their own feature, SQL lives only in `@Repository` classes, features have no cycles, and `shared` depends on
no layer. `CodeStyleTests` (backend) and `codeStyle.test.ts` (frontend) keep the code style below.

### Code style

The full rules are in [CLAUDE.md](CLAUDE.md). In short:

- **English comments** everywhere (code, tests, config). Applied migrations (`V1`–`V8`) are history and stay as
  they are (some of them still have Turkish comments).
- **No hard-coded values in code.** Backend values are `private static final` constants. Texts sent to users come
  from the `ErrorMessage` enum, developer-facing texts (logs, internal errors) from `LogMessage`. SQL stays inline in
  repositories.
- **No display text in frontend code.** Every text on screen lives in `frontend/src/i18n/tr.ts`; components use
  `t.…`. Adding a language means adding one file with the same keys.

### Code rules

- **Single responsibility:** reading and changing state are separate classes (e.g. `QuestionCatalog` /
  `QuestionLifecycle`). Repositories are split by table group.
- **Dependency inversion:** features know `JobPublisher`, not RabbitMQ, and Spring AI's `ChatModel`, not Anthropic.
  AI-dependent parts sit behind interfaces (`QuestionGenerator`, `QuestionVerifier`, `Tutor`); with AI off a "null
  object" implementation is wired instead.
- **In one place:** answer comparison `AnswerText`, the user's identity `CurrentUser` (from the session token,
  `CurrentUserArgumentResolver`), "today" `UserCalendar`, LLM settings `ModelSettings`, HTTP error mapping
  `ApiExceptionHandler`.
- **Errors:** services throw meaningful exceptions (`NotFoundException`, `ConflictException`,
  `LimitExceededException`, `FeatureUnavailableException`), each carrying an `ErrorMessage`. Controllers do not catch
  errors; responses are ProblemDetail with the text in `detail` and the `ErrorMessage` name in `code`, which the
  frontend translates.
- **Idempotent jobs:** queue messages and answers can arrive twice. Status changes require the previous status, and a
  second answer to the same question on the same day is blocked by a database constraint.
- **Pure logic without Spring:** SM-2, set mixing, the structural check, the blind comparison, quotas and prompt texts
  are plain Java with unit tests.

### Flows

**Sign-in (user)**
1. The sign-in screen asks `GET /api/auth/options` which methods are enabled. The Google button is drawn by Google's
   own script (Google Identity Services).
2. The ID token from Google arrives at `POST /api/auth/google`. `GoogleIdTokens` checks the signature against Google's
   public keys, `aud` against our client id, the expiry, and that the e-mail is verified.
3. The account is found or created by Google's permanent id (`google_sub`). On the first sign-in the time zone comes
   from the browser.
4. The backend issues its own session token (`SessionTokens`, an HS256-signed JWT valid for 30 days). The frontend
   stores it and sends it with every request as `Authorization: Bearer`. A 401 ends the session and shows the sign-in
   screen.
5. In the dev profile `POST /api/auth/dev` signs in with just an e-mail, without Google (`alza36.auth.dev-login`).

**Fields are private**
The app ships with no fields. A new user starts empty and creates their first field. Only the creator sees a field
and can select its topics (`field.created_by`); user queries in `TopicDirectory` always require the owner.

**A morning notification per field**
1. Each field has its own settings (`field_subscription`): notifications on/off, time, questions per day. The row is
   created when the user selects at least one topic of the field and deleted when the last one is dropped.
2. Every 5 minutes (`alza36.notification.interval-minutes`) `NotificationScheduler` queues a `notification.send` job
   for every (user, field) whose notification time has come in the user's time zone, unless that field's set for
   today is already completed.
3. `NotificationWorker` prepares the field's set and sends a push to each of the user's devices: the title is the
   field name, clicking opens `#/alan/{id}`. Each field has its own tag, so two fields do not replace each other.
4. `WebPushSender` encrypts the content with the browser's key (`WebPushEncryption`, RFC 8291; tested with the RFC
   example), signs the request with VAPID (RFC 8292) and sends it to the subscription's address. A 404/410 from the
   push service deletes the subscription. A send error does not fail the job, otherwise a retry would notify the
   other devices twice.
5. Subscription addresses come from the browser, so requests only go to known push services (Google, Apple, Mozilla,
   Microsoft) over HTTPS (`PushEndpoints`).
6. In the frontend the home screen asks for permission and subscribes the device (`push.ts`). On iPhone the app must
   be added to the home screen first; the screen says so. Sign-out deletes the device's subscription, sign-in links it
   to that account.

**Requesting your own field (curation)**
1. The user types a field (`POST /api/field-proposals`). Three requests per day.
2. The AI assesses the request: rejected if harmful or not about learning, the existing field if the user already has
   one, otherwise a new field with 6-10 topics. The request text is fenced as data in the prompt.
3. `FieldDesignCheck` checks the output against rules (name length, 4-12 distinct topics); even if the AI says "new",
   a field with the same slug the user already has counts as existing.
4. The proposal is stored on the server. Accepting it (`POST /api/field-proposals/{id}/accept`) uses the stored
   proposal, not text from the client; the user can only choose among its topics.
5. A new field belongs only to that user, the user subscribes to its topics and generation starts at once. If an
   existing field was chosen, the user goes to the placement quiz.

**When the question pool runs low (AI generation)**
1. While creating a set, if a topic has fewer than 10 unseen questions, `QuestionPoolLow` is published.
2. The event is written to the Modulith outbox table. `GenerationRequests` takes the topic lock (at most one request
   per 30 minutes) and queues a `question.generate` job.
3. `GenerationWorker` asks the LLM for 10 questions. Existing questions are added to the prompt as "do not repeat".
4. **Structural check** (`QuestionValidator`, free): 4 options? Is the answer one of them? Duplicate options? The
   options of valid questions are shuffled, because LLMs tend to put the correct answer in certain positions. Then
   they are saved as `DRAFT`.
5. A separate `question.verify` job is queued for each draft.
6. **Blind verification** (`LlmQuestionVerifier`): another model solves the question without seeing the answer. If
   the answers match and the question is not ambiguous it becomes `VERIFIED`, otherwise `REJECTED`; the reason goes to
   `review_note`.
7. Only `VERIFIED` questions reach users.

`StaleDraftSweeper` re-queues stuck drafts every hour and rejects those older than 24 hours, so a question that keeps
failing does not keep costing money.

**Topic selection and the placement quiz**
1. A user with no field sees "Add your first field". With a field but no topic, topic selection comes
   (`GET /api/fields`, `PUT /api/subscriptions`). Newly selected topics start as "waiting for the placement quiz"; if
   their stock is low, generation is requested at once.
2. The quiz has at most 10 questions: one easy (2) and one hard (4) per topic if there is room, one medium (3) each
   with many topics (`PlacementPlan`).
3. Each answer is evidence: correct at difficulty d → level ≥ d, wrong → level < d. The level that contradicts the
   evidence least wins (`PlacementScorer`). "I don't know" counts as wrong so guesses do not distort the level.
4. Quiz answers are saved like normal answers: grading stays in one place and the questions seen join the review
   schedule.
5. Topics without questions start at the default level (2). Leaving a topic also stops its reviews.

**Explain (tutoring)**
1. After answering, the user presses "Explain it simply". No explanation for unanswered questions (409).
2. Explanations are cached by (question, depth, the user's answer); otherwise the LLM writes one and it is saved.
   Users who answered wrongly also learn why the option they chose is tempting but wrong.
3. "Go deeper": a real-system example, a short code/flow sample, a common mistake.
4. Follow-up questions are personal and send the last 20 messages as context. Default allowance 15 per day
   (`alza36.tutoring.daily-follow-ups`). No allowance is used if the LLM does not answer.

**Editing a field and replacing a topic**
1. The owner can delete a field (`DELETE /api/fields/{id}`) or a single topic (`DELETE /api/topics/{id}`); the last
   topic of a field stays. `FieldEditor` publishes `TopicContentDeleting`, and every feature removes its own rows
   (answers, reviews, explanations, selections) in the same transaction.
2. Replacing a topic (`PUT /api/topics/{id}`) is checked by the AI first (`TopicChecker`): the new subject must belong
   to the field and must not duplicate another topic, so a field cannot be turned into something unrelated. Ten
   changes per day (`alza36.curation.daily-topic-changes`); rejected requests count too.

**Reporting a wrong question**
A user can report a question (`POST /api/questions/{id}/flag`), once per question. When three different users have
reported a verified question it becomes `FLAGGED` and is no longer shown.

**AI credits**
Every account has a plan (`free` by default) with a monthly credit allowance (`alza36.credits.plans`). Every LLM call
is recorded in `ai_usage` with its token counts and real cost in US dollars (`alza36.credits.prices`); one credit is
$0.001. Calls the user starts are refused when the month's credits run out. `GET /api/credits` returns the balance.

**Progress**
`GET /api/progress` returns the daily streak (consecutive days with at least one answer), the last week and accuracy
per field; the frontend shows them on the progress screen.

Every queue retries 3 times; after that the message lands in `<queue>.dlq`.

### Security

**Prompt injection.** Every LLM call runs on the server. No fencing can rule injection out completely, so the design
limits what a successful one can do:

- Everything that comes from a user, or that an LLM wrote from a user's request (field and topic names, questions),
  enters a prompt through `PromptFence`: wrapped in a tag, with angle brackets and invisible/control characters
  neutralised, so it cannot close its tag or hide instructions. Every system prompt says tagged text is data.
- User input is short (field request 80, topic request 100, tutor message 500 characters).
- LLM output is never trusted: structured answers are checked by code (`FieldDesignCheck`, `TopicVerdictCheck`,
  `QuestionValidator`, blind verification), and the verifier rejects questions that contain instructions.
- The tutor stays in its role (only the current question; other requests are declined). Each request carries a
  random canary, and `TutorReplyGuard` replaces any reply that contains it or quotes eight consecutive words of the
  instructions.
- Fields are private, so an injection only reaches the user who typed it; every user-started call costs that user's
  AI credits and daily allowances.

**Web.** The production build ships a strict Content Security Policy (only the app's own origin; no inline scripts,
no plugins). Fonts are bundled, so no third-party requests are made. API responses carry `no-store`,
`nosniff`, `frame-ancestors 'none'` and `no-referrer` (`SecurityHeadersFilter`). React escapes all LLM output; no
HTML from the server is rendered.

### Spaced repetition (SM-2)

For correct answers the intervals grow 1 → 6 → 15 → ... days. A wrong answer brings the question back the next day.
The daily set mixes 40% new questions and 60% reviews; if one side runs short, the other fills the gap.

## Frontend

React 18 + Vite + TypeScript, installable as a PWA (can be added to the home screen; the service worker handles push
notifications). Display texts live in `src/i18n/tr.ts`; adding a language means adding one file with the same keys.

```bash
cd frontend
npm run dev         # with the real backend: /api is proxied to localhost:8080 (change with ALZA36_API)
npm run dev:demo    # without a backend, with sample questions
npm test            # unit tests, including the code style check
npm run build       # production build: dist/
npm run build:demo  # single-file demo: dist-demo/index.html
```

`src/api/index.ts` picks the real API (`http.ts`) or the in-browser sample (`demo.ts`) depending on the mode.

## Status

| Part | Status |
|---|---|
| Database schema, migrations | Done |
| SM-2 review algorithm, set mixing | Done, tested |
| Daily set and answer API | Done |
| RabbitMQ queues, DLQ, workers | Done |
| AI question generation + structural check + blind AI verification | Done, enabled with `ALZA36_CHAT_MODEL=anthropic` |
| Web Push sending (RFC 8291 encryption, VAPID) | Done; encryption tested with the RFC example |
| Google sign-in, session token | Done; e-mail sign-in in the dev profile |
| Private fields, requesting your own field with AI | Done |
| Editing fields, replacing topics with an AI check | Done |
| Topic selection and placement quiz | Done |
| "Explain": explanations, follow-ups, quota | Done |
| Reporting wrong questions | Done |
| Monthly AI credits per user | Done (one `free` plan; no payments yet) |
| Progress screen: streak, week, accuracy | Done |
| React PWA frontend, translatable UI (Turkish) | Done |
| AI grading of open-ended answers | Not started |
| Deployment (server) | Not started |

## License

Copyright (c) 2026 Melek Pazarbaşı. All rights reserved.

This repository is public for viewing only. It is **not** open source: no permission is granted to use, copy,
modify, distribute or sell any part of it without prior written permission. See [LICENSE](LICENSE).
