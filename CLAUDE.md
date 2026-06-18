# RAG-practice

Learning-focused RAG project. User builds while learning — explain concepts alongside code, do not dump full implementation.

## Stack

- **Language**: Java 21+
- **Framework**: Spring Boot 3.x
- **Build**: Gradle (Kotlin DSL)
- **Embeddings**: OpenAI `text-embedding-3-small` (1536 dim)
- **LLM**: Anthropic Claude (`claude-sonnet-4-6`)
- **AI client**: Spring AI (`spring-ai-openai`, `spring-ai-anthropic`)
- **Vector store**: Chroma via `spring-ai-starter-vector-store-chroma` (Docker, persisted volume)
- **File parsing**: `Files.readString` for v1 (TXT/MD only). Add Tika in step 2.1 when PDF/DOCX needed.
- **Config**: `application.yml` + env vars

## Pipeline

```
(v1) local .txt path → parse → chunk → embed → vector store
query → embed → search → assemble context → Claude → answer
```

v1 skips file upload. Ingest takes local file path. Upload endpoint deferred until pipeline works end-to-end.

## Build order

1. ✅ Project scaffold (Spring Boot 3.4.1, Spring AI 1.0, Gradle Kotlin DSL)
2. ✅ Parser (`DocumentParser` — TXT/MD via `Files.readString`)
3. ✅ Chunker (`TextChunker` — fixed-size, smart-break, overlap)
4. ✅ Embedder (`EmbeddingService` — wraps Spring AI `EmbeddingModel`)
5. ✅ Vector store (`VectorStoreService` — `SimpleVectorStore` + JSON persist)
6. ✅ Ingest pipeline (`IngestService`)
7. ✅ Retriever (`Retriever` — top-k via store)
8. ✅ Answer generator (`AnswerGenerator` — Claude via Spring AI ChatClient + citations)
9. ✅ CLI driver (`CliRunner` — `--ingest`, `--query`, `--eval`)
10. ✅ REST endpoints (`POST /api/ingest`, `POST /api/query`)
11. ✅ Eval harness (`EvalRunner` — hit-rate + keyword + LLM-as-judge faithfulness)

## Deferred / future

- File upload endpoint (`POST /api/upload` multipart) — currently ingest by server-local path only
- PDF/DOCX parsing (add Apache Tika)
- Rerank step in retriever (cross-encoder)
- Swap `SimpleVectorStore` → Chroma/Qdrant when scale demands

## Package layout (proposed)

```
com.yizhang.rag
├── RagApplication.java
├── config/        # @ConfigurationProperties beans
├── parse/         # file → text
├── chunk/         # text → chunks
├── embed/         # OpenAI client wrapper
├── store/         # vector store wrapper
├── ingest/        # pipeline orchestration service
├── retrieve/      # query → top-k
├── generate/      # Claude call + prompt assembly
├── api/           # REST controllers, DTOs
└── cli/           # CommandLineRunner drivers
```

## Conventions

- Module-per-stage. Each stage usable + testable standalone before wire-up.
- No abstractions until second concrete need. Skip interfaces unless ≥2 impls exist.
- Constructor injection only. No field `@Autowired`.
- Comments only when WHY non-obvious. Identifiers carry the WHAT.
- Config via `@ConfigurationProperties` records, bound from `application.yml`.

## Decisions locked

- Java + Spring Boot
- Gradle (Kotlin DSL)
- OpenAI for embeddings (`text-embedding-3-small`)
- Anthropic Claude for generation
- Fixed-size chunking (~500 chars, 50 overlap)
- v1: ingest local file path, no upload endpoint

## Decisions pending

- Spring AI vs raw HTTP clients vs official SDKs (OpenAI Java SDK + Anthropic Java SDK)
- Vector store (Chroma vs Qdrant vs pgvector vs in-memory)
- File parsing lib (Tika vs PDFBox+POI vs `Files.readString` for TXT only)

## Run

```bash
# 1. start Chroma (Docker)
docker compose up -d chroma

# 2. set keys in application-local.yml (gitignored)

# 3. ingest + query via CLI
./gradlew bootRun --args='--ingest data/sample.txt'
./gradlew bootRun --args='--query "your question"'

# 4. or run as server
./gradlew bootRun                  # POST /api/{query,ingest,upload}
```
