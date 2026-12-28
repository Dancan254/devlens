[← Back to the README](../README.md)

# More features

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

## Re-indexing

Embeddings are rebuilt from the stored report and structural facts, with no model call — so changing
the embedding model costs seconds rather than a full re-analysis.

```bash
curl -X POST localhost:8080/api/v1/analyses/{id}/reindex
curl -X POST "localhost:8080/api/v1/analyses/reindex?repository=owner/name"
```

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
