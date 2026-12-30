#!/bin/bash
# Builds the image of the service, starts it with a real database and asks it a few questions
# WARNING: removes the database container and its data
cd "$(dirname "$0")/.." || exit 1
image=openlmis/stockmanagement
compose="docker compose -f docker-compose.yml" # without the override, which is for development

[ -f .env ] || curl -fsSL -o .env https://raw.githubusercontent.com/OpenLMIS/openlmis-ref-distro/master/settings-sample.env || exit 1

clean() { docker rm -f sm; $compose rm -sfv; $compose down; } >/dev/null 2>&1
clean
trap clean EXIT

rm -f build/libs/*.jar
docker compose run --rm -T --no-deps --build -e BUILD_NUMBER -e GIT_BRANCH stockmanagement sh -c "
  ./gradlew --no-daemon --project-cache-dir /tmp/gradle assemble; rc=\$?
  chown -R $(id -u):$(id -g) build node_modules; exit \$rc" || exit 1
mkdir -p build/schema
# one plain image, because the registry of GitHub refuses a new package with attestations
docker build --progress=plain --provenance=false --sbom=false -t $image . || exit 1

$compose up -d --build db log || exit 1
for _ in $(seq 60); do $compose exec -T db pg_isready -qh localhost && break; sleep 2; done

failed=0
check() {
  code=$(curl -s -o /dev/null -w '%{http_code}' "localhost:18080/$1")
  echo "$code $1"
  [ "$code" = "$2" ] || { echo "  expected $2"; failed=1; }
}

count() { $compose exec -T db psql -U postgres -d open_lmis -Atc "select count(*) from stockmanagement.stock_cards"; }

# the first start loads the demo data, the second one must not delete them, and not load them again
profiles=demo-data,clean-db
# run.sh starts the jar in another way when there is a folder for extensions
for extensions in "" "mkdir -p extensions;"; do
  echo "== ${extensions:-java -jar}"
  docker rm -f sm >/dev/null 2>&1
  $compose run -d --name sm -p 18080:8080 -e spring_profiles_active=$profiles stockmanagement sh -c "$extensions exec sh /run.sh" || exit 1
  # Tomcat answers a moment before the service is ready, so ask for that
  for _ in $(seq 60); do curl -sf -o /dev/null localhost:18080/actuator/health/readiness && break; sleep 2; done

  check stockmanagement 200
  check api/reasonTypes 401
  check api/reasonTypes/ 401
  check actuator/health 200
  check actuator/health/liveness 200
  check actuator/health/readiness 200
  check actuator/prometheus 200

  cards=$(count)
  echo "$cards stock cards with the profiles: ${profiles:-none}"
  [ "${cards:-0}" -gt 0 ] && [ "$cards" = "${before:-$cards}" ] || { echo "  expected ${before:-some}"; failed=1; }
  before=$cards
  profiles=demo-data

  # 143 is the answer of Java to a polite stop, 137 is a kill after ten seconds
  docker stop sm >/dev/null
  code=$(docker inspect -f '{{.State.ExitCode}}' sm)
  echo "$code after docker stop"
  [ "$code" = 143 ] || { echo "  expected 143"; failed=1; }
done

if [ $failed = 0 ]; then echo "IMAGE OK"; else docker logs sm 2>&1 | tail -50; echo "IMAGE NOT OK"; exit 1; fi
