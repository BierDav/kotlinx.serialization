# kotlinx.serialization on the CLR (DotKt)

This directory builds kotlinx.serialization **1.13.0** core and JSON for .NET with
[DotKt](https://github.com/tmyt/dotkt) 0.9.37, following the porting pattern of `tmyt/dotktx.compose`:
upstream `core/commonMain` and `formats/json/commonMain` compile **unchanged** (`DotKt.Sdk.Mpp`,
`DotKtCommon`), and the CLR `actual`s live in `src/*/clrMain`.

| Package | Contents |
|---|---|
| `DotKtX.Kotlinx.Serialization.Core` | `kotlinx.serialization` core (`src/Core`) |
| `DotKtX.Kotlinx.Serialization.Json` | `kotlinx.serialization.json` (`src/Json`) |
| `DotKtX.Kotlinx.Serialization.Compiler` | the upstream `kotlin-serialization-compiler-plugin-embeddable` 2.4.21 JAR, registered with kotc through `buildTransitive` (`src/Compiler`) |

Core depends on the Compiler package, so any project that references Core or Json compiles its
`@Serializable` classes with the plugin inside kotc. The plugin must match the Kotlin compiler that
DotKt embeds (2.4.21 for DotKt 0.9.37); the package fails the build otherwise.

## Build

```sh
cd clr
dotnet build src/Json/Json.ktproj -c Release
dotnet run -c Release --project tests/serialization-smoke/serialization-smoke.ktproj
./scripts/pack.sh -p:DotKtXSerializationVersionSuffix=dev   # -> artifacts/packages
```

CI (`.github/workflows/clr.yml`) builds, runs the smoke test and publishes the nupkgs (version
`1.13.0-bierdav.<run>`; Compiler `2.4.21-bierdav.<run>`) to the rolling prerelease `ci-clr-dotkt`:

```sh
gh release download ci-clr-dotkt -R BierDav/kotlinx.serialization -p '*.nupkg' -D packages
```

See [docs/clr-notes.md](../docs/clr-notes.md) for what differs from the other platforms.
