#!/usr/bin/env bash
set -euo pipefail

mvn -B -ntp package -DskipTests

nomes_pid=''
api_pid=''
limpar() {
  resultado=$?
  trap - EXIT
  if (( resultado != 0 )); then
    printf '\n--- Log da API ---\n'
    tail -n 100 target/api-ci.log || true
    printf '\n--- Log do serviço Go ---\n'
    tail -n 100 target/nomes-ci.log || true
  fi
  if [[ -n "$api_pid" ]]; then kill "$api_pid" 2>/dev/null || true; fi
  if [[ -n "$nomes_pid" ]]; then kill "$nomes_pid" 2>/dev/null || true; fi
  exit "$resultado"
}
trap limpar EXIT

./target/gerador-nomes > target/nomes-ci.log 2>&1 &
nomes_pid=$!
java -jar target/quarkus-app/quarkus-run.jar > target/api-ci.log 2>&1 &
api_pid=$!

pronto=false
for (( tentativa=0; tentativa<60; tentativa++ )); do

  if curl --fail --silent --output /dev/null --max-time 5 \
    --header 'Content-Type: application/json' \
    --data '{"primeirosNomes":["Aria"],"ocupacoes":["Ferreira"]}' \
    "${SHIELDMAN_API_URL}/npcs/gerar"; then
    pronto=true
    break
  fi
  if ! kill -0 "$api_pid" 2>/dev/null || ! kill -0 "$nomes_pid" 2>/dev/null; then
    printf 'A API ou o serviço Go encerrou antes de ficar pronto.\n' >&2
    exit 1
  fi
  sleep 2
done
if [[ "$pronto" != true ]]; then
  printf 'A API com gRPC não ficou pronta dentro do prazo.\n' >&2
  exit 1
fi

mvn -B -ntp test
