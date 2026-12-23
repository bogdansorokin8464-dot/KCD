#!/usr/bin/env bash
# Installs a real Forge server with all required mods, starts a normal Overworld, and runs /locate
# for both generated structures from the console. Fails if either search cannot find a valid start.
set -euo pipefail
cd "$(dirname "$0")/.."

mc=1.20.1
forge=47.4.0
cold_sweat_file=$(sed -n 's/^cold_sweat_file_id=//p' gradle.properties)
refurbished_file=$(sed -n 's/^refurbished_furniture_file_id=//p' gradle.properties)
framework_file=$(sed -n 's/^framework_file_id=//p' gradle.properties)
java=${JAVA_HOME_17_X64:+$JAVA_HOME_17_X64/bin/}java

rm -rf run-production
mkdir -p run-production/mods
cp build/libs/zimovka-*.jar run-production/mods/
cd run-production
curl -sSfL -o installer.jar "https://maven.minecraftforge.net/net/minecraftforge/forge/$mc-$forge/forge-$mc-$forge-installer.jar"
"$java" -jar installer.jar --installServer > installer.log
curl -sSfL -o mods/cold-sweat.jar \
    "https://cursemaven.com/curse/maven/cold-sweat-506194/$cold_sweat_file/cold-sweat-506194-$cold_sweat_file.jar"
curl -sSfL -o mods/refurbished-furniture.jar \
    "https://cursemaven.com/curse/maven/refurbished-furniture-897116/$refurbished_file/refurbished-furniture-897116-$refurbished_file.jar"
curl -sSfL -o mods/framework.jar \
    "https://cursemaven.com/curse/maven/framework-549225/$framework_file/framework-549225-$framework_file.jar"
echo "eula=true" > eula.txt
printf 'online-mode=false\n' > server.properties

mkfifo console
"$java" -Xmx2G "@libraries/net/minecraftforge/forge/$mc-$forge/unix_args.txt" nogui < console > server.log 2>&1 &
server=$!
exec 3> console
for _ in $(seq 300); do
    grep -q 'Done (' server.log && break
    kill -0 "$server" 2> /dev/null || break
    sleep 1
done
if kill -0 "$server" 2> /dev/null; then
    echo "locate structure zimovka:house" >&3
    sleep 5
    echo "locate structure zimovka:farm" >&3
    sleep 15
    echo "stop" >&3
    timeout 90 tail --pid="$server" -f /dev/null || kill "$server"
fi
exec 3>&-
cat server.log

if ! grep -q 'Done (' server.log; then
    echo "SMOKE TEST FAILED: the server did not start"
    exit 1
fi
if grep -E '/(ERROR|FATAL)\]' server.log | grep -i zimovka; then
    echo "SMOKE TEST FAILED: errors mentioning zimovka"
    exit 1
fi
locates=$(grep -Eic 'The nearest .* is at' server.log || true)
if [ "$locates" -lt 2 ]; then
    echo "SMOKE TEST FAILED: /locate did not find both Zimovka structures"
    exit 1
fi
echo "SMOKE TEST PASSED: /locate found the house and farm"
