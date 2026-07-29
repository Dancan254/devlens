# Dancan254/jobcrawler#2

**Pull request:** https://github.com/Dancan254/jobcrawler/pull/2
**Title:** refactor(crawler): replace MCP with Java Playwright and add chatbot

A fifty-file refactor. The entity change is the one to look at: `primarySkillsCsv` removed and `primarySkills` added is a storage-shape change that a model reading the diff alone routinely garbles, and that the parser gets right every time.

---

## Verified changes

_Parsed from the Java source at both the base and head commits. These are not model output._

### Endpoints
- `ADDED` **POST /api/chat** — `ChatbotController` (chat(ChatRequest))
- `SIGNATURE_CHANGED` **GET /api/jobs** — `JobController` (PagedResponse<Map<String,Object>> listJobs(String, String, String, String, String, String, int, int, String, String) → PagedResponse<Map<String,Object>> listJobs(String, String, String, String, String, String, Integer, Integer, int, int, String, String))

### Entities
- **JobListing** — added ['region', 'salaryMin', 'primarySkills', 'salaryCurrency', 'salaryMax'], removed ['primarySkillsCsv']

### New migrations
- `V10__widen_location_column.sql`
- `V11__fix_dedup_key_add_link_to_unique_constraint.sql`
- `V12__add_region_to_job_listings.sql`
- `V13__add_missing_indexes.sql`
- `V14__add_fk_job_listings_company.sql`
- `V15__fix_unique_constraint_url_only.sql`
- `V16__migrate_skills_to_array.sql`
- `V17__add_salary_to_job_listings.sql`

### Components touched

```mermaid
flowchart TD
    AgentConfig["AgentConfig"]:::configuration
    AgentController["AgentController"]:::controller
    ApplicationAgent["ApplicationAgent"]:::service
    ApplicationAgentTools["ApplicationAgentTools"]:::component
    AshbyAgent["AshbyAgent"]:::service
    ChatClient["ChatClient"]:::unknown
    ChatbotAgent["ChatbotAgent"]:::service
    ChatbotConfig["ChatbotConfig"]:::configuration
    ChatbotController["ChatbotController"]:::controller
    CompanyController["CompanyController"]:::controller
    CompanyRepository["CompanyRepository"]:::repository
    CompanyService["CompanyService"]:::service
    CrawlAuditRepository["CrawlAuditRepository"]:::unknown
    CrawlController["CrawlController"]:::controller
    CrawlOrchestrator["CrawlOrchestrator"]:::component
    CrawlPipeline["CrawlPipeline"]:::service
    CrawlerAgent["CrawlerAgent"]:::component
    DeduplicationEngine["DeduplicationEngine"]:::service
    GreenhouseAgent["GreenhouseAgent"]:::service
    JobController["JobController"]:::controller
    JobCrawlerTools["JobCrawlerTools"]:::service
    JobListing["JobListing"]:::entity
    JobListingRepository["JobListingRepository"]:::repository
    JobService["JobService"]:::service
    LeverAgent["LeverAgent"]:::service
    ParserAgent["ParserAgent"]:::component
    RegionResolver["RegionResolver"]:::unknown
    RestClient_Builder["RestClient.Builder"]:::unknown
    RobotsCacheRepository["RobotsCacheRepository"]:::unknown
    RobotsChecker["RobotsChecker"]:::service
    SnapshotExtractor["SnapshotExtractor"]:::service
    StatsController["StatsController"]:::controller
    AgentController --> ApplicationAgent
    ApplicationAgent --> ChatClient
    ApplicationAgentTools --> JobService
    AshbyAgent --> RestClient_Builder
    ChatbotAgent --> ChatClient
    ChatbotController --> ChatbotAgent
    CompanyController --> CompanyService
    CompanyService --> CompanyRepository
    CompanyService --> CrawlAuditRepository
    CrawlController --> CompanyRepository
    CrawlController --> CrawlOrchestrator
    CrawlOrchestrator --> CompanyRepository
    CrawlOrchestrator --> CrawlPipeline
    CrawlPipeline --> AshbyAgent
    CrawlPipeline --> CompanyRepository
    CrawlPipeline --> CrawlAuditRepository
    CrawlPipeline --> CrawlerAgent
    CrawlPipeline --> DeduplicationEngine
    CrawlPipeline --> GreenhouseAgent
    CrawlPipeline --> LeverAgent
    CrawlPipeline --> ParserAgent
    CrawlPipeline --> RobotsChecker
    CrawlPipeline --> SnapshotExtractor
    DeduplicationEngine --> JobListingRepository
    DeduplicationEngine --> RegionResolver
    GreenhouseAgent --> RestClient_Builder
    JobController --> JobService
    JobCrawlerTools --> CompanyRepository
    JobCrawlerTools --> CompanyService
    JobCrawlerTools --> CrawlOrchestrator
    JobCrawlerTools --> JobService
    JobService --> CompanyRepository
    JobService --> JobListingRepository
    LeverAgent --> RestClient_Builder
    ParserAgent --> ChatClient
    RobotsChecker --> RobotsCacheRepository
    StatsController --> JobService
    classDef controller fill:#f0196a,stroke:#12121f,color:#ffffff
    classDef service fill:#2d6cdf,stroke:#12121f,color:#ffffff
    classDef repository fill:#1f9d55,stroke:#12121f,color:#ffffff
    classDef entity fill:#8b5cf6,stroke:#12121f,color:#ffffff
    classDef configuration fill:#6b7280,stroke:#12121f,color:#ffffff
    classDef component fill:#0f766e,stroke:#12121f,color:#ffffff
    classDef unknown fill:#12121f,stroke:#6b7280,color:#c9c9d1,stroke-dasharray:4 3
```

