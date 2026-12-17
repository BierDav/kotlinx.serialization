#!/usr/bin/env bash
# Build and pack DotKtX.Kotlinx.Serialization.{Compiler,Core,Json} into clr/artifacts/packages.
# Additional arguments are passed to dotnet build/pack (e.g. -p:DotKtXSerializationVersionSuffix=bierdav.12).
set -euo pipefail
CLR="$(cd -- "$(dirname -- "${BASH_SOURCE[0]}")/.." && pwd -P)"
cd "$CLR"
OUT="$CLR/artifacts/packages"
rm -f "$OUT"/DotKtX.Kotlinx.Serialization.*.nupkg
dotnet pack "$CLR/src/Compiler/Compiler.proj" --configuration Release -o "$OUT" "$@"
dotnet build "$CLR/src/Json/Json.ktproj" --configuration Release -m:1 "$@"
for project in Core Json; do
  dotnet pack "$CLR/src/$project/$project.ktproj" --configuration Release --no-build --no-restore -m:1 -o "$OUT" "$@"
done
ls "$OUT"/DotKtX.Kotlinx.Serialization.*.nupkg
