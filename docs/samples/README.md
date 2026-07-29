# Samples

Real output, not illustrations. Every page here was produced by running DevLens against a public
repository and pasting what came back — including the coverage numbers, which say how much of each
pull request actually reached the model.

Chat and embeddings ran on Azure OpenAI (`gpt-4.1`, `text-embedding-3-large` reduced to 768
dimensions).

## Pull request analyses

| Sample | Pull request | Why it is here |
| --- | --- | --- |
| [kirinuki#10](kirinuki-pr-10.md) | [dashaun-ai/kirinuki#10](https://github.com/dashaun-ai/kirinuki/pull/10) | Two files. Nothing structural changed, and the report says so rather than inventing findings. |
| [jobcrawler#2](jobcrawler-pr-2.md) | [Dancan254/jobcrawler#2](https://github.com/Dancan254/jobcrawler/pull/2) | Fifty files. An entity field was renamed in a way diff-reading models routinely garble. |

## Repository architecture

| Sample | Repository | Why it is here |
| --- | --- | --- |
| [spring-petclinic](spring-petclinic-architecture.md) | [spring-projects/spring-petclinic](https://github.com/spring-projects/spring-petclinic) | Third-party code. The graph shows it has **no service layer** — controllers depend straight on repositories. |
| [kirinuki](kirinuki-architecture.md) | [dashaun-ai/kirinuki](https://github.com/dashaun-ai/kirinuki) | A pipeline codebase rather than a CRUD one, so the shape looks entirely different. |

## Reading these

Each analysis separates **verified changes** — endpoints, entity fields and migrations parsed from
the Java source at both commits — from the **model assessment**, which is prose generated from the
diff. The first cannot be wrong about what changed. The second can, and is labelled so.

Diagrams are Mermaid and render inline on GitHub.

## Reproducing

```bash
curl -X POST localhost:8080/api/v1/analyses \
  -H 'Content-Type: application/json' \
  -d '{"repository":"dashaun-ai/kirinuki","pullRequestNumber":10}'

curl -X POST "localhost:8080/api/v1/architecture?repository=spring-projects/spring-petclinic&ref=main"
```

Nothing here was posted to the pull requests themselves. Commenting requires two switches that are
both off by default — see the readme.
