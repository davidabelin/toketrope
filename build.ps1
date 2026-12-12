# Build helper: loads the portable toolchain for this window, then runs Gradle.
#   .\build.ps1                 -> assembleRelease (signed APK in app\build\outputs\apk\release\)
#   .\build.ps1 test            -> unit tests
#   .\build.ps1 installRelease  -> build and install on the connected Pixel over USB
param([Parameter(ValueFromRemainingArguments = $true)] [string[]] $GradleArgs = @('assembleRelease'))

. (Join-Path $PSScriptRoot '..\toolchain\env.ps1')
& (Join-Path $PSScriptRoot 'gradlew.bat') @GradleArgs
exit $LASTEXITCODE
