#!/usr/bin/env bash
#
# Starts and stops Campus Intellect - the Spring Boot backend and the Angular UI.
#
#   ./campus-intellect.sh start            both
#   ./campus-intellect.sh start backend    just the API
#   ./campus-intellect.sh start ui         just the UI
#   ./campus-intellect.sh stop   [target]
#   ./campus-intellect.sh restart [target]
#   ./campus-intellect.sh status
#   ./campus-intellect.sh logs   [backend|ui]     follow, interleaved when both
#   ./campus-intellect.sh build                   compile the backend only
#
# Campus Intellect needs campus-core running: core owns users, roles and the
# institute, and the UI asks core who is signed in before it draws anything.
# The script says so rather than letting the UI come up and fail quietly.
#
# Runtime state - pids and logs - lives in .run/, which is git-ignored. It is
# deliberately not /tmp: a reboot clearing it would leave the script unable to
# stop what it started.

# Re-exec under bash when started with sh. The script uses arrays and [[ ]],
# which /bin/sh on macOS does not have, and the failures that causes read as
# syntax errors rather than "wrong shell" - so fix it rather than report it.
if [ -z "${BASH_VERSION:-}" ]; then
  exec /usr/bin/env bash "$0" "$@"
fi

set -euo pipefail

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
BACKEND_DIR="$SCRIPT_DIR/Backend"
UI_DIR="$SCRIPT_DIR/UI"
RUNDIR="$SCRIPT_DIR/.run"

BACKEND_PORT="${CAMPUS_INTELLECT_BACKEND_PORT:-8081}"
BACKEND_CONTEXT="${CAMPUS_INTELLECT_CONTEXT:-/campusIntellect}"
UI_PORT="${CAMPUS_INTELLECT_UI_PORT:-4300}"
CORE_URL="${CAMPUS_CORE_URL:-http://localhost:8080/api}"

# Where the campus-core artefacts live. This machine keeps them outside the
# default ~/.m2, and an offline build cannot find them anywhere else.
MAVEN_REPO="${CAMPUS_MAVEN_REPO:-$HOME/Downloads/MavenLocalRepo/bootnext-maven-repo}"

# Database. The schema committed under
# campus-intellect-app/src/main/resources/db is CAMPUS-MANAGEMENT, so that is
# what the application points at; application.properties still names
# campus_intellect, which does not exist on a fresh machine.
#
# Credentials come from the environment and are never written to a file. Set
# DB_USERNAME and DB_PASSWORD before starting, or export them in your shell
# profile.
DB_NAME="${CAMPUS_DB_NAME:-CAMPUS-MANAGEMENT}"
DB_HOST="${CAMPUS_DB_HOST:-localhost}"
DB_PORT="${CAMPUS_DB_PORT:-3306}"
# jdbc:mysql, not jdbc:mariadb. The application ships MySQL Connector/J and no
# MariaDB driver, and Hikari refuses a URL its driver does not claim - which
# surfaces as every request failing with "could not open JPA EntityManager"
# rather than as anything about the URL.
DB_URL="jdbc:mysql://${DB_HOST}:${DB_PORT}/${DB_NAME}?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC"

BACKEND_LOG="$RUNDIR/backend.log"
UI_LOG="$RUNDIR/ui.log"
BACKEND_PID="$RUNDIR/backend.pid"
UI_PID="$RUNDIR/ui.pid"

RED=$'\033[31m'; GREEN=$'\033[32m'; YELLOW=$'\033[33m'; BLUE=$'\033[34m'; OFF=$'\033[0m'

info() { printf '==> %s\n' "$*"; }
ok()   { printf '  %sok%s %s\n' "$GREEN" "$OFF" "$*"; }
warn() { printf '  %s!%s  %s\n' "$YELLOW" "$OFF" "$*"; }
die()  { printf '  %sx%s  %s\n' "$RED" "$OFF" "$*" >&2; exit 1; }

mkdir -p "$RUNDIR"

# ---------------------------------------------------------------------------
# Toolchains
# ---------------------------------------------------------------------------

# The backend targets Java 17. Whatever `java` happens to be on PATH is not
# good enough: a newer JDK changes how annotation processors are discovered and
# the Lombok build fails with errors that do not mention the JDK at all.
resolve_java_home() {
  if [ -n "${JAVA_HOME:-}" ] && [ -x "$JAVA_HOME/bin/javac" ]; then
    echo "$JAVA_HOME"; return
  fi
  if [ -x /usr/libexec/java_home ]; then
    for version in 17 21; do
      local home
      home="$(/usr/libexec/java_home -v "$version" 2>/dev/null || true)"
      [ -n "$home" ] && { echo "$home"; return; }
    done
  fi
  echo ""
}

