# VigilanceAI — Pharmacovigilance Agentic RAG Platform

An intelligent pharmacovigilance platform powered by **Agentic RAG**, **Spring Boot**, **Spring AI**, **Model Context Protocol (MCP)**, **Gemini**, **Ollama**, and **Angular**.

VigilanceAI analyzes adverse drug reaction (ADR) reports, queries structured pharmacovigilance records in MySQL, retrieves documented safety evidence via semantic vector search, and generates traceable, structured safety reports for pharmaceutical safety specialists.

---

## Architecture (3 Microservices + Angular)

```mermaid
flowchart LR
    UI["Angular 19 UI (4200)<br/>Chat IA + Gestion CRUD"]
    MS1["MS1: Agent Client (8080)<br/>ChatClient + ChatMemory<br/>SyncMcpToolCallbackProvider"]
    LLM["Gemini LLM<br/>(gemini-3.5-flash-lite)<br/>ReAct Tool Calling"]
    MS2["MS2: Data MCP & REST (9090)<br/>@RestController + @McpTool<br/>Streamable HTTP /mcp"]
    DB[("MySQL (3307)<br/>vigilance_ai<br/>Drug & ADR Reports")]
    MS3["MS3: RAG MCP Server (9091)<br/>@McpTool + Live Upload<br/>spring.ai.model.chat=none"]
    VS[("SimpleVectorStore<br/>Ollama nomic-embed-text<br/>PDF / TXT Corpus")]

    UI -->|"/api/chat"| MS1
    UI -->|"/api/drugs, /api/reports"| MS2
    UI -->|"/api/documents/upload"| MS3
    MS1 <-->|"Prompt + Tools / Tool Calls"| LLM
    MS1 -->|"POST /mcp"| MS2
    MS1 -->|"POST /mcp"| MS3
    MS2 -->|"JPA"| DB
    MS3 -->|"Similarity + filterExpression"| VS
```

---

## Modules & Ports

| Module | Folder | Port | Role |
|---|---|---|---|
| **Angular UI** | `vigilance-ui/` | `4200` | Two tabs (**Chat IA** & **Gestion**), EN/FR switch, Dark/Light mode, live health dots |
| **MS1 — Agent Client** | `vigilance-agent-service/` | `8080` | `ChatClient`, `MessageChatMemoryAdvisor`, system prompt, MCP auto-discovery, tool-call trace |
| **MS2 — Data MCP & REST** | `vigilance-data-service/` | `9090` | MySQL/JPA (`Drug` 1—* `AdverseEventReport`), CRUD REST API + 6 `@McpTool` tools |
| **MS3 — RAG MCP Server** | `vigilance-rag-service/` | `9091` | Ollama embeddings, `SimpleVectorStore` save/load, live PDF/TXT upload, category `filterExpression`, `searchKnowledgeBase` |

---

## Key Features

- **Agentic Tool Routing:** Replies directly to greetings, refuses off-topic questions, queries MySQL (`9090`) for structured ADR cases, searches documents (`9091`) for guidelines/SOPs, or combines **both** for analytical questions.
- **Tool-Call Trace Badges:** Displays the exact MCP tool(s) invoked per turn (or `No tool used`).
- **Source Traceability:** Cites exact `VIG-xxxx` case references, document filenames, and PDF page numbers.
- **Live Document Upload:** Upload new `.pdf`/`.txt` files tagged by category (`monograph`, `sop`, `guideline`) and index them into `VectorStore` without restarting MS3.
- **Report Export:** Copy, download as **Markdown (`.md`)**, or **Print / PDF** directly from any AI report.
- **Full CRUD Management:** Create, filter, search, edit (`PUT`), and delete Drugs and ADR Reports with KPI summary cards.
- **Vector Store Persistence:** Saves/loads embeddings via `data/vector-store.json` so MS3 restarts instantly.

---

## Prerequisites

- **Java 17** & **Maven 3.9+**
- **MySQL / MariaDB** running on port **`3307`** (XAMPP default: `root`, empty password)
- **Ollama** installed locally with `nomic-embed-text`:
  ```powershell
  ollama pull nomic-embed-text
  ```
- **Node.js 20+** & **npm**
- **Gemini API Key** from Google AI Studio

---

## Setup (One-Time)

1. Configure your Gemini API key in `vigilance-agent-service/.env`:
   ```properties
   GEMINI_API_KEY=YOUR_REAL_GEMINI_API_KEY
   ```
   *(This file is gitignored — never commit secrets. See `.env.example`.)*

2. Install Angular dependencies:
   ```powershell
   cd vigilance-ui
   npm install
   cd ..
   ```

---

## Quick Start

### Option A — One-Click Script (Windows PowerShell)
Make sure **MySQL (`3307`)** and **Ollama** are running, then run:
```powershell
.\start-all.ps1
```
This opens **MS2 (`9090`)**, **MS3 (`9091`)**, **MS1 (`8080`)**, and **Angular (`4200`)** in separate windows in the right startup order.

### Option B — Manual Sequential Startup
```powershell
# 1. MS2 — Data MCP & REST (9090)
mvn -f vigilance-data-service\pom.xml spring-boot:run

# 2. MS3 — RAG MCP Server (9091)
mvn -f vigilance-rag-service\pom.xml spring-boot:run

# 3. MS1 — Agent Client (8080)
mvn -f vigilance-agent-service\pom.xml spring-boot:run

# 4. Angular UI (4200)
cd vigilance-ui
npm start
```

Open **`http://localhost:4200`**.

---

## Key Endpoints

| Service | Endpoint | Purpose |
|---|---|---|
| **MS1 (8080)** | `POST /api/chat` | Send chat message (`conversationId`, `message`) |
| **MS1 (8080)** | `GET /api/chat/{id}/history` | Retrieve conversation memory |
| **MS1 (8080)** | `GET /api/chat/health` | Service health check |
| **MS2 (9090)** | `GET/POST/PUT/DELETE /api/drugs` | Drugs CRUD |
| **MS2 (9090)** | `GET/POST/PUT/DELETE /api/reports` | ADR Reports CRUD (`?drugId=&severity=`) |
| **MS2 (9090)** | `POST /mcp` | MCP Streamable HTTP (6 data tools) |
| **MS3 (9091)** | `GET /api/documents` | List indexed PDF/TXT documents |
| **MS3 (9091)** | `POST /api/documents/upload` | Live-index PDF/TXT (`file`, `category`) |
| **MS3 (9091)** | `POST /mcp` | MCP Streamable HTTP (`searchKnowledgeBase`) |

---

## Evaluation Files

- `tests/naive-rag-evaluation.http` & `tests/naive-rag-eval.md` — TP 4 Naive RAG benchmark (7 question categories)
- `tests/agentic-rag-evaluation.http` — TP 5 Agentic RAG end-to-end tests (open in IntelliJ HTTP Client)

---

## Author

**Islem Ben Ameur**  
*Data Science & AI Engineer*
