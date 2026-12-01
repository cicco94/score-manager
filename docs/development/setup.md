# Development Setup

## Requirements

- **JDK 27** (e.g. [Eclipse Temurin](https://adoptium.net/))
- **Docker** (for Testcontainers integration tests and image builds)
- An IDE with **Lombok** support (IntelliJ IDEA: enable *annotation processing*)
- Optional: **Python 3** to build this documentation site

## Build

```bash
./mvnw clean package          # compile, test, build target/score-manager-0.0.1-SNAPSHOT.jar
./mvnw clean package -DskipTests
java -jar target/score-manager-0.0.1-SNAPSHOT.jar
```

## Annotation processing

The build uses three annotation processors, configured in `maven-compiler-plugin`:

| Processor | Purpose |
|---|---|
| Lombok | Generates getters, setters, builders, constructors |
| MapStruct | Generates `ScoreMapperImpl` at compile time (`target/generated-sources/annotations`) |
| lombok-mapstruct-binding | Makes MapStruct see Lombok-generated accessors |

If the IDE reports that `ScoreMapperImpl` is missing, run `./mvnw compile` once.

## Project layout

```
score-manager/
├── .github/workflows/tests.yml   # CI: runs ./mvnw test
├── docs/                         # MkDocs sources (this site)
├── mkdocs.yml                    # MkDocs configuration
├── dockerfile                    # Multi-stage Docker build
├── pom.xml
└── src/
    ├── main/
    │   ├── java/com/academy/scoremanager/
    │   │   ├── annotation/   # @RateLimit
    │   │   ├── aspect/       # RateLimitAspect
    │   │   ├── config/       # OpenApiConfig
    │   │   ├── controller/   # ScoreController (GET/POST /scores)
    │   │   ├── dao/          # ScoreDao (Mongo document)
    │   │   ├── dto/          # Score (API model)
    │   │   ├── mapper/       # ScoreMapper (MapStruct)
    │   │   ├── repository/   # ScoreRepository
    │   │   └── service/      # ScoreService
    │   └── resources/
    │       ├── application.yaml
    │       └── application-local.yaml   # git-ignored, your secrets
    └── test/java/com/academy/scoremanager/
```

## Adding a new endpoint

1. Add the method to a controller and document it with `@Operation`, `@Parameter` and
   `@ApiResponses` so it shows up correctly in Swagger UI.
2. Add `@RateLimit(seconds = N)` if it must be throttled.
3. Annotate new DTOs with `@Schema` (description and example on every field) and with Bean
   Validation constraints (`@NotNull`, `@NotBlank`, ...); use `@Valid` on `@RequestBody` parameters.
4. Write a `@WebMvcTest` for the controller and a unit test for the service.
5. Document the endpoint in `docs/api/` and add it to `nav` in `mkdocs.yml`.
