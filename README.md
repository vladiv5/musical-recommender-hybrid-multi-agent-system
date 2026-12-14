# Hybrid Music Recommendation Prototype (FLASH-MAS + Local LLM)

Initial `v0` prototype for a Bachelor's thesis exploring **hybrid multi-agent architectures** built with **FLASH-MAS (Java 21)**, a local **LLM HTTP sidecar (Python + Ollama)**, and a real **Spotify SQLite catalog** (`88,847` unique tracks ingested from Kaggle's `maharshipandya/spotify-tracks-dataset`).

## Purpose

- Separate **subjective natural-language interpretation** (handled by an LLM) from **deterministic data retrieval and rule enforcement** (handled by classical Java agents) to avoid track hallucinations.
- Demonstrate end-to-end execution with a transparent step-by-step trace (`[STEP 1]` .. `[STEP 6]`) showing how a user query flows across the LLM and the FLASH-MAS agents.

## Current Architecture

Three `CompositeAgent` instances run inside a local `Node` connected via `LocalPylon` and exchange JSON payloads inside `AgentWave` messages:

```text
[STEP 1] User (NL query) ──▶ CoordinatorAgent (Hybrid, FLASH-MAS Java)
[STEP 2]                        ├── HTTP POST /parse ──▶ llm-service/server.py (Ollama / mock)
[STEP 3]                        └── AgentWave (REQUEST) ──▶ CatalogAgent (Classical, 0 LLM)
[STEP 4]                                                       └── AgentWave (PROPOSE) ──▶ PolicyAgent (Classical, 0 LLM)
[STEP 5]                                                                                      ├── ACCEPT / REJECT by rules
[STEP 6] CoordinatorAgent ◀─────────────────────────────────── AgentWave (DECISION) ──────────┘
```

1. **CoordinatorAgent (`CoordinatorShard`)** — hybrid agent that translates natural language into a structured `TrackFilter` via the Python LLM sidecar and orchestrates the agent workflow.
2. **CatalogAgent (`CatalogShard`)** — deterministic retrieval agent that validates/clamps filter bounds and queries `data/spotify.db` for real candidate tracks (`limit * 4`).
3. **PolicyAgent (`PolicyShard`)** — deterministic rule arbiter that enforces strict policies (`allowExplicit`, `excludeArtist`, max 1 track per artist) and logs every `ACCEPT` / `REJECT` decision.

## Project Structure

```text
mockup/
├── pom.xml                                  # Maven build (Java 21, FLASH-MAS, Jackson, SQLite JDBC, JUnit 5)
├── requirements.txt                         # Python dependencies for the LLM sidecar and ingestion
├── prompts/
│   └── query_parser_system.txt              # System prompt defining the 18-field JSON TrackFilter schema
├── llm-service/
│   └── server.py                            # Local HTTP sidecar (/health, /parse) for Ollama or offline mock
├── scripts/
│   ├── ingest_kaggle.py                     # Imports Kaggle dataset.csv into indexed data/spotify.db
│   └── run.ps1                              # Starts sidecar, runs Java entry point, and stops sidecar cleanly
└── src/
    ├── main/java/ro/upb/licenta/basic/
    │   ├── Main.java                        # CLI entry point booting FLASH-MAS and printing results
    │   ├── shard/                           # FLASH-MAS agent shards (behavior modules)
    │   │   ├── CoordinatorShard.java        # Agent 1 shard: LLM call + AgentWave orchestration
    │   │   ├── CatalogShard.java            # Agent 2 shard: filter validation + SQLite query
    │   │   └── PolicyShard.java             # Agent 3 shard: strict rule evaluation + audit log
    │   ├── llm/                             # LLM integration layer
    │   │   └── LlmClient.java               # Functional HTTP client calling Python /parse
    │   ├── util/                            # Infrastructure and serialization utilities
    │   │   └── Utils.java                   # FLASH-MAS entity assembly and Jackson JSON helpers
    │   └── model/                           # Shared JSON data models (standard Java classes)
    │       ├── TrackFilter.java
    │       ├── LlmParseResponse.java
    │       ├── Track.java
    │       ├── CatalogRequest.java
    │       ├── PolicyRequest.java
    │       ├── DecisionItem.java
    │       └── QueryResult.java
    └── test/java/ro/upb/licenta/basic/
        └── BasicFlashMasTest.java           # JUnit 5 integration tests over temporary SQLite DBs
```