# The Angular toolchain needs a modern Node: on Node 14 the build dies with
# "Unexpected token '??='", because the nullish-assignment operator it uses
# needs Node 15+. nvm's default is often older, so pick a version rather than
# trusting PATH.
UI_MIN_NODE_MAJOR="${CAMPUS_UI_MIN_NODE_MAJOR:-18}"

resolve_node_dir() {
  if [ -n "${CAMPUS_UI_NODE:-}" ]; then echo "$CAMPUS_UI_NODE"; return; fi

  if [ -d "$HOME/.nvm/versions/node" ]; then
    local best="" best_major=0
    for dir in "$HOME/.nvm/versions/node"/v*; do
      [ -x "$dir/bin/node" ] || continue
      local version major
      version="$(basename "$dir")"; version="${version#v}"
      major="${version%%.*}"
      if [ "$major" -ge "$UI_MIN_NODE_MAJOR" ] && [ "$major" -ge "$best_major" ]; then
        best_major="$major"; best="$dir/bin"
      fi
    done
    [ -n "$best" ] && { echo "$best"; return; }
  fi

  if command -v node >/dev/null 2>&1; then
    local major
    major="$(node -v 2>/dev/null | sed 's/^v//' | cut -d. -f1)"
    if [ -n "$major" ] && [ "$major" -ge "$UI_MIN_NODE_MAJOR" ]; then
      dirname "$(command -v node)"; return
    fi
  fi
  echo ""
}

use_ui_node() {
  local dir
  dir="$(resolve_node_dir)"
  [ -n "$dir" ] || die "No Node $UI_MIN_NODE_MAJOR+ found. Install one (nvm install 20) or set CAMPUS_UI_NODE."
  export PATH="$dir:$PATH"
  ok "using Node $(node -v)"
}

# ---------------------------------------------------------------------------
# Process helpers
# ---------------------------------------------------------------------------

running() {
  local pidfile="$1"
  [ -f "$pidfile" ] || return 1
  local pid; pid="$(cat "$pidfile" 2>/dev/null || true)"
  [ -n "$pid" ] && kill -0 "$pid" 2>/dev/null
}

port_in_use() { lsof -ti:"$1" >/dev/null 2>&1; }

wait_for_log() {
  local logfile="$1" good="$2" bad="$3" label="$4" limit="${5:-180}"
  local waited=0
  while [ "$waited" -lt "$limit" ]; do
    # Failure is checked first. Tomcat binds its port before the context has
    # finished wiring, so a context that fails after that still prints the
    # success line - and checking success first reports a started backend that
    # has already exited.
    if grep -qiE "$bad" "$logfile" 2>/dev/null; then
      printf '\n'; tail -25 "$logfile"; printf '\n'
      die "$label failed to start. Full log: $logfile"
    fi
    if grep -qiE "$good" "$logfile" 2>/dev/null; then return 0; fi
    sleep 2; waited=$((waited + 2))
  done
  die "$label did not start within ${limit}s. Full log: $logfile"
}

# ---------------------------------------------------------------------------
# Pre-flight
# ---------------------------------------------------------------------------

check_core() {
  if curl -fsS -o /dev/null --max-time 3 "$CORE_URL/actuator/health" 2>/dev/null; then
    ok "campus-core is reachable at $CORE_URL"
  else
    warn "campus-core is not answering at $CORE_URL."
    warn "Campus Intellect will start, but the UI cannot identify the signed-in"
    warn "user until core is up. Start it with campus-core/campus-core.sh."
  fi
}

# ---------------------------------------------------------------------------
# Backend
# ---------------------------------------------------------------------------

build_backend() {
  local java_home; java_home="$(resolve_java_home)"
  [ -n "$java_home" ] || die "No JDK 17 or 21 found. Install one or set JAVA_HOME."
  info "Building the backend (JDK at $java_home)"
  # install, not package: the app module resolves the api and service modules
  # from the local repository, so packaging alone would bundle whatever was
  # installed last rather than what was just compiled.
  ( cd "$BACKEND_DIR" && JAVA_HOME="$java_home" \
      mvn -q -o -Dmaven.repo.local="$MAVEN_REPO" -DskipTests install ) \
    || die "Backend build failed."
  ok "backend built"
}

# The runnable jar - the one the app module packages.
#
# Only that module is searched. The api and service modules build ordinary
# library jars with no main class, and taking the newest jar anywhere under
# Backend picks one of those up as soon as either module is rebuilt - which
# starts java against a jar with no manifest and fails with no useful word
# about why.
backend_jar() {
  find "$BACKEND_DIR/campus-intellect-app/target" -maxdepth 1 -name '*.jar' \
    ! -name '*-sources.jar' ! -name '*-javadoc.jar' ! -name '*.jar.original' \
    -print0 2>/dev/null \
    | xargs -0 ls -t 2>/dev/null | head -1
}

