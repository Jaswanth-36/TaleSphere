<h1 align="center">
  <img src="frontend/public/art/logo-stacked.png" alt="TaleSphere logo" width="170" /><br />
  TaleSphere
</h1>

<p align="center">
  <strong>A World of Stories &amp; Smiles</strong><br />
  <em>Read · Laugh · Learn · Be Inspired</em><br /><br />
  A multilingual storytelling platform for reading original stories, discovering quotes and sharing memes in English, Telugu and Hindi.
</p>

<p align="center">
  <a href="https://tale-sphere.vercel.app"><strong>Live demo</strong></a> ·
  <a href="#screenshots">Screenshots</a> ·
  <a href="#features">Features</a> ·
  <a href="#getting-started">Getting started</a> ·
  <a href="#contributing">Contributing</a>
</p>

<p align="center">
  <img alt="React 18" src="https://img.shields.io/badge/React-18-61DAFB?logo=react&logoColor=white" />
  <img alt="Vite" src="https://img.shields.io/badge/Vite-5-646CFF?logo=vite&logoColor=white" />
  <img alt="Java 21" src="https://img.shields.io/badge/Java-21-ED8B00?logo=openjdk&logoColor=white" />
  <img alt="Spring Boot" src="https://img.shields.io/badge/Spring%20Boot-REST%20API-6DB33F?logo=springboot&logoColor=white" />
  <img alt="MySQL" src="https://img.shields.io/badge/MySQL-8-4479A1?logo=mysql&logoColor=white" />
  <img alt="JWT" src="https://img.shields.io/badge/Auth-JWT-000000?logo=jsonwebtokens&logoColor=white" />
</p>

---

## Overview

TaleSphere brings three kinds of content together in one clean, accessible interface:

- **Stories**: original short stories, each with a moral, a cover illustration and an estimated reading time.
- **Quotes**: short, original quotes grouped by theme.
- **Memes**: light-hearted, relatable captions with colourful cards.

All content is available in **English, Telugu and Hindi**, and the interface itself can be switched between the same three languages. Readers can save favourites, pick up where they left off and choose between a light and a dark theme.

TaleSphere is designed for readers: content is curated and published by administrators, and regular users do not create or publish stories, quotes or memes.

The project is a full-stack application: a **React + Vite** single-page frontend talking to a **Java Spring Boot** REST API backed by **MySQL**.

## Screenshots

### Welcome and authentication

<table>
  <tr>
    <td width="50%" align="center">
      <img src="docs/screenshots/landing.png" alt="TaleSphere landing page for visitors with the hero banner and Stories, Quotes and Funny Memes cards" /><br />
      <sub><b>Landing page</b>: what TaleSphere offers, before signing in</sub>
    </td>
    <td width="50%" align="center">
      <img src="docs/screenshots/home.png" alt="TaleSphere home page for signed-in readers with the library-by-language table" /><br />
      <sub><b>Home</b>: signed-in feed with the library-by-language overview</sub>
    </td>
  </tr>
  <tr>
    <td width="50%" align="center">
      <img src="docs/screenshots/sign-in.png" alt="TaleSphere sign-in page" /><br />
      <sub><b>Sign in</b>: email and password with password recovery</sub>
    </td>
    <td width="50%" align="center">
      <img src="docs/screenshots/sign-up.png" alt="TaleSphere account creation page, step 1 of 2" /><br />
      <sub><b>Create account</b>: two-step sign-up with an emailed verification code</sub>
    </td>
  </tr>
</table>

### Reading and discovering content

<table>
  <tr>
    <td width="50%" align="center">
      <img src="docs/screenshots/stories.png" alt="TaleSphere stories page with search, length and sort filters, category chips and story cards with cover art" /><br />
      <sub><b>Stories</b>: search, filter by length and category, sort, and save for later</sub>
    </td>
    <td width="50%" align="center">
      <img src="docs/screenshots/quotes.png" alt="TaleSphere quotes page showing Hindi quotes on colourful cards with category chips" /><br />
      <sub><b>Quotes</b>: themed collections, shown here in Hindi</sub>
    </td>
  </tr>
  <tr>
    <td width="50%" align="center">
      <img src="docs/screenshots/memes.png" alt="TaleSphere funny memes page showing Telugu memes on colourful cards" /><br />
      <sub><b>Funny memes</b>: save, copy or report each card, shown here in Telugu</sub>
    </td>
    <td width="50%" align="center">
      <img src="docs/screenshots/profile.png" alt="TaleSphere profile page with Details, Preferences, Security, My reports and Account tabs" /><br />
      <sub><b>Profile</b>: personal details, preferences, security and report history</sub>
    </td>
  </tr>
</table>

## Features

**For readers**

- Stories, quotes and memes in **English, Telugu and Hindi**, with a separate setting for the interface language and the content language.
- Full-text search, category chips, length filter (short / medium / long) and sorting by newest, oldest, most viewed or title.
- A distraction-free story reader with adjustable text size, background options and a focus mode.
- Bookmarks for stories, quotes and memes, plus reading progress so a story can be resumed later.
- Light and dark themes, saved to the user's profile and applied across devices.
- Quote of the day and a library overview showing how much content exists in each language.
- Report button on every item so readers can flag inappropriate or incorrect content.

