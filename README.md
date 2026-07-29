# DevLens

Pull request analysis for Java/Spring codebases, where the structural claims are **parsed, not
inferred**.

Ask a language model to read a diff and it will confidently invent an endpoint that does not exist.
DevLens parses the Java source at both the base and head commits with JavaParser, works out what
actually changed, and hands those facts to the model as ground truth it is told not to contradict.
The prose can still be wrong. The endpoint and entity lists cannot.

Built with **Java 25**, **Spring Boot 4.1**, **Spring AI 2.0**, PostgreSQL + pgvector, and the Model
Context Protocol.

---

## What it produces

Real output from `Dancan254/jobcrawler#2` — a 50-file refactor:

```
VERIFIED (parsed from source at both commits)
  ADDED             POST /api/chat    → ChatbotController.chat(ChatRequest)
  SIGNATURE_CHANGED GET  /api/jobs    → JobController.listJobs(...) gained two Integer parameters
  ENTITY JobListing  added: region, salaryMax, salaryCurrency, primarySkills, salaryMin
                   removed: primarySkillsCsv
  8 new Flyway migrations
  37 Java sources inspected, 0 unparseable

COVERAGE
  13 of 50 changed files reached the model — 11,967 of a 12,000 token budget
```

That `primarySkillsCsv` → `primarySkills` swap is the kind of change a diff-reading model garbles and
a parser gets right every time.

### It reports what it could not read

Large pull requests exceed any context window, so something gets dropped. The only real question is
whether the system knows what it dropped. DevLens ranks changed files by structural signal — endpoint
changes first, then entities and migrations, then production source, then tests — fills the budget,
and **reports the files that did not fit**. A summary that sounds authoritative while silently
omitting the thing that mattered is the exact failure this project exists to prevent.

---

## How it works

```mermaid
flowchart TD
    REST["POST /api/v1/analyses"]:::entry
    HOOK["POST /api/v1/webhooks/github"]:::entry
    FETCH["Fetch PR + diff"]:::stage
    INSPECT["Parse Java at base and head<br/>JavaParser"]:::stage
    REPORT["Rank files to a token budget<br/>→ structured report"]:::stage
    INDEX["Embed into pgvector"]:::stage
    PUBLISH["Comment on the pull request"]:::stage
    MCP["MCP server"]:::out

    HOOK --> REST
    REST --> FETCH --> INSPECT --> REPORT --> INDEX --> PUBLISH
    INDEX --> MCP

    classDef entry fill:#f0196a,stroke:#12121f,color:#ffffff
    classDef stage fill:#2d6cdf,stroke:#12121f,color:#ffffff
    classDef out fill:#1f9d55,stroke:#12121f,color:#ffffff
```

The REST endpoint is the entry point; the webhook is a thin adapter over it. That is deliberate — a
webhook-first design cannot be exercised without a public tunnel, which makes it undemoable offline.

Analyses run asynchronously on **virtual threads** with status authoritative in Postgres. There is no
message broker: with one app and one consumer, a broker buys nothing a status machine does not already
provide, and calling a single-app job queue "event-driven architecture" is a claim that collapses under
one follow-up question.

---

## Querying the history from your editor

Completed analyses are embedded into pgvector and exposed over MCP, so an AI-powered editor can search
the repository's history by concept rather than by keyword.

```
claude mcp add --transport http devlens http://localhost:8080/mcp
```

| Tool | Does |
| --- | --- |
| `searchChanges` | Semantic search across analysed pull requests |
| `explainPullRequest` | Full report for one analysis |
| `listBreakingChanges` | Pull requests with a removed or altered endpoint |
| `analyzePullRequest` | Start a new analysis |
| `buildArchitecture` | Parse a whole repository into a component graph |
| `describeArchitecture` | How a repository is wired, as a Mermaid diagram |

```
searchChanges("which pull requests changed REST endpoints or the job listing schema")
  → PR #2 in Dancan254/jobcrawler   score 0.4400
    "refactor(crawler): replace MCP with Java Playwright and add chatbot"
```

