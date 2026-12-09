---
sessionId: session-261208-174257-wevw
---

# Requirements

### Overview & Goals
Runnable Quarkus REST service storing notes in H2, with CRUD and strict team isolation.

### Scope
- In: Note CRUD, JWT auth, team-based access control, H2 persistence, tests.
- Out: UI, user management/registration, sharing notes across teams, token issuing (tokens are issued externally; a dev test-token helper only for tests).

### Functional Requirements
- POST /notes, GET /notes, GET /notes/{id}, PUT /notes/{id}, DELETE /notes/{id}.
- A caller sees and modifies only notes belonging to the team in their JWT `team` claim.
- Access to another team's note returns 404 (no existence leak). Missing/invalid token returns 401.
- Validation: title required, max lengths.

# Technical Design

### Current Implementation
Currently a Gradle Quarkus project (Java 21): `build.gradle`, `gradle.properties` (platform `io.quarkus.platform:quarkus-bom:4.0.1`), `settings.gradle`, `gradlew*`; there is no `pom.xml`. Existing dependencies: quarkus-rest, rest-jackson, jdbc-h2, smallrye-jwt, arc, quarkus-junit, rest-assured. Only the sample `com.example.ExampleResource` (/hello) and its tests exist; application.properties is present.

### Key Decisions
- Build: Maven. Create `pom.xml` (groupId `com.example`, version `1.0-SNAPSHOT`, Java 21 via `maven.compiler.release`, `-parameters`, UTF-8) importing `quarkus-bom` at the version from `gradle.properties`, with `quarkus-maven-plugin` (build, generate-code, generate-code-tests) and `maven-surefire-plugin` (JBoss LogManager property). Carry over the existing dependencies; add hibernate-orm-panache, hibernate-validator and smallrye-jwt-build (test scope). Add the Maven wrapper (`mvnw`, `mvnw.cmd`, `.mvn/wrapper`) and remove Gradle files (`build.gradle`, `settings.gradle`, `gradle.properties`, `gradlew*`, `gradle/`) so there is one build tool.
- Persistence: Hibernate ORM with Panache (add `quarkus-hibernate-orm-panache`, `quarkus-hibernate-validator`). H2 file mode (`jdbc:h2:file:./data/notes`) so data survives restarts; in-memory for tests.
- Security: SmallRye JWT (already a dependency). Team comes from a `team` claim; `@RolesAllowed("user")` on resource. Verification via public key in config.
- Isolation: team ID is never taken from the request body or path; every query filters by `id AND teamId` taken from `JsonWebToken`. Enforced in a service layer, not the resource.
- Schema: `drop-and-create` for dev/test, `update` otherwise (Flyway is a possible later step).

### Proposed Changes
- `Note` entity: id, teamId, title, content, createdBy, createdAt, updatedAt.
- `NoteRepository` (Panache): findByIdAndTeam, listByTeam, deleteByIdAndTeam.
- `NoteService`: resolves team from `JsonWebToken`, performs scoped operations, throws NotFoundException when out of scope.
- `NoteResource` at /notes, with DTOs `NoteRequest` (validated) and `NoteResponse`.
- Remove or secure ExampleResource.
- application.properties: datasource, JWT public key/issuer, hibernate settings.

### Architecture Diagram
```mermaid
graph LR
C[Client + JWT] --> R[NoteResource]
R --> S[NoteService]
S --> P[NoteRepository]
P --> D[(H2)]
S --> J[JsonWebToken team claim]
```

### Risks
- H2 is not for heavy production use; acceptable per requirement.
- Missing team claim must yield 403/401, never an unscoped query.
- Keys in test resources must not be used in production.

# Testing

### Validation Approach
`@QuarkusTest` with RestAssured and test-generated JWTs (smallrye-jwt-build, test keypair).

### Key Scenarios
- Full CRUD as team A.
- Team B cannot get, list, update or delete team A's notes (404 / empty list).
- No or invalid token gives 401.
- Invalid payload gives 400.

### Test Changes
Update ExampleResourceTest if the hello endpoint is removed; add NoteResourceTest.

# Delivery Steps

### ✓ Step 1: Migrate build to Maven and add persistence layer
The project builds with Maven and notes can be stored and queried per team in H2.

- Create `pom.xml` (quarkus-bom, quarkus-maven-plugin, surefire, existing dependencies plus hibernate-orm-panache and hibernate-validator) and the Maven wrapper.
- Remove Gradle build files; verify `mvnw compile` and the existing `/hello` test pass.
- Configure H2 datasource and hibernate in application.properties.
- Create Note entity and NoteRepository with team-scoped queries.

### ✓ Step 2: Configure JWT security and team resolution
Requests are authenticated and the team is derived from the token.

- Configure smallrye-jwt verification keys and issuer in application.properties.
- Add NoteService that reads the team claim from JsonWebToken and rejects tokens without it.
- Secure endpoints with @RolesAllowed.

### ✓ Step 3: Implement Notes CRUD REST API
Create, read, update and delete endpoints work with team isolation.

- Add NoteResource, NoteRequest and NoteResponse DTOs with validation.
- Return 404 for out-of-team notes.
- Remove or secure ExampleResource.

### ✓ Step 4: Add tests for CRUD and team isolation
Automated tests prove the behavior.

- Add test keys and a JWT helper.
- Write NoteResourceTest for CRUD, cross-team denial, 401 and validation.
- Update the existing ExampleResourceTest; document Maven commands in README (`mvnw quarkus:dev`, `mvnw test`, `mvnw package`).