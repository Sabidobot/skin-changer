#!/usr/bin/env bash
# Prints member signatures (no code) of the vanilla classes this mod touches, plus the
# invoke references of the classes we inject into, so mixin targets can be verified.
set -u
OUT="${1:-ci-out/signatures.txt}"
: > "$OUT"
JARS=$(find "$HOME/.gradle/caches" .gradle -name '*.jar' 2>/dev/null | grep -iE 'minecraft|authlib' | grep -viE 'sources|fabric-api' )
find_jar() { for j in $JARS; do unzip -l "$j" "$1.class" >/dev/null 2>&1 && { echo "$j"; return; }; done; }
while read -r cls; do
  [ -z "$cls" ] && continue
  jar=$(find_jar "$cls")
  echo "===== $cls  [$(basename "${jar:-NOT FOUND}")]" >> "$OUT"
  [ -n "$jar" ] && javap -p -cp "$jar" "${cls//\//.}" >> "$OUT" 2>&1
done < tools/signatures.txt
for cls in net/minecraft/client/gui/components/PlayerTabOverlay net/minecraft/client/renderer/PlayerSkinRenderCache net/minecraft/client/renderer/blockentity/SkullBlockRenderer net/minecraft/client/multiplayer/PlayerInfo; do
  jar=$(find_jar "$cls")
  echo "===== INVOKES $cls" >> "$OUT"
  [ -n "$jar" ] && javap -c -p -cp "$jar" "${cls//\//.}" 2>/dev/null | grep -E '^  [a-z].*\(|invoke|getstatic' | sed -E 's/^ +[0-9]+: //' >> "$OUT"
done
jar=$(find_jar com/mojang/authlib/GameProfile); echo "===== com/mojang/authlib/GameProfile" >> "$OUT"; [ -n "$jar" ] && javap -p -cp "$jar" com.mojang.authlib.GameProfile >> "$OUT"
echo "jars searched:" >> "$OUT"; echo "$JARS" | head -20 >> "$OUT"