---

## Model assessment

_Generated from the diff plus the facts above. Unlike the verified changes, this can be wrong._

**Deployment risk: HIGH** — This PR introduces multiple schema migrations (including data type changes and new constraints), changes the deduplication key, and replaces the core crawling and agent infrastructure. These are high-risk areas for data integrity, operational stability, and API compatibility. There is also a new chatbot endpoint and tool wiring, which may have security and correctness implications.

This refactor replaces the legacy MCP/Anthropic/Claude-based crawling and agent system with a Java Playwright-based crawler and Spring AI-powered agents. It introduces a new chatbot endpoint (/api/chat), adds ATS-specific agents (Ashby, Greenhouse, Lever), and centralizes job/company logic into service classes. The JobListing entity and schema are significantly changed: skills are now stored as a native array, region and salary fields are added, and the deduplication key is now (company_name, application_link). All relevant Flyway migrations are included. The REST API is refactored for consistency and error handling, and the MCP server and related configuration are removed. This is a major, high-risk change that requires careful migration and regression testing.

### Breaking changes
- JobListing entity: removed primarySkillsCsv (String), added primarySkills (String[]), added region, salaryMin, salaryMax, salaryCurrency fields.
  - _Any code or queries expecting the old CSV field will break. Schema migrations are required for compatibility._
- Unique constraint on job_listings changed from (company_name, job_title, location) to (company_name, application_link).
  - _Deduplication and lookups now use application_link as the canonical key. Old code or data relying on the previous constraint may behave incorrectly._
- GET /api/jobs endpoint signature changed: page and size are now Integer (nullable), and minSalary/maxSalary filters were added.
  - _Clients using the old signature may fail if not updated. Query parameter handling has changed._
- Removed MCP/Anthropic/Claude integration and replaced with Spring AI/Playwright/Java-based agents.
  - _Any external tools or clients depending on the MCP server or Anthropic SDK will no longer function._

### Review hotspots
- Flyway migrations V10-V17: correctness of schema changes, data migration for skills and constraints
- JobListingRepository: new queries for skills and region, correctness of array handling
- DeduplicationEngine: region exclusion logic, natural key computation
- JobService: correctness of filtering, especially salary and region
- Playwright-based CrawlerAgent: browser lifecycle, concurrency, and content extraction
- CompanyService: validation and error handling for company CRUD
- API controllers: error handling, backward compatibility, and response shape
- Removal of MCP/Anthropic code: ensure no orphaned dependencies or configuration

### Affected modules
- crawler/Playwright integration
- job listing ingestion and deduplication
- REST API: /api/jobs, /api/companies, /api/stats, /api/agent/apply
- database schema and migrations
- AI agent/chatbot integration
- company management
- job search and filtering
- Spring configuration

---

## Coverage

50 of 50 changed files reached the model (0 dropped) — ~42,446 tokens