**Accounts and security**

- Email registration with a **one-time verification code** (OTP) that expires and limits retry attempts.
- **JWT access tokens** with rotating refresh tokens, sign-out from all devices and password change.
- Password recovery by email.
- Request **rate limiting** and centralised validation and error handling.

**For administrators**

- Admin dashboard to create, edit, publish and unpublish stories, quotes and memes, with per-language editions.
- Cover image upload through Cloudinary and a choice of visual filters for story covers.
- User management, moderation queue for reader reports, like statistics, analytics overview and an audit log.

## Tech Stack

| Layer | Technologies |
|---|---|
| Frontend | React 18, React Router, Vite, JavaScript, CSS |
| Backend | Java 21, Spring Boot 3.3.5, Spring Web, Bean Validation |
| Data access | Spring Data JPA, Hibernate |
| Database | MySQL |
| Security | Spring Security, JWT (JJWT) |
| API documentation | Springdoc OpenAPI / Swagger UI |
| Supporting services | Java Mail (SMTP), Cloudinary (optional) |
| Delivery | Docker (backend image), Vercel (frontend routing configuration) |

## Project Structure

```text
TaleSphere/
├── backend/                      # Spring Boot REST API
│   └── src/main/java/com/talesphere/
│       ├── config/               # Security configuration and sample-data seeder
│       ├── controller/           # REST controllers (auth, content, admin, reports, ...)
│       ├── dto/                  # Request and response models
│       ├── entity/               # JPA entities
│       ├── repository/           # Spring Data repositories
│       ├── security/             # JWT service and request filters
│       └── service/              # Business logic (auth, OTP, media, reports, ...)
├── frontend/                     # React + Vite single-page application
│   ├── public/                   # Artwork and story cover illustrations
│   └── src/                      # Pages, components, admin and profile screens
├── database/                     # SQL initialization script
├── docs/screenshots/             # Images used in this README
├── Dockerfile                    # Container image for the backend
└── README.md
```

## Getting Started

### Prerequisites

- JDK 21 (or the version configured in `backend/pom.xml`)
- Maven 3.8 or later, or the Maven bundled with IntelliJ IDEA
- Node.js 18+ and npm
- MySQL Server

### 1. Database

Create a MySQL database named `talesphere`, or let the application create it on first start. The SQL script in `database/` can be used for manual initialization.

### 2. Backend

Provide the configuration through environment variables or a local, untracked `secrets.properties` file. **Never commit real credentials.**

| Variable | Purpose | Default |
|---|---|---|
| `DB_URL` | JDBC connection URL | local MySQL, database `talesphere` |
| `DB_USERNAME`, `DB_PASSWORD` | Database credentials | `root` / none |
| `JWT_SECRET` | Secret used to sign tokens | none |
| `CORS_ORIGIN` | Allowed frontend origin | `http://localhost:5173` |
| `ADMIN_EMAIL`, `ADMIN_PASSWORD` | Initial administrator account | `admin@talesphere.com` / none |
| `MAIL_ENABLED` | Send real verification emails | `false` |
| `MAIL_USERNAME`, `MAIL_PASSWORD` | SMTP account (use an app password) | none |
| `CLOUDINARY_CLOUD_NAME`, `CLOUDINARY_API_KEY`, `CLOUDINARY_API_SECRET` | Image uploads for the admin panel | none |
| `PORT` | HTTP port | `8080` |

Start the API from the `backend/` directory:

```bash
mvn spring-boot:run
```

You can also open `backend/` in IntelliJ IDEA and run the Spring Boot application. On the first start the application seeds sample stories, quotes and memes in all three languages.

The API listens on port `8080`. With the application running, the interactive API documentation is available at <http://localhost:8080/swagger-ui/index.html>.

Run the unit tests with:

```bash
mvn test
```

### 3. Frontend

From the `frontend/` directory:

```bash
npm install
npm run dev
```

Open the local URL printed by Vite (`http://localhost:5173` by default). In development, requests to `/api` are proxied to `http://localhost:8080`. For a separately hosted API, set `VITE_API_URL` at build time.

To create a production build:

```bash
npm run build
```

### Docker (backend)

```bash
docker build -t talesphere-backend .
docker run -p 8080:8080 --env-file .env talesphere-backend
```

## Contributing

1. Keep `main` stable and do not push unfinished work directly to it.
2. Create a branch for each task, for example `feature/story-bookmarks` or `fix/login-validation`.
3. Commit small, focused changes with clear messages.
4. Push your branch and open a Pull Request into `main`.
5. Ask a teammate to review before merging.

Collaborators can be added under **Settings → Collaborators** in the GitHub repository.

## Security Notes

- Never commit passwords, API keys, JWT secrets, email app passwords or personal data.
- Keep `.env` files and `secrets.properties` out of Git (both are already listed in `.gitignore`).
- Rotate any credential that has accidentally been exposed.
- Do not commit `node_modules/`, build output, IDE workspace files or local logs.

## Repository

Source code: <https://github.com/Jaswanth-36/TaleSphere>
