#!/usr/bin/env bash
# Gives each replica of an environment its own port on localhost, to check them one by one: the smoke and post-deploy
# suites (ISSUE-17 / #46) and the telemetry of the campaigns (ISSUE-18 / #47, ISSUE-23 / #52). Through the gateway a
# request reaches any replica, and /actuator is not exposed there.
#
#   replica-probe.sh up <environment> [service ...]    prints "<service>=<url>" for each healthy replica (all services)
#   replica-probe.sh down <environment>                removes the ports
#
#   e.g.  replicas="$(./replica-probe.sh up staging)" && smoke_test.py --env staging \
#           --gateway-url http://localhost:8300 $(sed 's/^/--service-url /' <<< "$replicas")
#
# Keep the "&&": without urls the suites check the default ports of dev-up.sh. "up" fails unless every replica that was
# asked for is healthy, so that a missing one is not left out of the checks in silence.
#
# It is one temporary container in the network "edge", with ports only on 127.0.0.1 (gateway port + 1, + 2, ...). The
# urls have the IP because "localhost" tries ::1 first, and on Windows that adds 2 s to each request. The
# addresses are the ones of the running containers: run "up" again after an update, a restart or a change of scale.
# Only for a Docker engine on this machine: through remote.sh the ports would be opened in the server.
set -euo pipefail
source "$(dirname "$0")/lib.sh"
(( $# >= 2 )) && [[ "$1" =~ ^(up|down)$ ]] || { sed -n '2,18p' "$0" | sed 's/^# \{0,1\}//' >&2; exit 2; }
command="$1"; load_environment "$2"; shift 2
probe="$STACK-probe"

docker rm -f "$probe" >/dev/null 2>&1 || true
[[ "$command" == up ]] || exit 0
stack_exists || die "not deployed"
# After a failure no container stays connected to the network
ready=no; trap '[[ "$ready" == yes ]] || docker rm -f "$probe" >/dev/null 2>&1 || true' EXIT
services=("$@"); (( $# > 0 )) || services=(lms-books lms-authnusers lms-readers lms-lendings)

config="http:"$'\n'"  routers:"$'\n'; servers="  services:"$'\n'; args=(); ports=(); urls=(); n=0
for service in "${services[@]}"; do
  targets="$(swarm_services_of "$service")"
  for s in $targets; do
    wanted="$(docker service ls --format '{{.Name}} {{.Replicas}}' \
      | awk -v n="${STACK}_$s" '$1 == n { split($2, r, "/"); print r[2] }')"
    (( ${wanted:-0} > 0 )) || die "$s is not deployed or is switched off (0 replicas)"
    found=0
    for id in $(docker ps -q --filter "label=com.docker.swarm.service.name=${STACK}_$s" --filter health=healthy); do
      ip="$(docker inspect --format "{{(index .NetworkSettings.Networks \"${STACK}_edge\").IPAddress}}" "$id")"
      n=$((n + 1)); found=$((found + 1)); port=$((GATEWAY_PORT + n))
      config+="    r$n: { rule: 'PathPrefix(\`/\`)', entryPoints: [r$n], service: r$n }"$'\n'
      servers+="    r$n: { loadBalancer: { servers: [ { url: 'http://$ip:8080' } ] } }"$'\n'
      args+=("--entrypoints.r$n.address=:$port"); ports+=(-p "127.0.0.1:$port:$port")
      urls+=("$service=http://127.0.0.1:$port")
    done
    (( found == wanted )) || die "$s has $found healthy replicas and not $wanted: wait for it (environment.sh status) and repeat"
  done
done

# Starts in the default bridge network, because on Docker Desktop a port published from an overlay network only does
# not answer on 127.0.0.1
docker run -d --name "$probe" "${ports[@]}" -e "CONFIG=$config$servers" --entrypoint sh traefik:v3.6.2 \
  -c 'printf "%s" "$CONFIG" > /routes.yml && exec traefik --providers.file.filename=/routes.yml "$@"' sh "${args[@]}" >/dev/null
docker network connect "${STACK}_edge" "$probe" \
  || die "the network ${STACK}_edge does not accept other containers: recreate it (environment.sh down, up)"
for url in "${urls[@]}"; do
  for (( i = 1; ; i++ )); do
    curl -sf -m 3 -o /dev/null "${url#*=}/actuator/health/readiness" && break
    (( i < 20 )) || die "$url does not answer"
    sleep 1
  done
done
ready=yes
printf '%s\n' "${urls[@]}"
