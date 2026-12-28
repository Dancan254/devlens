[![DevLens. Pull request analysis. Facts from the parser, words from the model.](docs/images/banner.png)](#running-it)

<div align="center">

**Pull request reports for Java and Spring, based on facts.**<br>
DevLens reads the code itself to find what changed. The AI model only explains it.

### [Run it →](#running-it)

[What you get](#what-it-produces) · [How it works](#how-it-works) · [In your editor](#querying-the-history-from-your-editor) · [More features](docs/features.md)

</div>

Ask a language model to read a diff and it will confidently invent an endpoint that does not exist.
DevLens parses the Java source at both the base and head commits with JavaParser, works out what
actually changed, and hands those facts to the model as ground truth it is told not to contradict.
The prose can still be wrong. The endpoint and entity lists cannot.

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

## How it works

![GitHub sends the pull request diff to JavaParser, which reads the code before and after. The facts go to the AI model, which writes the report. Both are stored in pgvector, and your editor searches them over MCP.](docs/images/architecture.png)

The REST endpoint is the entry point; the webhook is a thin adapter over it. That is deliberate — a
webhook-first design cannot be exercised without a public tunnel, which makes it undemoable offline.

Analyses run asynchronously on **virtual threads** with status authoritative in Postgres. There is no
message broker: with one app and one consumer, a broker buys nothing a status machine does not already
provide, and calling a single-app job queue "event-driven architecture" is a claim that collapses under
one follow-up question.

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

DevLens's own architecture, drawn by DevLens: [`docs/architecture.md`](docs/architecture.md).

## Also in here

- **[Map a whole repository](docs/features.md#whole-repository-architecture):** which controllers, services and repositories depend on each other
- **[Rebuild the search index](docs/features.md#re-indexing)** in seconds, without paying for the analysis again
- **[Turn a report into a voiceover](docs/features.md#narration)** script, or an MP3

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

## Testing

```bash
./mvnw clean verify     # Testcontainers starts Postgres + pgvector
```

Integration tests run against real Postgres — mocking the database makes the test lie. The GitHub API
is stubbed at the HTTP boundary. Contract tests hit the real GitHub API and are skipped unless
`GITHUB_TOKEN` is set.

**Built with** Java 25 · Spring Boot 4.1 · Spring AI 2.0 · PostgreSQL with pgvector · Model Context Protocol

## Who made this

**Ian Dancan** ([@your_javaguy](https://www.youtube.com/@your_javaguy)), a backend engineer in Nairobi who teaches Java and Spring Boot.
