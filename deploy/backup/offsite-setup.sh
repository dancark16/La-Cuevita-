#!/bin/bash
# Configura las copias cifradas fuera del servidor (Cloudflare R2, o cualquier almacenamiento compatible con S3).
# Se ejecuta UNA vez, en el servidor, como root:   bash /opt/lacuevita/deploy/backup/offsite-setup.sh
#
# Te pregunta los datos de acceso al almacenamiento (la llave secreta no se ve al escribirla), genera las claves de cifrado,
# prueba que todo funciona subiendo y bajando un archivo de prueba, y deja programada la copia diaria.
#
# IMPORTANTE: las claves de cifrado se muestran UNA vez. Sin ellas, las copias de afuera NO se pueden recuperar si el servidor
# se pierde. Guárdalas en tu gestor de contraseñas (nunca en un chat ni en el mismo servidor).
set -euo pipefail

[ "$(id -u)" -eq 0 ] || { echo "Ejecútalo como root."; exit 1; }

CONF_DIR=/root/.config/rclone
CONF="$CONF_DIR/rclone.conf"
HERE="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"

if grep -q '^\[r2crypt\]' "$CONF" 2>/dev/null; then
  echo "Ya existe una configuración (r2crypt) en $CONF."
  echo "Si quieres rehacerla, borra ese archivo primero:  rm $CONF"
  exit 1
fi

echo "== 1/5 Instalando rclone =="
apt-get update -qq
DEBIAN_FRONTEND=noninteractive apt-get install -y -qq rclone openssl >/dev/null
rclone version | head -1

echo
echo "== 2/5 Datos de acceso al almacenamiento =="
echo "(En Cloudflare: R2 > tu bucket, y el token de API con permiso de lectura y escritura sobre ese bucket.)"
read -r -p "Endpoint S3 (https://XXXXXXXX.r2.cloudflarestorage.com): " ENDPOINT
read -r -p "Nombre del bucket: " BUCKET
read -r -p "Access Key ID: " ACCESS_KEY
read -r -s -p "Secret Access Key (no se ve al escribirla): " SECRET_KEY; echo

ENDPOINT="${ENDPOINT%/}"
case "$ENDPOINT" in https://*) ;; *) echo "El endpoint debe empezar con https://"; exit 1;; esac
[ -n "$BUCKET" ] && [ -n "$ACCESS_KEY" ] && [ -n "$SECRET_KEY" ] || { echo "Faltan datos."; exit 1; }
# si pegaron el endpoint con el nombre del bucket al final, se lo quitamos
ENDPOINT="${ENDPOINT%/$BUCKET}"

echo
echo "== 3/5 Claves de cifrado =="
echo "¿Es una recuperación (ya tienes las claves de cifrado de una configuración anterior)?"
read -r -p "Escribe 's' solo si las tienes; si es la primera vez, Enter: " RECOVER
if [ "${RECOVER:-}" = "s" ] || [ "${RECOVER:-}" = "S" ]; then
  read -r -s -p "Clave de cifrado 1: " PASS1; echo
  read -r -s -p "Clave de cifrado 2: " PASS2; echo
  [ -n "$PASS1" ] && [ -n "$PASS2" ] || { echo "Faltan claves."; exit 1; }
  NEW_KEYS=0
else
  PASS1="$(openssl rand -base64 36 | tr -d '\n')"
  PASS2="$(openssl rand -base64 36 | tr -d '\n')"
  NEW_KEYS=1
fi

umask 077
mkdir -p "$CONF_DIR"
cat > "$CONF" <<EOF
[r2]
type = s3
provider = Cloudflare
access_key_id = $ACCESS_KEY
secret_access_key = $SECRET_KEY
endpoint = $ENDPOINT
acl = private
no_check_bucket = true

[r2crypt]
type = crypt
remote = r2:$BUCKET/lacuevita
password = $(rclone obscure "$PASS1")
password2 = $(rclone obscure "$PASS2")
filename_encryption = standard
directory_name_encryption = true
EOF
chmod 600 "$CONF"
unset SECRET_KEY ACCESS_KEY

echo
echo "== 4/5 Probando: subir, bajar y comparar un archivo de prueba =="
TMP="$(mktemp)"
echo "prueba de copias La Cuevita $(date '+%F %T')" > "$TMP"
rclone copyto "$TMP" r2crypt:prueba/prueba.txt
rclone cat r2crypt:prueba/prueba.txt | cmp - "$TMP" && echo "OK: el archivo subió cifrado y volvió idéntico."
echo "Así se ve en el almacenamiento (nombres cifrados, nadie puede leerlos):"
rclone lsf r2:"$BUCKET"/lacuevita --recursive 2>/dev/null | head -3 || true
rclone delete r2crypt:prueba >/dev/null 2>&1 || true
rm -f "$TMP"

echo
echo "== 5/5 Programando la copia diaria =="
install -m 755 "$HERE/offsite.sh" /usr/local/bin/lacuevita-offsite
cp "$HERE/systemd/lacuevita-offsite.service" /etc/systemd/system/
cp "$HERE/systemd/lacuevita-offsite.timer" /etc/systemd/system/
systemctl daemon-reload
systemctl enable --now lacuevita-offsite.timer >/dev/null
systemctl list-timers lacuevita-offsite.timer --no-pager | head -3

if [ "$NEW_KEYS" = "1" ]; then
  KEYFILE=/root/lacuevita-claves-cifrado.txt
  {
    echo "CLAVES DE CIFRADO DE LAS COPIAS DE LA CUEVITA (guardar en el gestor de contrasenas)"
    echo "Sin estas dos claves, las copias de afuera NO se pueden descifrar."
    echo
    echo "Clave 1: $PASS1"
    echo "Clave 2: $PASS2"
    echo
    echo "Bucket: $BUCKET   Endpoint: $ENDPOINT"
  } > "$KEYFILE"
  chmod 600 "$KEYFILE"
  echo
  echo "############################################################################"
  echo "#  GUARDA ESTAS CLAVES AHORA EN TU GESTOR DE CONTRASEÑAS (y nada más)       #"
  echo "#  NO las pegues en ningún chat. Sin ellas no hay recuperación posible.     #"
  echo "############################################################################"
  cat "$KEYFILE"
  echo "############################################################################"
  echo "Cuando las hayas guardado, bórralas del servidor con:"
  echo "    shred -u $KEYFILE"
fi

echo
echo "Listo. La copia diaria se hace a las 03:40 (hora de Ecuador). Para hacer una ahora:  systemctl start lacuevita-offsite.service"
