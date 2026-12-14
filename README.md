# GraciaRevive Server Registry

![Java](https://img.shields.io/badge/Java-ED8B00?style=for-the-badge&logo=openjdk&logoColor=white)
![Maven](https://img.shields.io/badge/Maven-C71A36?style=for-the-badge&logo=apachemaven&logoColor=white)
![MariaDB](https://img.shields.io/badge/MariaDB-003545?style=for-the-badge&logo=mariadb&logoColor=white)
![MySQL](https://img.shields.io/badge/MySQL-4479A1?style=for-the-badge&logo=mysql&logoColor=white)
![Docker](https://img.shields.io/badge/Docker-2496ED?style=for-the-badge&logo=docker&logoColor=white)

A modern **Java 21** command-line utility built from the ground up for **GraciaRevive** game-engine registration and identity management. It provides 256-bit cryptographically secure `HexId` generation, atomic file writing with strict OS permissions, database schema initialization/migration, automatic OS language detection, and full Docker support.

## Features
- **Java 21 Architecture**: Built with immutable `record` models, direct JDBC (`DriverManager`), and zero framework bloat.
- **Database Support**: Automatic dialect detection for **MariaDB** and **MySQL**, with automatic schema initialization and column migration (`game_servers.sql`).
- **Security First**:
  - Cryptographically secure 256-bit `HexId` generation (`SecureRandom`).
  - Atomic file writes (`ATOMIC_MOVE`) with strict owner-only permissions (POSIX `600` on Linux, owner-only ACL on Windows).
  - Sensitive byte arrays wiped from memory (`Arrays.fill`) immediately after use.
  - Automatic database rollback if writing `hexid.properties` fails.
- **Multi-Language Support (9 Languages)**: Automatically detects the operating system locale (`ro`, `en`, `es`, `el`, `ru`, `pt`, `it`, `de`, `nl`), with optional CLI override.
- **Docker Ready**: Multi-stage build using **BellSoft Liberica JDK/JRE 21** running as a non-root user.

## Requirements
- **BellSoft Liberica JDK 21** (recommended default) or any compatible **Java 21+** distribution (or **Docker Desktop / Docker Engine**)
- **Maven 3.9+** (for building from source)
- **MariaDB** `12.3 (LTS)`, `11.8 (LTS)`, `11.4 (LTS)` or **MySQL** `8.4 (LTS)`, `9.7 (LTS)`

## Option 1: Native Build & Run (Windows / Linux)
Build the standalone Fat JAR (`target/server_registry.jar`) and deployment archive (`target/server_registry.zip`):
```bash
mvn clean package
```

Extract `server_registry.zip`, configure `.env` or `config/database.properties`, and launch:
- **Windows**: `start_registry.bat`
- **Linux**: `./start_registry.sh`

### Optional CLI Arguments
- Force a specific language (`ro`, `en`, `es`, `el`, `ru`, `pt`, `it`, `de`, `nl`):
  ```bash
  start_registry.bat es
  # or
  java -jar server_registry.jar --lang=pt
  ```
- Specify a custom base directory:
  ```bash
  java -jar server_registry.jar --base-dir=/opt/graciarevive/auth
  ```

## Option 2: Run with Docker Compose
1. Ensure **Docker Desktop** (or Docker Engine on Linux) is running.
2. Update database credentials and default language (`--lang=ro`, `en`, etc.) in `docker-compose.yml`.
3. Launch the containerized CLI (generated `hexid.properties` files are automatically saved to `./hexid` on your host):
   - **Windows (Quick Launch)**: Double-click **`start_docker.bat`** (or run `start_docker.bat es` from terminal to override the language).
   - **Manual CLI / Linux**:
     ```bash
     docker compose run --rm --build server-registry
     ```

