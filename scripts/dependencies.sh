#!/bin/bash
# Compares the libraries of the running service before the modernization and now, and writes the tables for the documentation
# WARNING: takes a few minutes, because it also starts the old Gradle with Java 8
cd "$(dirname "$0")/.." || exit 1
before=cebbcc24 # Gradle 6.9 with the wrapper, and still every library as OpenLMIS left it
old=../openlmis-before
task="dependencies --configuration runtimeClasspath"
volume=$(docker volume ls -q | grep -m1 'openlmis_gradlecache$') || { echo "run scripts/test-all.sh first"; exit 1; }
mkdir -p build docs/modules/ROOT/partials

git worktree remove --force $old 2>/dev/null
git worktree add -q --detach $old $before || exit 1
trap 'git worktree remove --force $old' EXIT

echo "before"
docker run --rm -v "$(realpath $old)":/app -v "$volume":/gradle -e GRADLE_USER_HOME=/gradle -w /app --entrypoint sh openlmis/dev:10 -c "
  ./gradlew --no-daemon --project-cache-dir /tmp/gradle -q $task; rc=\$?
  chown -R $(id -u):$(id -g) /app; exit \$rc" > build/dependencies-before.txt || { tail -20 build/dependencies-before.txt; exit 1; }

echo "now"
docker compose run --rm -T --no-deps stockmanagement sh -c "
  ./gradlew --no-daemon --project-cache-dir /tmp/gradle -q $task" > build/dependencies-now.txt || { tail -20 build/dependencies-now.txt; exit 1; }

python3 scripts/dependencies.py build/dependencies-before.txt build/dependencies-now.txt \
  > docs/modules/ROOT/partials/dependencies.adoc && grep '^//' docs/modules/ROOT/partials/dependencies.adoc
