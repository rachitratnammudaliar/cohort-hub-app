#!/bin/sh
# Cohort Hub Desktop - build script (macOS / Linux). Needs JDK 17 or newer.
#
#   ./build.sh          compile and build dist/CohortHubDesktop.jar
#   ./build.sh run      build and start the app
#   ./build.sh test     build and run the self test
#   ./build.sh mac      build a macOS installer (.dmg) with Java included (run on a Mac)
set -e
cd "$(dirname "$0")"

# The Fira Sans font (SIL Open Font License) is downloaded once from the Google Fonts repository.
FONTS="https://raw.githubusercontent.com/google/fonts/main/ofl/firasans"
for w in Regular Medium SemiBold Bold; do
  if [ ! -f "resources/fonts/FiraSans-$w.ttf" ]; then
    curl -fsSL "$FONTS/FiraSans-$w.ttf" -o "resources/fonts/FiraSans-$w.ttf" \
      || echo "Could not download FiraSans-$w.ttf - the app will use the system font."
  fi
done

rm -rf build dist
mkdir -p build/classes/defaults build/classes/fonts dist
javac -encoding UTF-8 -d build/classes $(find src -name "*.java")
cp data/lectures.csv data/assignments.csv build/classes/defaults/
cp resources/fonts/* build/classes/fonts/ 2>/dev/null || true
jar --create --file dist/CohortHubDesktop.jar --main-class cohorthub.Main -C build/classes .
echo "Built dist/CohortHubDesktop.jar"

case "$1" in
  run)  java -jar dist/CohortHubDesktop.jar ;;
  test) java -cp build/classes cohorthub.SelfTest ;;
  mac)
    mkdir -p build/tools
    javac -cp build/classes -d build/tools packaging/MakeIcons.java
    java -Djava.awt.headless=true -cp build/classes:build/tools MakeIcons build/icons
    iconutil -c icns build/icons/icon.iconset -o build/icons/CohortHub.icns
    jpackage --type dmg --name "Cohort Hub" --app-version 1.0.0 \
      --input dist --main-jar CohortHubDesktop.jar --main-class cohorthub.Main \
      --icon build/icons/CohortHub.icns --vendor "Rachit Ratnam Mudaliar" --dest dist
    echo "Built the .dmg in dist/"
    ;;
esac
