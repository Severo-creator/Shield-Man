#!/bin/sh
set -eu

if [ "${1:-}" = "migrar" ] || [ "${1:-}" = "migrar-neon" ]; then
    modo=''
    if [ "$1" = "migrar-neon" ]; then modo='neon'; fi
    exec java -Djava.util.logging.manager=org.jboss.logmanager.LogManager \
        -cp '/app/app/*:/app/lib/main/*:/app/lib/boot/*' \
        com.equipe.shieldman.infra.persistence.MigrarBanco $modo
fi

exec java -jar /app/quarkus-run.jar "$@"
