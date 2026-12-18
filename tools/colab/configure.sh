#!/bin/bash
source "$(dirname "$0")/env.sh"
umask 077
if [[ ! -s secrets.properties || ${1:-} == --replace-api ]]; then
    read -rsp 'Telegram API ID: ' id; echo
    read -rsp 'Telegram API hash: ' hash; echo
    [[ $id =~ ^[0-9]+$ && $hash =~ ^[0-9a-fA-F]{32}$ ]] || { echo 'Invalid Telegram API credentials format'; exit 1; }
    printf 'TELEGRAM_API_ID=%s\nTELEGRAM_API_HASH=%s\n' "$id" "$hash" > secrets.properties
    chmod 600 secrets.properties
fi
if [[ ! -s $key ]]; then
    read -rp 'No release key. Upload an existing key to /content/pingogram-release.jks or type CREATE to generate a new one: ' choice
    [[ $choice == CREATE ]] || exit 0
    keytool -genkeypair -keystore "$key" -storetype JKS -alias pingogram -keyalg RSA -keysize 4096 -validity 10000 -dname 'CN=Pingogram'
fi
echo "Back up $key privately before compiling. Never commit or share it."
