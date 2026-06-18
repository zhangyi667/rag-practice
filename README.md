# RAG Practice

Learning-focused RAG (Retrieval-Augmented Generation) project in Java + Spring Boot.

Ingests text documents, embeds them as vectors, stores them in a vector database, and answers questions by retrieving relevant chunks and feeding them to Claude.

## Stack

- Java 21, Spring Boot 3.4
- Gradle (Kotlin DSL)
- Spring AI 1.0
  - Embeddings: OpenAI `text-embedding-3-small` (1536 dim)
  - Chat: Anthropic Claude `claude-sonnet-4-6`
  - Vector store: Chroma (Docker, persistent volume)
- Parsing: `Files.readString` (TXT/MD only in v1)

## Pipeline

```
File path or upload
       │
       ▼
   Parser  ── text ──►  Chunker  ── chunks ──►  Embedder ──►  Vector store (Chroma)
                                                                       │
                                                                       ▼
                                                            User question
                                                                       │
                                                                       ▼
                                                                Retriever  ── top-k ──►
                                                                       │              │
                                                                       ▼              ▼
                                                                Answer Generator (Claude) → answer + citations
```

## Prerequisites

- Java 21+
- Docker (for Chroma)
- API keys:
  - OpenAI (embeddings): https://platform.openai.com/api-keys
  - Anthropic (chat): https://console.anthropic.com/settings/keys

## Setup

1. **Configure API keys** — copy template and fill in:
   ```bash
   cp application-local.yml.example application-local.yml
   ```
   Edit `application-local.yml`:
   ```yaml
   spring:
     ai:
       openai:
         api-key: sk-...
       anthropic:
         api-key: sk-ant-...
   ```
   `application-local.yml` is gitignored — safe for secrets.

2. **Start Chroma** (vector DB):
   ```bash
   docker compose up -d chroma
   ```
   Chroma listens on `localhost:8000`. Data persists in a Docker volume.

3. **Verify**:
   ```bash
   ./gradlew test       # 43 tests, no external services needed
   ```

## Run

### CLI mode (one-shot)

```bash
# ingest a file
./gradlew bootRun --args='--ingest data/sample.txt'

# query
./gradlew bootRun --args='--query "What is cosine similarity?"'

# eval against a golden set
./gradlew bootRun --args='--eval src/main/resources/eval/dota-golden.json'

# combine
./gradlew bootRun --args='--ingest data/sample.txt --query "What is RAG?"'
```

### Server mode (REST API)

```bash
./gradlew bootRun
# server on http://localhost:8080
```

#### Endpoints

| Method | Path | Body | Returns |
|--|--|--|--|
| `POST` | `/api/ingest` | `{"path": "data/file.txt"}` | `{source, chunkCount, elapsedMs}` |
| `POST` | `/api/query` | `{"question": "...", "k": 8}` | `{answer, citations[]}` |
| `POST` | `/api/upload` | multipart `file=@path` | `{source, chunkCount, elapsedMs}` |

Examples:

```bash
# ingest server-local file
curl -X POST localhost:8080/api/ingest \
  -H 'Content-Type: application/json' \
  -d '{"path":"data/sample.txt"}'

# upload from client
curl -X POST localhost:8080/api/upload -F "file=@./local-doc.txt"

# query
curl -X POST localhost:8080/api/query \
  -H 'Content-Type: application/json' \
  -d '{"question":"What changed for Dagon in 7.41d?","k":5}'
```

#### HTTP error codes

| Code | When |
|--|--|
| 400 | blank field / invalid args |
| 404 | ingest path missing on server |
| 413 | upload exceeds 10MB |
| 415 | extension not `.txt` or `.md` |
| 500 | LLM / embedding API failure |

## Project layout

```
src/main/java/com/yizhang/rag/
├── RagApplication.java          # Spring Boot entry
├── config/RagProperties.java    # rag.* yml binding
├── parse/                       # file → text
├── chunk/                       # text → Chunk[]
├── embed/                       # Spring AI EmbeddingModel wrapper
├── store/VectorStoreService.java # VectorStore wrapper (Chroma)
├── ingest/IngestService.java    # parse → chunk → store pipeline
├── retrieve/Retriever.java      # query → top-k chunks
├── generate/AnswerGenerator.java # context + Claude → answer
├── api/                         # REST controllers + DTOs + error handler
├── cli/CliRunner.java           # CommandLineRunner for --ingest/--query/--eval
└── eval/                        # golden Q&A evaluation harness
```

## Tunables (`application.yml`)

```yaml
rag:
  chunk:
    size: 500          # chars per chunk
    overlap: 50        # overlap between consecutive chunks
  retrieval:
    top-k: 8           # passages to retrieve per query

spring.servlet.multipart:
  max-file-size: 10MB

spring.ai.vectorstore.chroma.client:
  host: http://localhost
  port: 8000
```

Override per-run:
```bash
RAG_RETRIEVAL_TOPK=10 ./gradlew bootRun --args='...'
```

## Eval harness

Each golden case is a question with expected sources and keywords. Pipeline computes:

- **Hit-rate@k**: did any expected source appear in top-k chunks?
- **Keyword match**: fraction of expected keywords present in answer
- **Faithfulness**: Claude-as-judge — is the answer fully grounded in the retrieved context?

```bash
./gradlew bootRun --args='--eval src/main/resources/eval/dota-golden.json'
```

Sample output:
```
== RAG Eval ==
Q1 PASS hit=1 faithful=1 keywords=2/2
...
---
Hit-rate: 10/10 (100%)
Faithful: 10/10 (100%)
Keyword:  80% avg
```

## Limitations (v1)

- Parser: TXT/MD only. PDF/DOCX deferred (add Apache Tika).
- Vector store: Chroma local. Multi-tenant / cloud not configured.
- Retriever: no rerank, no metadata filtering, no hybrid (keyword + vector) search.
- Generator: single-pass, no streaming, no multi-turn conversation memory.

## Roadmap

- [ ] PDF/DOCX parsing via Apache Tika
- [ ] Cross-encoder reranker (top-20 → top-k)
- [ ] Metadata filtering at query time
- [ ] Streaming responses for `/api/query`
- [ ] `GET /api/sources` to list / delete by source
- [ ] OpenAPI / Swagger UI

## License

Personal learning project, no license.
