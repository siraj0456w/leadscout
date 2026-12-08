# LeadScout: AI lead finder for local businesses

LeadScout helps freelancers and agencies find local businesses that need what they sell. You type a business type and a city (for example, *dental clinics in Hyderabad*). The app finds real businesses through the official Google Places API, **scores each one 0–100 with a plain-English reason**, and **drafts a personalised outreach message**. You can then track each lead from New → Contacted → Replied → Won.

> **Live demo:** _add your Vercel link here_ · **Demo video:** _add your 2-min video link here_

![screenshot](docs/screenshot.png)

## Features

- **Find businesses** with Google Places API (New) Text Search. Uses official, public business listings only; no scraping and no personal data.
- **Explainable lead scoring.** A transparent rule-based score (demand from reviews, quality from rating, gaps in online presence) is always computed. Gemini AI then refines it and writes the reason. All leads from one search are scored in **one batched AI call** so the app stays within free-tier rate limits.
- **AI outreach drafts** that mention something specific about each business, with a template fallback if AI is unavailable.
- **Pipeline tracking** with status filters, "hot only" view and search.
- **CSV export**, protected against spreadsheet formula injection.
- **Demo mode.** With no API keys the app generates fictional sample businesses, so anyone can try it instantly.
- **Cost protection:** a hard daily cap on Places API calls (`PLACES_DAILY_LIMIT`), and no duplicate businesses saved across searches.

## Tech stack

| Layer | Tech |
|---|---|
| Frontend | React 18, Vite, plain CSS (responsive) |
| Backend | Java 17, Spring Boot 3.4 (Web, Data JPA, Validation), `RestClient` |
| Database | PostgreSQL (Neon) in production, H2 locally |
| External APIs | Google Places API (New), Google Gemini API |
| Testing | JUnit 5, AssertJ, MockMvc integration test |
| Deploy | Vercel (frontend), Render via Docker (backend), Neon (database) |

## Architecture

```
React (Vercel)  ──REST/JSON──►  Spring Boot API (Render)
                                   ├── PlacesClient ──► Google Places API (or DemoPlacesClient)
                                   ├── ScoringService ─► rules + Gemini (one batched call)
                                   ├── OutreachService ► Gemini (or template fallback)
                                   └── JPA ──► PostgreSQL (Neon)
```

Key design choices worth knowing for interviews:
- `PlacesClient` is an **interface** with two implementations (Google and Demo), chosen at startup based on configuration. This is the Strategy pattern, and it also makes testing easy.
- **AI is optional and never a single point of failure.** Every AI call falls back to rules or templates.
- **Upsert by `placeId`** prevents duplicate leads when the same search is run twice.

### API

| Method | Endpoint | What it does |
|---|---|---|
| GET | `/api/health` | Shows demo/live mode and whether AI is on |
| POST | `/api/searches` | `{businessType, city, offering}`: find, save and score leads |
| GET | `/api/leads?status=` | List leads, highest score first |
| PATCH | `/api/leads/{id}/status` | `{status}`: NEW, CONTACTED, REPLIED, WON, LOST |
| POST | `/api/leads/{id}/outreach` | `{senderName}`: draft a message |
| PATCH | `/api/leads/{id}/outreach` | `{message}`: save your edits |
| DELETE | `/api/leads/{id}` | Remove a lead |
| GET | `/api/leads/export.csv` | Download leads as CSV |

---

## Run it locally (about 5 minutes)

**You need:** Java 17+, Maven 3.9+ (or IntelliJ IDEA, which includes Maven), Node 18+.

### 1. Backend

```bash
cd backend
mvn spring-boot:run
```

It starts on http://localhost:8080 in **demo mode** with an H2 database, with no setup needed. Check http://localhost:8080/api/health.

Run the tests:

```bash
mvn test
```

### 2. Frontend

```bash
cd frontend
cp .env.example .env      # on Windows: copy .env.example .env
npm install
npm run dev
```

Open http://localhost:5173 and search for *dental clinics* in *Hyderabad*.

### 3. Turn on real data and AI (optional)

Set these environment variables before starting the backend:

```bash
export GOOGLE_PLACES_API_KEY=your_places_key
export GEMINI_API_KEY=your_gemini_key
mvn spring-boot:run
```

On Windows PowerShell use `$env:GOOGLE_PLACES_API_KEY="your_key"` instead of `export`.

- **Google Places key:** Google Cloud Console → create a project → enable **Places API (New)** → Credentials → Create API key. Billing must be enabled, but there is a monthly free usage allowance per SKU.
- **Gemini key:** https://aistudio.google.com → Get API key (free tier available).

---

## Deploy for free

### 1. Database: Neon
1. Create a free project at https://neon.tech.
2. Copy the connection details. You need a **JDBC URL**, for example:
   `jdbc:postgresql://ep-xxx.ap-southeast-1.aws.neon.tech/neondb?sslmode=require`
   plus the username and password.

(Use Neon rather than Render's free Postgres, which expires after 30 days.)

### 2. Backend: Render
1. Push this repo to GitHub.
2. On https://render.com: **New → Web Service** → connect the repo.
3. Root directory: `backend` · Runtime: **Docker** · Instance type: **Free**.
4. Add environment variables:

| Key | Value |
|---|---|
| `DB_URL` | your Neon JDBC URL |
| `DB_USERNAME` | Neon user |
| `DB_PASSWORD` | Neon password |
| `GOOGLE_PLACES_API_KEY` | your key (optional) |
| `GEMINI_API_KEY` | your key (optional) |
| `CORS_ORIGINS` | your Vercel URL, e.g. `https://leadscout.vercel.app` |
| `PLACES_DAILY_LIMIT` | `100` |

5. Deploy, then open `https://<your-service>.onrender.com/api/health`.

> Render's free tier sleeps after 15 minutes of no traffic and takes about a minute to wake up. Open the app once before showing it in an interview.

### 3. Frontend: Vercel
1. On https://vercel.com: **Add New → Project** → import the repo.
2. Root directory: `frontend` (Vite is detected automatically).
3. Environment variable: `VITE_API_URL` = `https://<your-service>.onrender.com`
4. Deploy, then put the Vercel URL into Render's `CORS_ORIGINS` and redeploy the backend.

### Protect yourself from surprise bills
- In Google Cloud Console → **Billing → Budgets & alerts**, create a small budget (e.g. ₹100) with email alerts.
- In **APIs & Services → Places API (New) → Quotas**, set a low daily request cap.
- In **Credentials**, restrict the API key to the Places API only.
- Never commit keys. They live only in environment variables (`.env` is git-ignored).

---

## Roadmap
- User accounts (Spring Security + JWT) so each user has their own leads
- Website health check (loads? mobile-friendly? HTTPS?) to improve scoring
- Background jobs (`@Async` or a queue) for large searches
- Kanban drag-and-drop pipeline and follow-up reminders
- Docker Compose for one-command local setup

## Responsible use
LeadScout only uses public business listings (name, address, business phone, website, ratings). It does not collect personal data about individuals. When contacting businesses, follow anti-spam laws and Google's terms, and stop contacting anyone who opts out.