start_backend() {
  if running "$BACKEND_PID"; then ok "backend already running (pid $(cat "$BACKEND_PID"))"; return; fi
  if port_in_use "$BACKEND_PORT"; then
    die "Port $BACKEND_PORT is already in use by something this script did not start."
  fi

  local jar; jar="$(backend_jar)"
  if [ -z "$jar" ]; then
    warn "no built jar found; building first"
    build_backend
    jar="$(backend_jar)"
    [ -n "$jar" ] || die "Still no jar after building. Check $BACKEND_DIR/*/target."
  fi

  local java_home; java_home="$(resolve_java_home)"
  [ -n "$java_home" ] || die "No JDK 17 or 21 found. Install one or set JAVA_HOME."

  if [ -z "${DB_USERNAME:-}" ] || [ -z "${DB_PASSWORD:-}" ]; then
    die "Set DB_USERNAME and DB_PASSWORD before starting the backend; it has no defaults for them."
  fi

  info "Starting the backend on port $BACKEND_PORT against $DB_NAME"
  : > "$BACKEND_LOG"
  # The port and context path are passed explicitly: the packaged
  # application.properties is overridden by a profile that puts the server on
  # 8080, which is campus-core's port.
  # stdin from /dev/null: without it the detached process keeps the caller's
  # pipe open, and a `start | tail` never returns even though it worked.
  ( cd "$BACKEND_DIR" && nohup "$java_home/bin/java" -jar "$jar" \
      --server.port="$BACKEND_PORT" \
      --server.servlet.context-path="$BACKEND_CONTEXT" \
      --spring.datasource.url="$DB_URL" \
      < /dev/null > "$BACKEND_LOG" 2>&1 & echo $! > "$BACKEND_PID" )

  wait_for_log "$BACKEND_LOG" \
    "Started .*Application|Tomcat started on port" \
    "APPLICATION FAILED TO START|Web server failed to start|BUILD FAILURE" \
    "Backend"
  ok "backend is up at http://localhost:$BACKEND_PORT$BACKEND_CONTEXT"
}

# ---------------------------------------------------------------------------
# UI
# ---------------------------------------------------------------------------

start_ui() {
  if running "$UI_PID"; then ok "UI already running (pid $(cat "$UI_PID"))"; return; fi
  if port_in_use "$UI_PORT"; then
    die "Port $UI_PORT is already in use by something this script did not start."
  fi

  [ -f "$UI_DIR/package.json" ] || die "$UI_DIR has no package.json"
  use_ui_node

  if [ ! -x "$UI_DIR/node_modules/.bin/ng" ]; then
    info "Installing UI dependencies (first run)"
    ( cd "$UI_DIR" && CYPRESS_INSTALL_BINARY=0 PUPPETEER_SKIP_DOWNLOAD=1 \
        npm install --legacy-peer-deps --no-audit --no-fund ) \
      || die "npm install failed. Full output above."
    ok "dependencies installed"
  fi

  info "Starting the UI on port $UI_PORT"
  : > "$UI_LOG"
  ( cd "$UI_DIR" && nohup ./node_modules/.bin/ng serve --port "$UI_PORT" \
      > "$UI_LOG" 2>&1 & echo $! > "$UI_PID" )

  wait_for_log "$UI_LOG" \
    "Compiled successfully|Application bundle generation complete" \
    "ERROR in |Cannot find module|npm ERR!|Port $UI_PORT is already in use" \
    "UI"
  ok "UI is up at http://localhost:$UI_PORT"
  ok "inside the campus-core shell: http://localhost:4200/campus"
}

# ---------------------------------------------------------------------------
# Stop and status
# ---------------------------------------------------------------------------

stop_one() {
  local pidfile="$1" label="$2"
  if ! running "$pidfile"; then
    rm -f "$pidfile"
    ok "$label is not running"
    return
  fi
  local pid; pid="$(cat "$pidfile")"
  info "Stopping $label (pid $pid)"
  kill "$pid" 2>/dev/null || true
  local waited=0
  while kill -0 "$pid" 2>/dev/null && [ "$waited" -lt 20 ]; do sleep 1; waited=$((waited + 1)); done
  kill -9 "$pid" 2>/dev/null || true
  # ng serve spawns a child that outlives its parent; the port is the only
  # reliable handle on it once the parent is gone.
  local stragglers; stragglers="$(lsof -ti:"$3" 2>/dev/null || true)"
  [ -n "$stragglers" ] && kill -9 $stragglers 2>/dev/null || true
  rm -f "$pidfile"
  ok "$label stopped"
}

