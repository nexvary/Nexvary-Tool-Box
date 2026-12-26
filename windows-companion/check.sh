#!/usr/bin/env bash
set -eu
cd "$(dirname "$0")"
scratch=$(mktemp -d)
trap 'rm -f "$scratch/token" "$scratch/token.new" "$scratch/token.ok"; rm -rf "$scratch/classes"; rmdir "$scratch"' EXIT
javac -d "$scratch/classes" ../share/src/main/java/com/nexvary/share/Pair.java Checks/Interop.java
dotnet run --project Checks
dotnet run --no-build --project Checks -- fixture "$scratch/token" &
server=$!
java -cp "$scratch/classes" Interop "$scratch/token"
wait "$server"
