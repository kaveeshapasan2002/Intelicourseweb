# AI University Teacher

An intelligent, personalized university teaching assistant powered by **Spring Boot 3.4**, **Spring AI 1.0**, **Retrieval-Augmented Generation (RAG)**, **PostgreSQL + pgvector**, and **React + TypeScript + Tailwind CSS**.

> **Core Philosophy:** *"Don't just give students answers. Teach them how to understand, think, solve problems, and learn independently."*

## Architecture

- **`backend/`** — Spring Boot 3.4 (Java 21), Spring Security (JWT + RBAC), Spring Data JPA, Flyway migrations, Spring AI (OpenAI Chat & Embeddings, `PgVectorStore`, `PagePdfDocumentReader`).
- **`frontend/`** — React 19, TypeScript, Vite, Tailwind CSS, Axios, React Router.
- **`docker-compose.yml`** — PostgreSQL 16 with `pgvector` extension.

## Quick Start

1. Copy `.env.example` to `.env` and set your `OPENAI_API_KEY`.
2. Start PostgreSQL with `pgvector`:
   ```bash
   docker compose up -d
   ```
3. Run the backend (requires Java 21):
   ```bash
   cd backend && mvn spring-boot:run
   ```
4. Run the frontend:
   ```bash
   cd frontend && npm install && npm run dev
   ```
