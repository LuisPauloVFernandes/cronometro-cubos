#!/usr/bin/env bash
# Constrói o Cronómetro de Cubos para Linux com o jpackage (JDK 25 ou mais recente).
#
# Tipos:
#   app-image  pasta pronta a usar e um .tar.gz "portátil"
#   deb        pacote para Debian, Ubuntu, Mint... (precisa do fakeroot e do dpkg-deb)
#   rpm        pacote para Fedora, openSUSE... (precisa do rpmbuild)
#
# Exemplos:
#   packaging/linux.sh              (versão portátil)
#   packaging/linux.sh deb
#   JAVA_HOME=/usr/lib/jvm/jdk-25 packaging/linux.sh rpm
#
# O resultado fica em target/instaladores.
set -euo pipefail

TYPE="${1:-app-image}"
ROOT="$(cd "$(dirname "$0")/.." && pwd)"
cd "$ROOT"
BIN="${JAVA_HOME:?Defina o JAVA_HOME (JDK 25 ou mais recente)}/bin"
VERSION="$(sed -n 's:.*<version>\(.*\)</version>.*:\1:p' pom.xml | head -1)"
NAME="Cronometro de Cubos"
JAR="cronometro-cubos-$VERSION.jar"

if [ "${SKIP_BUILD:-0}" != "1" ]; then
  mvn -q -B package -DskipTests
fi
cp "target/$JAR" target/jpackage-input/

# Java reduzido ao que a app usa (o utilizador não precisa de ter Java instalado).
rm -rf target/runtime
"$BIN/jlink" --add-modules java.base,java.desktop,java.prefs,java.logging,jdk.jfr,jdk.unsupported,jdk.localedata \
  --include-locales pt,en --strip-debug --no-header-files --no-man-pages --output target/runtime

DEST=target/instaladores
mkdir -p "$DEST"
ARGS=(
  --type "$TYPE"
  --name "$NAME"
  --app-version "$VERSION"
  --vendor "LPF"
  --copyright "Copyright (c) 2026 LPF"
  --description "Cronómetro de cubos para as modalidades oficiais da WCA"
  --icon packaging/icon.png
  --input target/jpackage-input
  --main-jar "$JAR"
  --main-class pt.cubos.cronometro.Launcher
  --runtime-image target/runtime
  --java-options --enable-native-access=ALL-UNNAMED
  --dest "$DEST"
)
if [ "$TYPE" != "app-image" ]; then
  ARGS+=(
    --license-file LICENSE
    --linux-package-name cronometro-cubos
    --linux-shortcut
    --linux-menu-group "Game;Utility"
    --linux-app-category games
    --linux-deb-maintainer "355996960+LuisPauloVFernandes@users.noreply.github.com"
  )
fi
rm -rf "$DEST/$NAME"
"$BIN/jpackage" "${ARGS[@]}"

if [ "$TYPE" = "app-image" ]; then
  TGZ="$DEST/CronometroCubos-$VERSION-linux-portatil.tar.gz"
  tar -czf "$TGZ" -C "$DEST" "$NAME"
  echo "Versão portátil: $TGZ"
else
  ls -1 "$DEST"/*."$TYPE"
fi
