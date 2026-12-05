#!/bin/bash
# Copia diaria FUERA del servidor, cifrada. Corre en el servidor (no dentro de Docker) después de la copia local de las 03:00.
#
#   - Bases de datos: sube cada db-*.dump nuevo de /opt/lacuevita/backups. Se guardan OFFSITE_KEEP_DAYS días (30 por defecto).
#   - Fotos y comprobantes: espejo incremental de la carpeta de archivos (solo sube lo nuevo o cambiado).
#     Lo que se borre o cambie queda guardado aparte OFFSITE_KEEP_DAYS días, para poder recuperarlo si fue un error.
#
# Todo sale cifrado desde el servidor (rclone "crypt"): ni el proveedor ni nadie con acceso al almacenamiento puede leerlo.
# La configuración (llaves de acceso y claves de cifrado) está en /root/.config/rclone/rclone.conf; se crea con offsite-setup.sh.
set -euo pipefail

REMOTE="${OFFSITE_REMOTE:-r2crypt}"
BACKUPS="${BACKUPS_DIR:-/opt/lacuevita/backups}"
UPLOADS="${UPLOADS_DIR:-/var/lib/docker/volumes/lacuevita_uploads/_data}"
KEEP_DAYS="${OFFSITE_KEEP_DAYS:-30}"
LOG="${OFFSITE_LOG:-/var/log/lacuevita-offsite.log}"
LAST="${OFFSITE_LAST:-/var/lib/lacuevita-offsite.last}"
STAMP="$(date +%Y%m%d-%H%M%S)"

log() { echo "[$(date '+%F %T')] $*" | tee -a "$LOG"; }
fail() { log "ERROR: $*"; exit 1; }

command -v rclone >/dev/null || fail "rclone no está instalado"
[ -d "$BACKUPS" ] || fail "no existe la carpeta de copias $BACKUPS"
rclone lsd "$REMOTE:" >/dev/null 2>&1 || true   # despierta la conexión; los errores reales salen en los pasos de abajo

log "== Copia fuera del servidor: inicio =="

# 1) Bases de datos: solo se suben las que todavía no están (los archivos nunca cambian una vez creados)
log "Subiendo copias de la base de datos..."
rclone copy "$BACKUPS" "$REMOTE:db" --include "db-*.dump" --ignore-existing \
  --log-file "$LOG" --log-level NOTICE || fail "falló la subida de la base de datos"

# 2) Fotos y comprobantes: espejo incremental. Lo borrado o reemplazado se conserva aparte (historial).
if [ -d "$UPLOADS" ]; then
  log "Sincronizando fotos y comprobantes..."
  rclone sync "$UPLOADS" "$REMOTE:uploads" --exclude ".cache/**" \
    --backup-dir "$REMOTE:uploads-historial/$STAMP" --max-delete 200 \
    --log-file "$LOG" --log-level NOTICE || fail "falló la sincronización de fotos y comprobantes"
else
  log "AVISO: no se encontró la carpeta de archivos ($UPLOADS); se omite ese paso"
fi

# 3) Limpieza de lo viejo
log "Limpiando copias de más de $KEEP_DAYS días..."
rclone delete "$REMOTE:db" --min-age "${KEEP_DAYS}d" --log-file "$LOG" --log-level NOTICE || true
rclone delete "$REMOTE:uploads-historial" --min-age "${KEEP_DAYS}d" --log-file "$LOG" --log-level NOTICE || true
rclone rmdirs "$REMOTE:uploads-historial" --leave-root --log-file "$LOG" --log-level NOTICE || true

# 4) Resumen (cuántas copias hay y cuánto ocupan)
DBS="$(rclone lsf "$REMOTE:db" 2>/dev/null | wc -l | tr -d ' ')"
SIZE="$(rclone size "$REMOTE:" 2>/dev/null | grep -i 'total size' | sed 's/.*: //' || true)"
date +%s > "$LAST"
log "== Copia fuera del servidor: OK ($DBS copias de base de datos; total guardado: ${SIZE:-?}) =="
