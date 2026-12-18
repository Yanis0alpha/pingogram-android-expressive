#!/bin/bash
source "$(dirname "$0")/env.sh"
variant=${1:?Debug or Release}
[[ $variant == Debug || $variant == Release ]] || exit 1
[[ -s secrets.properties ]] || { echo 'Run configure.sh first'; exit 1; }
if [[ $variant == Release ]]; then
    test -s "$key" || { echo 'Missing release key. Run configure.sh'; exit 1; }
    read -rp 'Private key backed up? Type YES to continue: ' confirm
    [[ $confirm == YES ]] || exit 1
fi
lower=${variant,,}
python3 tools/colab/guard.py ./gradlew ":app:assembleFoss$variant" \
    -Ppingogram.armv7Only=true -Ppingogram.unsignedRelease=true \
    -Pkotlin.compiler.execution.strategy=in-process --max-workers=1 --no-parallel \
    --no-daemon --no-configuration-cache --console=plain \
    '-Dorg.gradle.jvmargs=-Xmx4g -XX:+UseSerialGC -XX:ActiveProcessorCount=2 -Dfile.encoding=UTF-8' \
    2>&1 | tee "/content/$lower.log"
dir="app/build/outputs/apk/foss/$lower"
mapfile -t apks < <(find "$dir" -name '*armeabi-v7a*.apk')
[[ ${#apks[@]} == 1 ]] || { echo "Check APK files in $dir"; exit 1; }
out="/content/Pingogram-$variant-armv7.apk"
signer="$ANDROID_HOME/build-tools/37.0.0/apksigner"
if [[ $variant == Release ]]; then
    "$signer" sign --ks "$key" --ks-key-alias pingogram --out "$out" "${apks[0]}"
else
    cp "${apks[0]}" "$out"
fi
"$signer" verify --verbose "$out"
ls -lh "$out"
