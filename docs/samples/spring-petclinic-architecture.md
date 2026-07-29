# spring-projects/spring-petclinic — architecture

**Repository:** https://github.com/spring-projects/spring-petclinic
**Ref:** `main`

Third-party code, written by people who have never heard of this tool.

The notable result is an absence: **no services**. Petclinic's controllers depend straight on repositories. The graph reports the wiring the code declares rather than the layering a Spring codebase is assumed to have.

---

**30 production sources → 18 components, 6 dependencies**

component 1 · configuration 2 · controller 6 · entity 6 · repository 3

```mermaid
flowchart TD
    CacheConfiguration["CacheConfiguration"]:::configuration
    CrashController["CrashController"]:::controller
    Owner["Owner"]:::entity
    OwnerController["OwnerController"]:::controller
    OwnerRepository["OwnerRepository"]:::repository
    Pet["Pet"]:::entity
    PetController["PetController"]:::controller
    PetType["PetType"]:::entity
    PetTypeFormatter["PetTypeFormatter"]:::component
    PetTypeRepository["PetTypeRepository"]:::repository
    Specialty["Specialty"]:::entity
    Vet["Vet"]:::entity
    VetController["VetController"]:::controller
    VetRepository["VetRepository"]:::repository
    Visit["Visit"]:::entity
    VisitController["VisitController"]:::controller
    WebConfiguration["WebConfiguration"]:::configuration
    WelcomeController["WelcomeController"]:::controller
    OwnerController --> OwnerRepository
    PetController --> OwnerRepository
    PetController --> PetTypeRepository
    PetTypeFormatter --> PetTypeRepository
    VetController --> VetRepository
    VisitController --> OwnerRepository
    classDef controller fill:#f0196a,stroke:#12121f,color:#ffffff
    classDef repository fill:#1f9d55,stroke:#12121f,color:#ffffff
    classDef entity fill:#8b5cf6,stroke:#12121f,color:#ffffff
    classDef configuration fill:#6b7280,stroke:#12121f,color:#ffffff
    classDef component fill:#0f766e,stroke:#12121f,color:#ffffff
```
