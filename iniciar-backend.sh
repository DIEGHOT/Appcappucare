#!/usr/bin/env bash
# Inicia los 3 microservicios de Cappucare (macOS / Linux). En Windows usa iniciar-backend.bat
set -u
RAIZ="$(cd "$(dirname "$0")" && pwd)"
cd "$RAIZ"

command -v java >/dev/null 2>&1 || { echo "[ERROR] No se encontro Java. Instala JDK 17 o superior."; exit 1; }

MVN="mvn"
if ! command -v mvn >/dev/null 2>&1; then
  MAVEN_DIR="$RAIZ/backend/.maven/apache-maven-3.9.9"
  if [ ! -x "$MAVEN_DIR/bin/mvn" ]; then
    echo "Maven no esta instalado. Descargando Maven 3.9.9 (solo la primera vez)..."
    mkdir -p "$RAIZ/backend/.maven"
    curl -fsSL "https://archive.apache.org/dist/maven/maven-3/3.9.9/binaries/apache-maven-3.9.9-bin.tar.gz" \
      | tar -xz -C "$RAIZ/backend/.maven" || { echo "[ERROR] No se pudo descargar Maven."; exit 1; }
  fi
  MVN="$MAVEN_DIR/bin/mvn"
fi

mkdir -p "$RAIZ/backend/logs"
for servicio in usuarios-service productos-service movimientos-service; do
  echo "Iniciando $servicio ..."
  (cd "$RAIZ/backend/$servicio" && nohup "$MVN" spring-boot:run > "$RAIZ/backend/logs/$servicio.log" 2>&1 &)
done

echo "Esperando a que respondan (la primera vez Maven descarga dependencias)..."
for url in http://localhost:8083/api/auth/estado http://localhost:8081/api/productos http://localhost:8082/api/movimientos; do
  ok=0
  for _ in $(seq 1 150); do
    if curl -fs -o /dev/null "$url"; then ok=1; break; fi
    sleep 2
  done
  if [ "$ok" = 1 ]; then echo "  LISTO  $url"; else echo "  SIN RESPUESTA  $url (ver backend/logs)"; fi
done
echo "Ya puedes abrir la app. Para apagar todo: ./detener-backend.sh"
