# TaleSphere – A World of Stories & Smiles

TaleSphere is a multilingual storytelling platform built to bring stories, quotes, and memes together in one place. The frontend is built with React and Vite, while the backend uses Java Spring Boot and MySQL.

## Visual Preview

The images below are the actual visual assets used by the TaleSphere interface.

<p align="center">
  <img src="frontend/public/art/hero-banner.jpg" alt="TaleSphere landing-page hero artwork" width="100%" />
</p>

<p align="center">
  <img src="frontend/public/art/auth-scene-sky.jpg" alt="TaleSphere sign-in and registration page background artwork" width="49%" />
  <img src="frontend/public/art/auth-scene-right.jpg" alt="TaleSphere authentication page side artwork" width="49%" />
</p>

<p align="center">
  <img src="frontend/public/art/logo-stacked.png" alt="TaleSphere logo" width="180" />
</p>

> These are the project's interface artwork assets, not fabricated browser screenshots. The images will display after the `frontend/` project folder is uploaded to this repository.

## Features

- Multilingual stories, quotes, and memes.
- React-based interface with separate pages for the home feed, stories, quotes, memes, library, profile, and administration.
- User registration, login, and account recovery.
- Story discovery and reading experience.
- Bookmarks and user preferences.
- Backend REST API powered by Spring Boot.
- MySQL persistence.
- Team-friendly Git workflow using branches and pull requests.

## Technology Stack

| Layer | Technologies |
|---|---|
| Frontend | React 18, Vite, JavaScript, CSS |
| Backend | Java, Spring Boot, Spring Web |
| Data access | Spring Data JPA, Hibernate |
| Database | MySQL |
| Security | Spring Security, JWT |
| Supporting services | Java Mail, Cloudinary (when configured) |

## Project Structure

```text
TaleSphere/
├── backend/       # Java Spring Boot REST API
├── frontend/      # React + Vite application
├── database/      # SQL initialization scripts
└── README.md
```

## Prerequisites

- JDK 21 (or the Java version configured in `backend/pom.xml`)
- Maven, or IntelliJ IDEA's bundled Maven
- Node.js and npm
- MySQL Server

## Run Locally

### 1. Database

Create a MySQL database named `talesphere` and run the SQL initialization script supplied in the `database/` directory, if applicable.

### 2. Backend

Configure the required values using environment variables or a local, untracked configuration file. Do not commit credentials.

Common configuration keys:

- `DB_USERNAME`
- `DB_PASSWORD`
- `JWT_SECRET`
- `MAIL_ENABLED`
- `MAIL_USERNAME`
- `MAIL_PASSWORD`
- `CLOUDINARY_CLOUD_NAME`
- `CLOUDINARY_API_KEY`
- `CLOUDINARY_API_SECRET`
- `ADMIN_EMAIL`
- `ADMIN_PASSWORD`

From the `backend/` directory, run:

```bash
mvn spring-boot:run
```

You can also open the backend in IntelliJ IDEA and run the Spring Boot application.

### 3. Frontend

From the `frontend/` directory, run:

```bash
npm install
npm run dev
```

Open the local URL printed by Vite in your terminal.

## Team Contribution Workflow

1. Keep `main` stable.
2. Create a separate branch for each task, for example `feature/story-bookmarks` or `fix/login-validation`.
3. Commit focused changes with clear messages.
4. Push your branch and open a Pull Request into `main`.
5. Ask a teammate to review before merging.

Add collaborators through **Settings → Collaborators** in the GitHub repository and grant the access level required for their role.

## Security Notes

- Never commit passwords, API keys, JWT secrets, email app passwords, or personal data.
- Keep local environment files and secret configuration files out of Git.
- Rotate any credential that has accidentally been exposed.
- Do not commit `node_modules/`, build output, IDE workspace files, or local logs.

## Repository

https://github.com/Jaswanth-36/TaleSphere
