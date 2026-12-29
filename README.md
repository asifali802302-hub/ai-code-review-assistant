# AI Code Review Assistant

Full-stack automated code review, static analysis, AST complexity metrics, and documentation generator built with **Spring Boot 3 (Java 21)**, **JavaParser AST**, **OpenPDF**, **React**, **Tailwind CSS**, **Monaco Editor**, and **Chart.js**.

## Live Deployment

- **Frontend (Vercel):** https://ai-code-review-assistant-frontend-one.vercel.app
- **Backend API (Render):** https://ai-code-review-backend-fqhl.onrender.com
- **Swagger UI:** https://ai-code-review-backend-fqhl.onrender.com/swagger-ui.html
- **Demo Account:** `demo@codereview.dev` / `password123`

## Screenshots

### Authentication & Landing Workspace
![Login Page](docs/screenshots/01-login-page.png)

### Code Submission Workspace (Monaco Editor & Review History)
![Code Editor Workspace](docs/screenshots/02-workspace-editor.png)

### Quality Analytics, Complexity Metrics & Findings
![Analytics & Findings](docs/screenshots/03-analytics-findings.png)

### AI-Recommended Refactored Code
![Refactored Code](docs/screenshots/04-refactored-code.png)

### Swagger OpenAPI 3 Documentation
![Swagger API Docs](docs/screenshots/05-swagger-api.png)

## Key Features

- **JWT Authentication & Profiles**: Register, Login, Profile Update, Password Reset, and one-click Demo Login (`demo@codereview.dev` / `password123`).
- **Flexible Code Submission**:
  - Live **Monaco Editor** for Java, Python, JavaScript, and TypeScript snippets + one-click sample loader.
  - Drag-and-drop multi-file uploader and **`.zip` project archive extractor** (automatically skips binaries, `target/`, `build/`, `node_modules/`).
- **Stage 2 Static Analysis & AST Complexity Engine**:
  - Evaluates Checkstyle, PMD, SpotBugs, and **JavaParser AST** rules (SQL injection, hardcoded secrets, empty catch blocks, NPE risks, deep nesting, long methods).
  - Computes **Class Count**, **Method Count**, **Cyclomatic Complexity**, **Lines of Code (LOC)**, **Average Method Length**, and **Maintainability Index**.
- **Stage 3 AI Review & Documentation Engine**:
  - Optional OpenAI integration (`OPENAI_API_KEY`) with intelligent AST-guided built-in fallback.
  - Produces Quality Score (0–100), executive summary, refactored code, JUnit 5 test suggestions, Javadoc/class documentation, and README summary.
- **Interactive Analytics & Report Exports**:
  - **Chart.js** Quality Score doughnut, Severity Distribution, and Analyzer Breakdown charts.
  - Filterable findings list, searchable Review History, Dark/Light theme toggle, and downloadable **PDF** (OpenPDF), **Markdown (`.md`)**, and **HTML (`.html`)** reports.
- **Swagger OpenAPI 3 Documentation**: Available at `/swagger-ui.html`.

## Tech Stack

- **Backend**: Java 21, Spring Boot 3.4.5, Spring Security + JWT (`jjwt`), Spring Data JPA (H2 / PostgreSQL), JavaParser 3.26.4, OpenPDF 2.0.3, SpringDoc OpenAPI, Dockerfile
- **Frontend**: React 18, Vite, Tailwind CSS, Monaco Editor, Chart.js, Axios, React Router, Lucide Icons

## Local Setup

### 1. Backend
```bash
cd backend
mvn spring-boot:run
```
Runs at `http://localhost:8080` (Swagger UI at `http://localhost:8080/swagger-ui.html`). Works zero-config with H2 in-memory DB, or set `SPRING_DATASOURCE_URL`, `SPRING_DATASOURCE_USERNAME`, `SPRING_DATASOURCE_PASSWORD` for PostgreSQL.

### 2. Frontend
```bash
cd frontend
npm install
npm run dev
```
Runs at `http://localhost:5173`.

## Cloud Deployment

- **Backend (Render)**: Connect this repo via **Blueprint** (`render.yaml`) or create a **Web Service** with **Root Directory** = `backend` and **Runtime** = `Docker` (`backend/Dockerfile`). Health check path: `/health`.
- **Frontend (Vercel)**: Import this repo in Vercel with **Root Directory** = `frontend` and add environment variable `VITE_API_URL=https://<your-render-backend>.onrender.com`.