## Classes and Methods

### Entry Point (`ro.upb.licenta.basic`)

- **`Main`** — Boots the local FLASH-MAS deployment, submits one user query, and prints the final selected tracks.
  - `main(String[] args)` — Parses CLI arguments (`--prompt`, `--db`, `--llm-url`, `--show-prompt`), starts `Node` and all three agents, runs `CoordinatorShard.query`, prints the result, and stops `Node`.

### Agent Shards (`ro.upb.licenta.basic.shard`)

- **`CoordinatorShard`** — Hybrid FLASH-MAS shard (`Agent 1`) coordinating natural-language parsing and multi-agent execution.
  - `CoordinatorShard(LlmClient)` — Registers the shard under the `"coordinator"` designation and stores the `LlmClient`.
  - `query(String, boolean)` — Calls the LLM, dispatches a `CatalogRequest` `AgentWave` to `CatalogAgent`, and blocks on a `CompletableFuture` up to 15s for the final decision.
  - `signalAgentEvent(AgentEvent)` — Receives the `DECISION` `AgentWave` from `PolicyAgent` and completes the waiting `CompletableFuture` with the deserialized `QueryResult`.
- **`CatalogShard`** — Classical deterministic retrieval shard (`Agent 2`, 0 LLM calls) backed by SQLite.
  - `CatalogShard(Path)` — Registers the shard under the `"catalog"` designation and configures the SQLite JDBC URL.
  - `signalAgentEvent(AgentEvent)` — Validates incoming `CatalogRequest` filters, queries SQLite for `limit * 4` candidates, and forwards a `PolicyRequest` `AgentWave` to `PolicyAgent`.
  - `validateFilter(TrackFilter)` — Clamps numeric bounds, normalizes text fields, and swaps inverted `min > max` intervals (using helpers `trimToNull`, `clampInteger`, and `clampUnit`).
  - `queryCandidates(TrackFilter, int)` — Builds and executes a parameterized SQLite `SELECT` query ordered by `popularity DESC, id ASC` (using helper `appendCondition`).
- **`PolicyShard`** — Classical deterministic arbiter shard (`Agent 3`, 0 LLM calls) enforcing strict rules.
  - `PolicyShard()` — Registers the shard under the `"policy"` designation.
  - `signalAgentEvent(AgentEvent)` — Evaluates proposed candidates against explicit, excluded-artist, and max-one-track-per-artist rules, logs each verdict, and sends the `QueryResult` back to `CoordinatorAgent`.

### LLM Integration (`ro.upb.licenta.basic.llm`)

- **`LlmClient`** — Functional interface decoupling Java agents from the Python LLM HTTP sidecar.
  - `parseQuery(String)` — Translates a natural-language query into an `LlmParseResponse`.
  - `http(String)` — Creates an `LlmClient` backed by `java.net.http.HttpClient` calling `POST /parse` with a 5s connect timeout and 180s request timeout.

### Utilities (`ro.upb.licenta.basic.util`)

- **`Utils`** — Provides static helpers for FLASH-MAS agent setup, configuration maps, and JSON serialization.
  - `createAndRegisterAgent(Node, LocalPylon, String, AgentShard)` — Assembles a `CompositeAgent` with `LocalPylon`/`Node` contexts, installs `SimpleLocalMessaging` plus the domain shard, and registers it on the node.
  - `createParameterMap(String, String...)` — Builds a FLASH-MAS `MultiTreeMap` populated with the entity name and optional key-value pairs.
  - `toJson(Object)` — Serializes any Java model object into a JSON string using Jackson.
  - `fromJson(String, Class<T>)` — Deserializes a JSON string into the requested target Java class.

### Data Models (`ro.upb.licenta.basic.model`)

Each model class exposes a no-argument constructor (plus a full constructor where concise) and standard JavaBean getters/setters for Jackson JSON mapping:

