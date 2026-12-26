#!/bin/bash
# Crea tu firma, una sola vez. Guárdala bien y no la subas a GitHub: sin ella no podrás publicar actualizaciones.
set -e
archivo="${1:-$HOME/radiochat-firma.jks}"
[ ! -e "$archivo" ] || { echo "Ya existe $archivo"; exit 1; }
read -r -s -p "Inventa una contraseña (6 caracteres o más): " clave; echo
[ "${#clave}" -ge 6 ] || { echo "Es demasiado corta"; exit 1; }
FIRMA_CLAVE="$clave" keytool -genkeypair -keystore "$archivo" -storepass:env FIRMA_CLAVE -keypass:env FIRMA_CLAVE -alias radiochat \
    -keyalg RSA -keysize 3072 -validity 10000 -dname "CN=RadioChat"
echo
echo "Firma creada en $archivo. Haz una copia de seguridad."
echo "Para que GitHub la use, en la carpeta del repositorio:"
echo "  base64 -w0 '$archivo' | gh secret set FIRMA_BASE64"
echo "  gh secret set FIRMA_CLAVE      (y escribe la contraseña)"
