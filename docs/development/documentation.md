# Documentation

The project has two kinds of documentation.

## API reference (Swagger / OpenAPI)

Generated at runtime by springdoc from:

- `config/OpenApiConfig`: title, description, version, contact, tags
- `@Tag`, `@Operation`, `@Parameter`, `@ApiResponses` on controllers
- `@Schema` on DTOs

Available at `/swagger-ui/index.html` and `/v3/api-docs` while the app is running.

## This site (MkDocs)

Sources are in `docs/`, configuration in `mkdocs.yml`, theme
[Material for MkDocs](https://squidfunk.github.io/mkdocs-material/).

```bash
python -m venv .venv
# Linux/macOS
source .venv/bin/activate
# Windows
.venv\Scripts\activate

pip install -r docs/requirements.txt
mkdocs serve          # live preview on http://127.0.0.1:8000
mkdocs build          # static site in ./site (git-ignored)
```

Optionally publish it to GitHub Pages:

```bash
mkdocs gh-deploy
```