See [`docs/samples/`](docs/samples/) for real output on four public repositories, including
[dashaun-ai/kirinuki#10](docs/samples/kirinuki-pr-10.md) and
[spring-projects/spring-petclinic](docs/samples/spring-petclinic-architecture.md).

---

## Whole-repository architecture

A pull request diagram covers only what changed. `buildArchitecture` downloads the repository in a
single request, parses every production Java source, and returns the full wiring.

```bash
curl -X POST "localhost:8080/api/v1/architecture?repository=spring-projects/spring-petclinic&ref=main"
```

On `spring-projects/spring-petclinic` — 30 sources, 3.9 seconds:

```
components: 18   dependencies: 6
controller 6 · entity 6 · repository 3 · configuration 2 · component 1

OwnerController  --> OwnerRepository
PetController    --> OwnerRepository
PetController    --> PetTypeRepository
VetController    --> VetRepository
VisitController  --> OwnerRepository
```

Note the absence: **no services**. Petclinic's controllers talk straight to repositories, and the
graph shows that rather than assuming the layering most Spring codebases use.

---

## Running it

```bash
docker compose up -d db                       # Postgres 17 with pgvector, on :5433

export GITHUB_TOKEN=$(gh auth token)          # 60 req/hr unauthenticated — one analysis exhausts it
export AZURE_OPENAI_ENDPOINT=https://<resource>.openai.azure.com
export AZURE_OPENAI_API_KEY=...
export AZURE_OPENAI_EMBEDDING_DEPLOYMENT=text-embedding-3-small

./mvnw spring-boot:run -Dspring-boot.run.profiles=local

curl -X POST localhost:8080/api/v1/analyses \
  -H 'Content-Type: application/json' \
  -d '{"repository":"Dancan254/jobcrawler","pullRequestNumber":2}'
```

`local` runs chat on a local Ollama model; `demo` runs it on Azure OpenAI. Embeddings are Azure on both,
because a vector column holds exactly one model's output.

### Writing to GitHub

Posting a comment requires **two** switches, both off by default: `publishComment` on the request, and
`devlens.github.comments-enabled` globally. Analysing a public repository is a read; commenting on one
is not, and the default must never write to a stranger's pull request.

---

## Re-indexing

Embeddings are rebuilt from the stored report and structural facts, with no model call — so changing
the embedding model costs seconds rather than a full re-analysis.

```bash
curl -X POST localhost:8080/api/v1/analyses/{id}/reindex
curl -X POST "localhost:8080/api/v1/analyses/reindex?repository=owner/name"
```

---

## Narration

An on-demand voiceover script for an analysis, and optionally an MP3. Generated from the stored report
rather than re-analysing, and deliberately **not** a pipeline stage — narration is wanted for content,
not for every pull request, and should not cost money on every run.

```bash
curl -X POST "localhost:8080/api/v1/analyses/{id}/narration?audio=false"   # script only
curl -X POST "localhost:8080/api/v1/analyses/{id}/narration"               # script + mp3
curl -O      "localhost:8080/api/v1/analyses/{id}/narration/audio"
```

The script is written to be read aloud: no markdown, no code punctuation, and model judgements are
hedged ("this looks like a low-risk change") while parsed facts are stated plainly. Audio needs
`DEVLENS_SPEECH_MODEL=openai` and a text-to-speech deployment; without one the endpoint returns a
503 naming the missing deployment rather than failing obscurely.

---

## What it does not do

- **Java and Spring only.** The deep analysis is JavaParser-based. Other languages get nothing.
- **Source fetching is sequential** — roughly a minute on a 37-file pull request.
- No Kafka, no video generation, no Slack or Teams delivery. Deliberately out of scope.

---

## Testing

```bash
./mvnw clean verify     # 98 tests; Testcontainers starts Postgres + pgvector
```

Integration tests run against real Postgres — mocking the database makes the test lie. The GitHub API
is stubbed at the HTTP boundary. Contract tests hit the real GitHub API and are skipped unless
`GITHUB_TOKEN` is set.
