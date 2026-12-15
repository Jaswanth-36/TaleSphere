# TaleSphere — A World of Stories & Smiles

<p align="center">
  <img src="frontend/public/art/logo-nav.png" alt="TaleSphere logo" width="260" />
</p>

<p align="center">
  <strong>Read · Laugh · Learn · Be Inspired</strong><br />
  A multilingual reading platform for stories, quotes, and funny memes.
</p>

---

## About the Project

**TaleSphere** brings stories, inspirational quotes, and funny memes together in one reading experience. The application supports **English, Telugu, and Hindi**, allowing readers to browse content and switch the interface/content language.

The platform is designed for readers. Content is provided by the application; regular users do not create or publish stories, quotes, or memes.

## Application Screenshots

> These are screenshots of the TaleSphere application supplied with this project. Put the eight original `.webp` files in a folder named `screenshots` beside this README so the images display on GitHub.

### Home Page

<p align="center">
  <img src="screenshots/Home.webp" alt="TaleSphere home page" width="100%" />
</p>

### Language Dashboard

<p align="center">
  <img src="screenshots/Dashboard.webp" alt="TaleSphere language dashboard" width="100%" />
</p>

### Stories

<p align="center">
  <img src="screenshots/stories.webp" alt="TaleSphere stories browsing page" width="100%" />
</p>

### Quotes

<p align="center">
  <img src="screenshots/Quotes.webp" alt="TaleSphere quotes browsing page" width="100%" />
</p>

### Funny Memes

<p align="center">
  <img src="screenshots/memes.webp" alt="TaleSphere funny memes page" width="100%" />
</p>

### User Profile

<p align="center">
  <img src="screenshots/profile.webp" alt="TaleSphere user profile and settings" width="100%" />
</p>

### Sign In

<p align="center">
  <img src="screenshots/signin.webp" alt="TaleSphere sign-in page" width="100%" />
</p>

### Create Account

<p align="center">
  <img src="screenshots/Signup.webp" alt="TaleSphere account registration page" width="100%" />
</p>

---

## Main Features

- **Three languages:** English, Telugu, and Hindi.
- **Stories:** Browse and read the available stories, explore categories, and open individual story pages.
- **Quotes:** Browse quotes by topic and language.
- **Funny Memes:** Explore the meme collection and filter content by category.
- **Search and filters:** Find content and sort or filter the available results.
- **Bookmarks / Library:** Save content and revisit saved items.
- **Reading experience:** Story reading tools and reading progress support.
- **User accounts:** Register, sign in, and manage account details.
- **Profile preferences:** Manage language and account preferences.
- **Content reporting:** Report content through the available report controls.
- **Responsive interface:** A bright, storybook-inspired design for the reading experience.

## Technology Stack

| Part | Technologies |
|---|---|
| Frontend | React 18, Vite, JavaScript, CSS |
| Backend | Java 21, Spring Boot 3.3.5 |
| API | Spring Web, REST endpoints |
| Persistence | Spring Data JPA, Hibernate |
| Database | MySQL |
| Authentication and security | Spring Security, JWT |
| Email | Spring Mail (SMTP configuration) |
| API documentation | Springdoc OpenAPI / Swagger UI |

## Project Structure

```text
TaleSphere_Project/
├── backend/                 # Spring Boot application
│   ├── src/main/java/       # Controllers, services, entities, repositories
│   ├── src/main/resources/  # Application configuration
│   └── pom.xml
├── frontend/                # React + Vite application
│   ├── public/              # Logo, illustrations, and story cover artwork
│   ├── src/
│   │   ├── admin/           # Admin interface components
│   │   ├── components/      # Shared UI components
│   │   ├── context/         # Application context
│   │   ├── pages/           # Home, stories, quotes, memes, profile, etc.
│   │   └── profile/         # Profile sections
│   ├── package.json
│   └── vite.config.js
├── database/                # Database-related project files
├── screenshots/             # Original application screenshots for this README
└── README.md
```

## Requirements

Install the following before running the project:

- JDK 21
- Maven 3.8 or later
- Node.js and npm
- MySQL Server

## Run the Project Locally

### 1. Set Up MySQL

1. Start your MySQL server.
2. Create a database named `talesphere` (the configured JDBC URL can also create it automatically when the database user has permission).
3. Configure the database username and password for the backend. Do not place real credentials in source control.

### 2. Configure the Backend

The backend reads configuration from environment variables. The main supported settings include:

| Variable | Purpose |
|---|---|
| `DB_USERNAME` | MySQL username (defaults to `root`) |
| `DB_PASSWORD` | MySQL password |
| `JWT_SECRET` | Secret used to sign JWTs; set a strong private value |
| `CORS_ORIGIN` | Allowed frontend origin (defaults to `http://localhost:5173`) |
| `MAIL_ENABLED` | Enable or disable email delivery |
| `MAIL_USERNAME` | SMTP account username |
| `MAIL_PASSWORD` | SMTP app password / credential |
| `ADMIN_EMAIL` | Admin account email configuration |
| `ADMIN_PASSWORD` | Admin account password configuration |
| `CLOUDINARY_CLOUD_NAME` | Cloudinary cloud name, if media hosting is configured |
| `CLOUDINARY_API_KEY` | Cloudinary API key |
| `CLOUDINARY_API_SECRET` | Cloudinary API secret |

From the `backend` directory, start the API:

```bash
mvn spring-boot:run
```

The backend uses port `8080` by default. API documentation is provided by Springdoc when the application is running:

```text
http://localhost:8080/swagger-ui/index.html
```

### 3. Start the Frontend

Open a second terminal and run:

```bash
cd frontend
npm install
npm run dev
```

Open the local Vite URL shown in the terminal (normally `http://localhost:5173`).

## Security Notes

- Use a strong, private `JWT_SECRET` outside development.
- Never commit database passwords, SMTP credentials, API keys, JWT secrets, or personal information.
- Keep local secret files out of Git.
- Change any default or development-only credentials before deploying.
- Use HTTPS and production-grade configuration when hosting the application publicly.

## Screenshots Folder Setup

For the screenshot gallery above to render in GitHub, arrange the supplied image files like this:

```text
screenshots/
├── Home.webp
├── Dashboard.webp
├── stories.webp
├── Quotes.webp
├── memes.webp
├── profile.webp
├── signin.webp
└── Signup.webp
```

## Repository

GitHub: [Jaswanth-36](https://github.com/Jaswanth-36)

---

<p align="center">
  <strong>TaleSphere — A World of Stories & Smiles</strong><br />
  Read • Laugh • Learn • Be Inspired
</p>
