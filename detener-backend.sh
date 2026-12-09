#!/usr/bin/env bash
echo "Deteniendo microservicios (puertos 8081, 8082 y 8083)..."
for puerto in 8081 8082 8083; do
  pid="$(lsof -ti tcp:$puerto -sTCP:LISTEN 2>/dev/null)"
  if [ -n "$pid" ]; then kill $pid && echo "  Puerto $puerto detenido (PID $pid)"; fi
done
echo "Listo."
