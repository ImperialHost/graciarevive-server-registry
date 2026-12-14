#!/usr/bin/env bash
set -euo pipefail

# Ensure all newly created files (e.g., hexid.properties, logs) have restrictive 600 permissions
umask 077

# Navigate to the script directory
cd "$(dirname "$(readlink -f "$0")")"

# 1. Check if Java exists in PATH
if ! command -v java >/dev/null 2>&1; then
    echo "[ERROR] Java 21+ is not installed or not in PATH."
    exit 1
fi

# 2. Verify that Java version is 21 or newer
JAVA_VER=$(java -version 2>&1 | awk -F '"' '/version/ {print $2}' | cut -d'.' -f1)
if [[ -z "$JAVA_VER" || ! "$JAVA_VER" =~ ^[0-9]+$ || "$JAVA_VER" -lt 21 ]]; then
    echo "[ERROR] Java 21+ is required (found: ${JAVA_VER:-unknown})."
    exit 1
fi

# 3. Check if the compiled JAR file exists
JAR_FILE="server_registry.jar"
if [[ ! -f "$JAR_FILE" ]]; then
    echo "[ERROR] Missing ${JAR_FILE}. Run 'mvn clean package' first."
    exit 1
fi

# 4. Safely load environment variables from .env if present (no code execution, strips Windows CRLF)
if [[ -f ".env" ]]; then
    while IFS='=' read -r key value || [[ -n "$key" ]]; do
        # Strip Windows CR (\r) and leading/trailing whitespace from key
        key="${key//$'\r'/}"
        key="${key#"${key%%[![:space:]]*}"}"
        key="${key%"${key##*[![:space:]]}"}"

        # Skip blank lines and comments
        [[ -z "$key" || "$key" == \#* ]] && continue

        # Validate environment variable name format
        if [[ ! "$key" =~ ^[a-zA-Z_][a-zA-Z0-9_]*$ ]]; then
            echo "[WARN] Skipping invalid .env key: $key"
            continue
        fi

        value="${value//$'\r'/}"

        # Strip optional surrounding single or double quotes
        if [[ "$value" =~ ^\"(.*)\"$ ]]; then
            value="${BASH_REMATCH[1]}"
        elif [[ "$value" =~ ^\'(.*)\'$ ]]; then
            value="${BASH_REMATCH[1]}"
        fi

        export "$key=$value"
    done < ".env"
fi

# 5. Optional language override via CLI argument ('ro', 'en', 'es', 'el', 'ru', 'pt', 'it', 'de', 'nl'); defaults to OS locale
LANG_OPT=()
if [[ $# -ge 1 ]]; then
    ARG_LANG="${1,,}"
    case "$ARG_LANG" in
        ro|en|es|el|ru|pt|it|de|nl)
            LANG_OPT+=("-Dapp.language=${ARG_LANG}")
            ;;
    esac
fi

clear

echo "==============================="
echo "  GraciaRevive Server Registry"
echo "==============================="
echo ""

# 6. Launch application and capture exit code
set +e
java \
 -Xms32M -Xmx128M \
 -Dfile.encoding=UTF-8 \
 -Duser.timezone=UTC \
 "${LANG_OPT[@]}" \
 -Dlogback.statusListenerClass=ch.qos.logback.core.status.NopStatusListener \
 -jar "$JAR_FILE" "$@"
EXIT_CODE=$?
set -e

echo ""
if [[ $EXIT_CODE -ne 0 ]]; then
    echo "[ERROR] Application exited with error code ${EXIT_CODE}."
    exit $EXIT_CODE
else
    echo "Application stopped."
fi