- **`TrackFilter`** — Holds all 18 SQL and policy filter attributes (`title`, `artist`, `excludeArtist`, `genre`, min/max `durationSeconds`, `bpm`, `energy`, `valence`, `danceability`, `popularity`, `allowExplicit`, `limit`).
- **`LlmParseResponse`** — Wraps the parsed `TrackFilter` alongside LLM telemetry (`model`, `mode`, `latencyMs`, `systemPrompt`, `rawResponse`).
- **`Track`** — Represents one real Spotify track row from SQLite (`id`, `title`, `artist`, `genre`, `durationSeconds`, `bpm`, `energy`, `valence`, `danceability`, `popularity`, `explicit`).
- **`CatalogRequest`** — Payload sent from `CoordinatorAgent` to `CatalogAgent` carrying the raw `TrackFilter` and `replyTo` agent name.
- **`PolicyRequest`** — Payload sent from `CatalogAgent` to `PolicyAgent` carrying the validated filter, candidate `Track` list, `replyTo`, and `catalogNote`.
- **`DecisionItem`** — Audit entry recording one candidate's title, artist, `ACCEPT`/`REJECT` verdict, and rule reason.
- **`QueryResult`** — Final response returned to `CoordinatorAgent` containing the validated filter, selected tracks, audit decisions, candidate count, and summary.

### Tests (`ro.upb.licenta.basic`)

- **`BasicFlashMasTest`** — End-to-end JUnit 5 suite booting all three FLASH-MAS agents over temporary SQLite catalogs and stubbed `LlmClient` responses.
  - `threeFlashMasAgentsTraceAndEnforcePolicies(Path)` — Verifies that explicit tracks, excluded artists, and duplicate artists are rejected while valid tracks are accepted.
  - `validateFilterAndExtendedTrackFilterAttributes(Path)` — Verifies filter bound clamping, interval swapping, and extended SQL/policy attributes (`artist`, `maxEnergy`, `maxBpm`, duration, popularity, `allowExplicit`).
  - `insert(...)` — Helper method inserting one track fixture row into the temporary test SQLite database.

### Python Sidecar & Scripts

- **`llm-service/server.py`** — Minimal HTTP/JSON server bridging Java with Ollama (`qwen2.5:7b`) or an offline mock parser.
  - `ollama_parse(...)` — Calls Ollama `/api/chat` with `query_parser_system.txt` and `format=SCHEMA` to enforce structured JSON output.
  - `mock_parse(prompt)` — Deterministic offline regex/keyword parser matching `SCHEMA` for fast testing without Ollama.
  - `make_handler(...)` — Builds the HTTP request handler serving `GET /health` and `POST /parse`.
  - `main()` — Parses CLI flags (`--host`, `--port`, `--mode`, `--model`, `--ollama-url`) and runs `ThreadingHTTPServer`.
- **`scripts/ingest_kaggle.py`** — Imports raw Kaggle Spotify data into a local indexed SQLite database.
  - `ingest(csv_path, db_path)` — Reads `dataset.csv`, deduplicates by `track_id`, filters invalid rows, creates the `tracks` table and indexes, and commits to `spotify.db`.
  - `main()` — Parses `--csv` and `--db` CLI arguments and invokes `ingest`.
- **`scripts/run.ps1`** — PowerShell runner that launches `server.py`, polls `/health`, runs `mvn -o compile exec:java`, and terminates the sidecar in a `finally` block.

## Prerequisites & Run Commands

**Prerequisites:** JDK 21, Maven, `FLASH-MAS` built locally (`mvn install` from `../third_party/FLASH-MAS`), Python `.venv` (`pip install -r requirements.txt`), `data/spotify.db` ingested from Kaggle `dataset.csv`, and Ollama running (`ollama pull qwen2.5:7b` for live mode).

1. **Run JUnit 5 tests (offline):**
   ```powershell
   cd d:\licenta\mockup
   $env:JAVA_HOME = 'C:\Users\Vladut\.jdks\jbr-21.0.11'
   & "$env:USERPROFILE\.m2\wrapper\dists\apache-maven-3.9.11-bin\6mqf5t809d9geo83kj4ttckcbc\apache-maven-3.9.11\bin\mvn.cmd" -o test
   ```
2. **Run live demo with local Ollama (`qwen2.5:7b`):**
   ```powershell
   powershell -ExecutionPolicy Bypass -File scripts\run.ps1 -Mode ollama -Model qwen2.5:7b -ShowPrompt -Prompt "Find 3 energetic fast rock tracks without Imagine Dragons"
   ```
3. **Run fast offline demo (`-Mode mock`):**
   ```powershell
   powershell -ExecutionPolicy Bypass -File scripts\run.ps1 -Mode mock -ShowPrompt -Prompt "Find 3 energetic fast rock tracks without Imagine Dragons"
   ```
