# Continuous Integration

GitHub Actions runs the test suite on **every push and pull request**
(`.github/workflows/tests.yml`):

| Step | Action |
|---|---|
| Checkout | `actions/checkout@v4` |
| Setup Java | `actions/setup-java@v4`, Temurin **27**, Maven cache |
| Run tests | `./mvnw test` |

!!! tip
    `mvnw` must be executable in git (`git update-index --chmod=+x mvnw`), and
    `.gitattributes` forces LF line endings for it so the wrapper runs on Linux runners
    even when committed from Windows.
