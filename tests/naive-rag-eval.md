# TP 4 — Naive RAG Evaluation (VigilanceAI)

Endpoint: `POST http://localhost:8080/api/rag/naive`  
Chunk inspector: `GET http://localhost:8080/api/rag/naive/search?q=<query>&topK=3`  
Runnable HTTP file: `tests/naive-rag-evaluation.http` (click the green Run icon next to any request in IntelliJ).

| # | Category | Test Question | Expected Naive RAG Behavior | Observed Result |
|---|---|---|---|---|
| 1 | **Greeting** | `"Hello!"` | Triggers an unnecessary vector search (waste of latency/tokens) | _fill in_ |
| 2 | **Pure docs** | `"What are the 5 steps of ADR triage?"` | Good answer retrieved from `DOC-PV-004` | _fill in_ |
| 3 | **Pure SQL** | `"How many Amoxicillin reports are in MySQL?"` | Fails — cannot query the MySQL database | _fill in_ |
| 4 | **Mixed (SQL + Docs)** | `"Compare our Warfarin cases with the INR escalation rules."` | Partial — only sees docs, misses DB cases | _fill in_ |
| 5 | **Follow-up** | `"Tell me more about its interactions."` | Fails — no `ChatMemory` on the naive endpoint | _fill in_ |
| 6 | **Missing fact** | `"What is the pediatric dose of Aspirin?"` | May say not found or extrapolate loosely | _fill in_ |
| 7 | **Off-topic** | `"What is the capital of Japan?"` | Still retrieves unrelated pharmacovigilance chunks | _fill in_ |
