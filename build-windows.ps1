param([switch]$Installer)

$ErrorActionPreference = 'Stop'

if ([Environment]::OSVersion.Platform -ne [PlatformID]::Win32NT) {
    throw 'Run this script on Windows.'
}

$javac = (Get-Command javac.exe -CommandType Application | Select-Object -First 1).Source
$jdkBin = Split-Path -Parent $javac
$jar = Join-Path $jdkBin 'jar.exe'
$jpackage = Join-Path $jdkBin 'jpackage.exe'
$appName = 'SKUPPS JUMP !'
$version = ([xml](Get-Content -LiteralPath (Join-Path $PSScriptRoot 'pom.xml') -Raw)).project.version
$sources = @(Get-ChildItem -LiteralPath (Join-Path $PSScriptRoot 'src/main/java') -Recurse -Filter '*.java' -File |
    Select-Object -ExpandProperty FullName)

$output = Join-Path $PSScriptRoot 'build/windows'
if (Test-Path -LiteralPath $output) {
    $output = Join-Path $output (Get-Date -Format 'yyyyMMdd-HHmmssfff')
}
$null = New-Item -ItemType Directory -Path $output -Force

$tempRoot = (Resolve-Path -LiteralPath ([IO.Path]::GetTempPath())).ProviderPath
$work = Join-Path $tempRoot ('JumpMan-' + [guid]::NewGuid().ToString('N'))
$null = New-Item -ItemType Directory -Path $work
try {
    $classes = Join-Path $work 'classes'
    $inputDir = Join-Path $work 'input'
    $packages = Join-Path $work 'packages'
    $null = New-Item -ItemType Directory -Path $classes, $inputDir, $packages

    & $javac --release 21 -encoding UTF-8 -d $classes $sources
    if ($LASTEXITCODE -ne 0) { throw 'Java compilation failed.' }

    $jarArgs = @('--create', '--file', (Join-Path $inputDir 'jump-man.jar'), '--main-class', 'jumpman.Main', '-C', $classes, '.')
    $launcherOptions = @()
    $compilerVersion = & $javac -version
    if ($compilerVersion -match '^javac (\d+)' -and [int]$Matches[1] -ge 22) {
        $nativeClasses = Join-Path $work 'native-classes'
        $null = New-Item -ItemType Directory -Path $nativeClasses
        $nativeSource = Join-Path $PSScriptRoot 'src/main/java22/jumpman/WindowsGamepad.java'
        & $javac --release 22 -encoding UTF-8 -cp $classes -d $nativeClasses $nativeSource
        if ($LASTEXITCODE -ne 0) { throw 'XInput compilation failed.' }
        $jarArgs += @('--release', '22', '-C', $nativeClasses, '.')
        $launcherOptions = @('--java-options', '--enable-native-access=ALL-UNNAMED')
    }
    & $jar @jarArgs
    if ($LASTEXITCODE -ne 0) { throw 'JAR creation failed.' }

    & $jpackage --type app-image --name $appName --app-version $version --dest $packages `
        --input $inputDir --main-jar 'jump-man.jar' --add-modules java.desktop @launcherOptions
    if ($LASTEXITCODE -ne 0) { throw 'Windows launcher packaging failed.' }

    $appImage = Join-Path $packages $appName
    Copy-Item -LiteralPath $appImage -Destination $output -Recurse
    Write-Output (Join-Path (Join-Path $output $appName) "$appName.exe")
    if ($Installer) {
        # Match the upgrade code of the Windows releases packaged as Jump Man.
        & $jpackage --type exe --name $appName --app-version $version --dest $packages `
            --app-image $appImage --win-per-user-install --win-menu --win-shortcut `
            --win-upgrade-uuid 'beee8bb3-f223-319d-9139-25cdf6ebaba0'
        if ($LASTEXITCODE -ne 0) { throw 'Windows installer packaging failed. Check that WiX is on PATH.' }
        $installerName = "$appName-$version.exe"
        Copy-Item -LiteralPath (Join-Path $packages $installerName) -Destination $output
        Write-Output (Join-Path $output $installerName)
    }
} finally {
    $resolvedWork = (Resolve-Path -LiteralPath $work).ProviderPath
    if ([IO.Path]::GetDirectoryName($resolvedWork) -eq $tempRoot.TrimEnd('\') -and $resolvedWork -eq $work) {
        Remove-Item -LiteralPath $resolvedWork -Recurse -Force
    }
}