show_status() {
  local line
  if running "$BACKEND_PID"; then
    line="$(curl -fsS --max-time 3 "http://localhost:$BACKEND_PORT$BACKEND_CONTEXT/actuator/health" 2>/dev/null | head -c 120 || echo 'health endpoint not answering')"
    printf 'backend   %srunning%s (pid %s)  http://localhost:%s%s\n' "$GREEN" "$OFF" "$(cat "$BACKEND_PID")" "$BACKEND_PORT" "$BACKEND_CONTEXT"
    printf '          health: %s\n' "$line"
  else
    printf 'backend   %sstopped%s\n' "$RED" "$OFF"
  fi
  if running "$UI_PID"; then
    printf 'UI        %srunning%s (pid %s)  http://localhost:%s\n' "$GREEN" "$OFF" "$(cat "$UI_PID")" "$UI_PORT"
  else
    printf 'UI        %sstopped%s\n' "$RED" "$OFF"
  fi
  if curl -fsS -o /dev/null --max-time 3 "$CORE_URL/actuator/health" 2>/dev/null; then
    printf 'core      %sreachable%s  %s\n' "$GREEN" "$OFF" "$CORE_URL"
  else
    printf 'core      %sunreachable%s  %s\n' "$YELLOW" "$OFF" "$CORE_URL"
  fi
}

follow_logs() {
  touch "$BACKEND_LOG" "$UI_LOG"
  case "${1:-all}" in
    backend) info "Following $BACKEND_LOG - Ctrl-C to stop"; exec tail -n 50 -f "$BACKEND_LOG" ;;
    ui)      info "Following $UI_LOG - Ctrl-C to stop";      exec tail -n 50 -f "$UI_LOG" ;;
  esac

  info "Following both logs - Ctrl-C to stop"
  # awk with fflush, because tail's own prefixing buffers and the two streams
  # then arrive in the wrong order relative to each other.
  local pids=()
  tail -n 25 -f "$BACKEND_LOG" | awk -v p="${GREEN}[api]${OFF} " '{print p $0; fflush()}' & pids+=($!)
  tail -n 25 -f "$UI_LOG"      | awk -v p="${BLUE}[ui]${OFF}  " '{print p $0; fflush()}' & pids+=($!)
  trap 'kill ${pids[*]} 2>/dev/null || true' INT TERM
  wait
}

# ---------------------------------------------------------------------------

usage() {
  cat <<'USAGE'
Campus Intellect - the Spring Boot backend and the Angular UI.

  ./campus-intellect.sh start            start both
  ./campus-intellect.sh start backend    just the API
  ./campus-intellect.sh start ui         just the UI
  ./campus-intellect.sh stop    [target]
  ./campus-intellect.sh restart [target]
  ./campus-intellect.sh status
  ./campus-intellect.sh logs [backend|ui]   follow; interleaved when both
  ./campus-intellect.sh build               compile the backend only

Campus Intellect needs campus-core running: core owns users, roles and the
institute, and the UI asks core who is signed in before it draws anything.
USAGE
}

target="${2:-all}"
case "${1:-help}" in
  start)
    check_core
    case "$target" in
      backend) start_backend ;;
      ui)      start_ui ;;
      all)     start_backend; start_ui ;;
      *)       die "Unknown target '$target'. Use backend, ui or all." ;;
    esac
    ;;
  stop)
    case "$target" in
      backend) stop_one "$BACKEND_PID" "backend" "$BACKEND_PORT" ;;
      ui)      stop_one "$UI_PID" "UI" "$UI_PORT" ;;
      all)     stop_one "$UI_PID" "UI" "$UI_PORT"; stop_one "$BACKEND_PID" "backend" "$BACKEND_PORT" ;;
      *)       die "Unknown target '$target'. Use backend, ui or all." ;;
    esac
    ;;
  restart)
    "$0" stop "$target"
    "$0" start "$target"
    ;;
  status) show_status ;;
  logs)   follow_logs "${2:-all}" ;;
  build)  build_backend ;;
  help|-h|--help)
    usage
    ;;
  *)
    # No command, or one that does not exist. Both end here, and the difference
    # is worth saying: somebody who typed nothing wants to know what to type,
    # and somebody who typed a wrong word wants to know it was wrong.
    if [ "${1:-help}" = "help" ]; then
      printf 'No command given.\n\n'
    else
      printf 'Unknown command: %s\n\n' "$1"
    fi
    usage
    printf '\nTo start everything:\n\n    ./campus-intellect.sh start\n\n'
    exit 1
    ;;
esac
