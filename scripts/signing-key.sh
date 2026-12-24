#!/bin/sh
# Makes the key that release builds of the phone app are signed with, once per person.
# Keep the folder it prints. Android refuses an update that is signed with a different key.
set -e
cd "$(dirname "$0")/.."

folder="$HOME/.beatbook"
key="$folder/release.jks"
[ -e "$key" ] && { echo "You already have a key: $key"; exit 1; }

mkdir -p "$folder"
password=$(openssl rand -hex 24)
keytool -genkeypair -keystore "$key" -storepass "$password" -alias beatbook -dname "CN=Beatbook" \
  -keyalg RSA -keysize 4096 -validity 10000

# Java on Windows does not know paths such as /c/Users.
command -v cygpath > /dev/null && key=$(cygpath -m "$key")
printf 'storeFile=%s\nstorePassword=%s\nkeyAlias=beatbook\nkeyPassword=%s\n' "$key" "$password" "$password" \
  > "$folder/key.properties"
cp "$folder/key.properties" apps/mobile/android/key.properties
echo "Done. Back up $folder somewhere safe."
