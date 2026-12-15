# Prerequisites

Install these once. Versions are the ones the project is tested with.

| Tool | Version | Used for | Check |
| --- | --- | --- | --- |
| JDK | 21 (LTS) | Building and running the Java services | `java -version` |
| Docker Desktop | 4.x or newer, 6 GB+ memory | Postgres, Redpanda, and integration tests | `docker info` |
| Git | any recent | Source control | `git --version` |
| Python | 3.11+ | Only for previewing the docs site | `python --version` |

You do **not** need to install Gradle: the repository ships the Gradle wrapper
(`gradlew` / `gradlew.bat`), which uses the right version automatically.

## If you have several JDKs

Gradle compiles with a Java 21 toolchain no matter which JDK runs Gradle itself. If Gradle
cannot find a JDK 21, point `JAVA_HOME` at one before running it:

```powershell
$env:JAVA_HOME = "C:\Program Files\Java\jdk-21"
```

```bash
export JAVA_HOME=/path/to/jdk-21
```

## Ports used

| Port | What |
| --- | --- |
| 5432 | Postgres |
| 19092 | Redpanda (Kafka API) for apps on your machine |
| 9644 | Redpanda admin API |
| 8080 | Redpanda Console (web UI) |
| 8081 | order-svc |
| 8082 | inventory-svc |

If one is taken, stop the other program or change the port in `docker-compose.yml` or the
service's `PORT` environment variable.
