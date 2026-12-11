# AI University Teacher

An intelligent, personalized university teaching assistant powered by **Spring Boot 3.4**, **Spring AI 1.0**, **Retrieval-Augmented Generation (RAG)**, **PostgreSQL + pgvector**, and **React + TypeScript + Tailwind CSS**.

> **Core Philosophy:** *"Don't just give students answers. Teach them how to understand, think, solve problems, and learn independently."*

---

## Features Implemented

1. **User Authentication & RBAC (`STUDENT`, `LECTURER`, `ADMIN`)**
   - Stateless JWT authentication, BCrypt password hashing, profile & knowledge-level adaptation (`BEGINNER`, `INTERMEDIATE`, `ADVANCED`).
2. **Academic Hierarchy Management**
   - Faculties → Degree Programmes → Subjects (by semester & academic year) → Lectures → Student Enrollments.
3. **University Learning Material Management & Async RAG Ingestion**
   - Validated PDF uploads (magic-byte check + SHA-256 deduplication to avoid re-embedding unchanged files).
   - Asynchronous background pipeline (`@Async`): Apache PDFBox / Spring AI `PagePdfDocumentReader` → `TokenTextSplitter` with page/lecture/subject metadata → OpenAI `text-embedding-3-small` → PostgreSQL `pgvector` HNSW index.
   - Real-time processing status tracking (`PENDING` → `PROCESSING` → `COMPLETED` / `FAILED`), activate/deactivate sync, reprocess, and delete with vector cleanup.
4. **Grounded RAG Teaching Engine & All 6 Learning Modes**
   - Subject-enrollment-enforced metadata-filtered cosine similarity search.
   - 6 dedicated pedagogical modes: `LEARN`, `EXPLAIN`, `PRACTICE`, `QUIZ`, `REVISION`, `EXAM_PREP`.
   - Rolling conversation memory, explicit source citations (`documentName`, `lectureNumber`, `pageNumber`, relevance score), and honest fallback when a topic isn't in uploaded university notes.
5. **Academic Quiz & Assessment Engine**
   - RAG-grounded MCQ and Structured question generation with marking rubrics.
   - Automated objective MCQ grading + AI rubric-assisted evaluation for descriptive answers.
6. **Student Learning Progress & Admin Analytics**
   - Topic-level mastery tracking, weak/strong topic detection, personalized study recommendations, and admin RAG indexing/usage overview.

---

## Architecture

```text
├── docker-compose.yml            # PostgreSQL 16 + pgvector
├── .env.example                  # Environment configuration template
├── backend/                      # Java 21 + Spring Boot 3.4 + Spring AI 1.0
│   └── src/main/java/com/university/aiteacher/
│       ├── config/               # AI, Async, OpenAPI, DevDataSeeder
│       ├── security/             # JWT provider/filter, RBAC SecurityConfig
│       ├── controller/           # REST API controllers
│       ├── service/              # Auth, Academic, Material, FileStorage services
│       ├── repository/           # Spring Data JPA repositories
│       ├── entity/               # JPA entities
│       ├── dto/                  # Request/Response Java records
│       ├── exception/            # GlobalExceptionHandler & custom exceptions
│       ├── rag/                  # Ingestion, Chunking, Embedding, Retrieval, Orchestration
│       ├── ai/                   # AiTeachingService, PromptManagementService
│       ├── assessment/           # QuizGeneration, AnswerEvaluation, AssessmentService
│       └── learning/             # ProgressTracking, LearningAnalytics
└── frontend/                     # Vite + React 19 + TypeScript + Tailwind CSS
```

---

## Local Setup & Running

### Prerequisites
- **Java 21** (e.g. OpenJDK 21: `export JAVA_HOME=/opt/homebrew/opt/openjdk@21/libexec/openjdk.jdk/Contents/Home`)
- **Maven 3.9+**
- **Node.js 20+**
- **Docker** (for PostgreSQL + `pgvector`)
- An **OpenAI API Key** (`OPENAI_API_KEY`)

### 1. Start PostgreSQL + pgvector
```bash
cp .env.example .env
# Edit .env and set your OPENAI_API_KEY
docker compose up -d
```

### 2. Run the Spring Boot Backend
```bash
export JAVA_HOME=/opt/homebrew/opt/openjdk@21/libexec/openjdk.jdk/Contents/Home
export OPENAI_API_KEY=sk-your-key-here
cd backend
mvn spring-boot:run
```
- API Base URL: `http://localhost:8080/api`
- Swagger UI: `http://localhost:8080/swagger-ui.html`

### 3. Run the React Frontend
```bash
cd frontend
npm install
npm run dev
```
- App URL: `http://localhost:5173`

### Seeded Demo Accounts (Dev Profile)
| Role | Email | Password |
| :--- | :--- | :--- |
| **Student** | `student@university.edu` | `Student@123` |
| **Lecturer** | `lecturer@university.edu` | `Lecturer@123` |
| **Admin** | `admin@university.edu` | `Admin@123` |
