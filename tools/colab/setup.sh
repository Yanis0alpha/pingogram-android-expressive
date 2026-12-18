#!/bin/bash
source "$(dirname "$0")/env.sh"
[[ -d /content && $EUID == 0 ]] || { echo 'Run in a Colab Linux terminal.'; exit 1; }
apt-get update -qq
apt-get install -y tmux openjdk-17-jdk curl unzip
if [[ ! -x $ANDROID_HOME/cmdline-tools/latest/bin/sdkmanager ]]; then
    mkdir -p "$ANDROID_HOME/cmdline-tools"
    tmp=$(mktemp -d)
    trap 'rm -rf "$tmp"' EXIT
    curl -fL --retry 3 https://dl.google.com/android/repository/commandlinetools-linux-13114758_latest.zip -o "$tmp/tools.zip"
    unzip -q "$tmp/tools.zip" -d "$tmp"
    mv -T "$tmp/cmdline-tools" "$ANDROID_HOME/cmdline-tools/latest"
fi
sdkmanager --licenses
sdkmanager 'platform-tools' 'platforms;android-37.0' 'build-tools;37.0.0'
test -s "$ANDROID_HOME/platforms/android-37.0/android.jar"
touch local.properties
sed -i '/^sdk.dir=/d' local.properties
echo "sdk.dir=$ANDROID_HOME" >> local.properties
chmod +x gradlew
./gradlew --version
bash tools/colab/configure.sh
