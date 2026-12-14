# TaleSphere – A World of Stories & Smiles

TaleSphere is a multilingual storytelling platform that brings stories, quotes, and memes together in one place. It is built with React and Vite on the frontend and Java Spring Boot on the backend, with a MySQL-compatible database.

## Live Application

- **Frontend:** https://tale-sphere.vercel.app
- **Backend:** https://talesphere-backend.onrender.com
- **GitHub:** https://github.com/Jaswanth-36/TaleSphere

The frontend is deployed on Vercel, and the Spring Boot API is deployed on Render. The production database is hosted on TiDB Cloud.

## Visual Preview

The images below are the visual assets used by the TaleSphere interface.

<p align="center">
  <img src="frontend/public/art/hero-banner.jpg" alt="TaleSphere landing-page hero artwork" width="100%" />
</p>

<p align="center">
  <img src="frontend/public/art/auth-scene-sky.jpg" alt="TaleSphere authentication page background artwork" width="49%" />
  <img src="frontend/public/art/auth-scene-right.jpg" alt="TaleSphere authentication page side artwork" width="49%" />
</p>

<p align="center">
  <img src="frontend/public/art/logo-stacked.png" alt="TaleSphere logo" width="180" />
</p>

> These are interface artwork assets, not fabricated browser screenshots.

## Features

- Multilingual stories, quotes, and memes.
- React interface with pages for the home feed, stories, quotes, memes, library, profile, and administration.
- User registration and login.
- Email OTP verification using the Brevo transactional email API.
- Account recovery and password reset flow.
- Story discovery and reading experience.
- Bookmarks and user preferences.
- Spring Boot REST API with JWT-based authentication and Spring Security.
- MySQL-compatible persistent storage using Spring Data JPA and Hibernate.
- Optional Cloudinary integration for media storage.
- Client-side routing configured for direct links and page refreshes on Vercel.

## Technology Stack

| Layer | Technologies |
|---|---|
| Frontend | React 18, Vite 5, JavaScript, CSS, React Router |
| Backend | Java 21, Spring Boot 3.3.5, Spring Web |
| Data access | Spring Data JPA, Hibernate |
| Database | MySQL / TiDB Cloud |
| Security | Spring Security, JWT, BCrypt |
| Email | Brevo transactional email API |
| Media storage | Cloudinary (optional) |
| Deployment | Vercel (frontend), Render (backend) |

## Project Structure

```text
TaleSphere/
├── backend/       # Java Spring Boot REST API
├── frontend/      # React + Vite application
├── database/      # SQL initialization scripts
└── README.md
```

## Run Locally

### Prerequisites

- JDK 21
- Maven, or IntelliJ IDEA with bundled Maven
- Node.js and npm
- MySQL Server (for a local database)

### 1. Database

Create a MySQL database named `talesphere`. Apply the SQL initialization script in the `database/` directory if required by your local setup.

### 2. Backend configuration

Configure the following environment variables before starting the backend. Values shown as optional can be left unset when the related integration is not being used.

| Variable | Purpose |
|---|---|
| `DB_URL` | JDBC connection URL; defaults to a local `talesphere` database |
| `DB_USERNAME` | Database username |
| `DB_PASSWORD` | Database password |
| `JWT_SECRET` | Secret used to sign JWTs; configure a strong secret |
| `CORS_ORIGIN` | Allowed frontend origin; defaults to `http://localhost:5173` |
| `MAIL_ENABLED` | Enables or disables email delivery |
| `BREVO_API_KEY` | Brevo API key used to send transactional emails |
| `MAIL_FROM_EMAIL` | Verified sender email address in Brevo |
| `MAIL_FROM_NAME` | Sender display name; defaults to `TaleSphere` |
| `ADMIN_EMAIL` | Email address for the initial admin account |
| `ADMIN_PASSWORD` | Password for the initial admin account |
| `CLOUDINARY_CLOUD_NAME` | Cloudinary cloud name (optional) |
| `CLOUDINARY_API_KEY` | Cloudinary API key (optional) |
| `CLOUDINARY_API_SECRET` | Cloudinary API secret (optional) |

Do not put real credentials in this README or commit them to Git. Keep secrets in your local environment or deployment provider's environment-variable settings.

From the `backend/` directory, run:

```bash
mvn spring-boot:run
```

You can also open the backend project in IntelliJ IDEA and run the Spring Boot application.

### 3. Frontend

From the `frontend/` directory, install dependencies and start the Vite development server:

```bash
npm install
npm run dev
```

Open the local URL printed by Vite in the terminal.

To create a production build:

```bash
npm run build
```

## Deployment

### Frontend – Vercel

- Deploy the `frontend/` directory as the project root.
- The repository includes `frontend/vercel.json` with a rewrite rule so client-side routes can be opened directly and refreshed.
- Production URL: https://tale-sphere.vercel.app

### Backend – Render

- Deploy the Spring Boot application from the `backend/` directory using the project's configured build and start commands.
- Set the database, JWT, CORS, admin, and email environment variables in the Render service dashboard.
- Production API base URL: https://talesphere-backend.onrender.com

### Transactional email – Brevo

TaleSphere uses Brevo's transactional email API for verification OTP messages. Configure `MAIL_ENABLED=true`, `BREVO_API_KEY`, `MAIL_FROM_EMAIL`, and optionally `MAIL_FROM_NAME` in the backend deployment environment. The sender address must be verified in Brevo. If Brevo IP authorization is enabled, authorize the backend service's current outbound IP address in Brevo.

## Team Contribution Workflow

1. Keep `main` stable.
2. Create a separate branch for each task, for example `feature/story-bookmarks` or `fix/login-validation`.
3. Commit focused changes with clear messages.
4. Push your branch and open a Pull Request into `main`.
5. Ask a teammate to review before merging.

Add collaborators through **Settings → Collaborators** in the GitHub repository and grant the access level required for their role.

## Security Notes

- Never commit passwords, API keys, JWT secrets, email credentials, or personal data.
- Keep local environment files and secret configuration files out of Git.
- Use strong, unique production secrets and rotate any credential that has been exposed.
- Do not commit `node_modules/`, build output, IDE workspace files, or local logs.
- Do not publish OTPs or account credentials in screenshots, issues, or commit messages.

## Repository

https://github.com/Jaswanth-36/TaleSphere
