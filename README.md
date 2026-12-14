<div align="center">
  <img src="assets/images/banner.png" alt="GraciaRevive Server Registry Banner" width="350" />
  
# GraciaRevive Server Registry

**GraciaRevive Server Registry** is a Java 21 command-line utility for registering game servers and managing their secure `HexId` identities.

It can initialize and migrate the database, generate cryptographically secure 256-bit identities, and store them as owner-protected `hexid.properties` files.

## CLI Preview

<div align="center">
  <img src="assets/images/cli-preview.png.png" alt="GraciaRevive Server Registry Main Menu" width="760" />
</div>

## Table of Contents

- [Features](#features)
- [Requirements](#requirements)
- [Quick Start with Docker](#quick-start-with-docker)
- [Native Build and Run](#native-build-and-run)
- [Configuration](#configuration)
- [Command-Line Arguments](#command-line-arguments)
- [Generated Files](#generated-files)
- [Database Schema](#database-schema)
- [Troubleshooting](#troubleshooting)
- [Project Structure](#project-structure)
- [Project Architecture](#project-architecture)

## Features

- **Java 21 architecture** with immutable `record` models and direct JDBC access.
- **MariaDB and MySQL support** with automatic database-dialect detection.
- **Secure identity generation** using `SecureRandom` to create 256-bit `HexId` values.
- **Protected identity files** with atomic writes and restrictive permissions:
  - POSIX systems: owner-only file mode `600`.
  - Windows: owner-only ACL applied where supported.
- **Database initialization and migration** through `schema/game_servers.sql`.
- **Automatic locale detection** with nine built-in languages.
- **Docker support** using a multi-stage BellSoft Liberica JDK/JRE 21 image and a non-root runtime user.
- **Deployment archive** containing the executable JAR, configuration, schema, and launch scripts.

## Requirements

Choose one of the following runtime methods:

| Method | Requirements |
|---|---|
| Native | Java 21 or newer |
| Build from source | Java 21 or newer and Maven |
| Docker | Docker Desktop or Docker Engine with Docker Compose |

Supported database engines:

- MariaDB
- MySQL 8 or newer

MariaDB and MySQL JDBC drivers are bundled in the application. You do not need to install a JDBC driver separately.

## Quick Start with Docker

The provided Docker Compose setup runs the interactive CLI and stores generated identities and logs on the host.

### 1. Configure Docker Compose

Edit `docker-compose.yml` and set the database connection:

```yaml
environment:
  GRACIA_DB_MODE: "ipv4"
  GRACIA_DB_URL: "jdbc:mariadb://host.docker.internal:3306/auth?sslMode=TRUST"
  GRACIA_DB_USER: "root"
  GRACIA_DB_PASSWORD: "change-me"
  LANG: "ro_RO.UTF-8"
```

The default command starts the English interface:

```yaml
command: ["--lang=en"]
```

Supported values are `ro`, `en`, `es`, `el`, `ru`, `pt`, `it`, `de`, and `nl`.

### 2. Start the application

**Windows:**

Double-click `start_docker.bat`, or run:

```bat
start_docker.bat en
```

**Docker CLI:**

```bash
docker compose run --rm --build server-registry
```

Override the configured language for a single run:

```bash
docker compose run --rm --build server-registry --lang=pt
```

The Compose setup mounts:

| Container path | Host path |
|---|---|
| `/app/hexid` | `./hexid` |
| `/app/logs` | `./logs` |

## Native Build and Run

### Build

```bash
mvn clean package
```

This creates:

- `target/server_registry.jar`: executable fat JAR.
- `target/server_registry.zip`: native deployment archive.

### Extract and configure

Extract `target/server_registry.zip` into a deployment directory. The archive contains:

```text
server_registry.jar
start_registry.bat
start_registry.sh
.env
config/
schema/
```

### Configure and launch

**Windows:**

```bat
start_registry.bat
```

**Linux:**

```bash
chmod +x start_registry.sh
./start_registry.sh
```

The scripts verify Java 21+, load `.env`, configure UTF-8 and the UTC timezone, and launch the JAR.

You can also launch the JAR directly:

```bash
java -jar server_registry.jar
```

## Configuration

Configuration can be supplied through environment variables or `config/database.properties`.

Environment variables take precedence over values in the properties file.

### `.env`

The native launch scripts automatically load `.env` from the deployment directory.

```dotenv
GRACIA_DB_MODE=ipv4
GRACIA_DB_URL=jdbc:mariadb://127.0.0.1:3306/auth?sslMode=DISABLED
GRACIA_DB_USER=gracia
GRACIA_DB_PASSWORD=change-me
```

### Supported database variables

| Variable | Description |
|---|---|
| `GRACIA_DB_MODE` | Database connection mode. Use `ipv4` or `ipv6` as appropriate. |
| `GRACIA_DB_URL` | JDBC URL, including database name and SSL options. |
| `GRACIA_DB_USER` | Database username. |
| `GRACIA_DB_PASSWORD` | Database password. |

### MariaDB example

```properties
db.mode=ipv4
db.url.ipv4=jdbc:mariadb://127.0.0.1:3306/auth?sslMode=DISABLED
db.user=gracia
db.password=change-me
```

For a trusted TLS connection:

```properties
db.url.ipv4=jdbc:mariadb://127.0.0.1:3306/auth?sslMode=TRUST
```

### MySQL example

```properties
db.mode=ipv4
db.url.ipv4=jdbc:mysql://127.0.0.1:3306/auth?sslMode=DISABLED&allowPublicKeyRetrieval=true
db.user=gracia
db.password=change-me
```

For a TLS connection:

```properties
db.url.ipv4=jdbc:mysql://127.0.0.1:3306/auth?sslMode=REQUIRED&allowPublicKeyRetrieval=true
```

> Do not commit real passwords. When using Docker, prefer a private `.env` file or Docker secrets for production deployments.

## Command-Line Arguments

### Language

The application detects the operating system locale automatically. Override it with `--lang`:

```bash
java -jar server_registry.jar --lang=ro
java -jar server_registry.jar --lang=en
java -jar server_registry.jar --lang=es
```

Native launch scripts accept the same language:

```bat
start_registry.bat pt
```

```bash
./start_registry.sh de
```

Supported languages:

| Code | Language |
|---|---|
| `ro` | Romanian |
| `en` | English |
| `es` | Spanish |
| `el` | Greek |
| `ru` | Russian |
| `pt` | Portuguese |
| `it` | Italian |
| `de` | German |
| `nl` | Dutch |

### Custom base directory

Use `--base-dir` to change the directory containing `config`, `schema`, `hexid`, and logs:

```bash
java -jar server_registry.jar --base-dir=/opt/graciarevive/auth
```

The directory must be readable and writable by the user running the application.

## Generated Files

### Hex identity files

When a server is registered or a key is rotated, the application writes:

```text
hexid/hexid.properties
```

The file contains:

```properties
HexID=<256-bit hexadecimal identity>
ServerID=<server id>
```

Identity files are written atomically. On POSIX systems, the file mode is restricted to `600`.

### Logs

Log files are stored in the application base directory:

```text
logs/
```

In Docker, this directory is available at `./logs` on the host.

## Database Schema

The SQL schema is located at:

```text
src/main/resources/schema/game_servers.sql
```

In a native deployment, the file is copied to:

```text
schema/game_servers.sql
```

From the interactive menu, select the database initialization option. The application:

- Detects whether the server is MariaDB or MySQL.
- Creates the required database objects when missing.
- Applies supported schema migrations where needed.

## Troubleshooting

### Java was not found or the version is too old

Verify the installed Java runtime:

```bash
java -version
```

The major version must be 21 or newer.

### Database connection fails

Check that:

- MariaDB or MySQL is running.
- The database host is reachable.
- The database name is correct.
- `GRACIA_DB_URL`, `GRACIA_DB_USER`, and `GRACIA_DB_PASSWORD` are valid.
- The SSL mode matches the database configuration.
- Docker uses `host.docker.internal` only when the database runs on the Docker host.

### Docker cannot connect to a database on the host

On Docker Desktop, `host.docker.internal` can be used to reach the host machine.

On Linux, ensure the host database accepts connections from Docker and use an appropriate network address or service name.

### Generated files are missing

Run the application once from a writable deployment directory and verify the base directory:

```bash
java -jar server_registry.jar --base-dir=/opt/graciarevive/auth
```

The application must have write permission for `hexid`, `logs`, and the configured base directory.

## Project Structure

```text
src/main/java/          Java sources
src/main/resources/     Messages, configuration, and SQL schema
src/assembly/           Native deployment archive definition
scripts/                Windows and Linux launch scripts
Dockerfile              Multi-stage Docker build
docker-compose.yml      Docker Compose runtime configuration
pom.xml                 Maven build and dependencies
```

## Project Architecture

The application follows a clean, layered architecture with strict separation between CLI presentation, configuration loading, database persistence, and cryptographic identity generation:

<div align="center">
  <img src="assets/images/architecture.png" alt="GraciaRevive Server Registry Architecture" width="850" />
</div>
