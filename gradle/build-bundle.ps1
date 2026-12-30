# Retry distribution downloads only. Never repeat a failed build.
$ErrorActionPreference = 'Stop'
$wrapper = Join-Path $PSScriptRoot 'wrapper'
$options = @(':bundle:jar') + $args
$java = if ($env:JAVA_HOME) { Join-Path $env:JAVA_HOME 'bin\java.exe' } else { 'java.exe' }
$properties = [IO.File]::ReadAllText((Join-Path $wrapper 'gradle-wrapper.properties'))
if ($properties -notmatch '(?m)^distributionSha256Sum=[0-9a-fA-F]{64}\s*$') {
    throw 'A pinned Gradle distribution checksum is required for mirror downloads.'
}

# Reuse a successful mirror on subsequent builds, including offline builds.
# Only select from the fixed list, never trust URLs read from local state.
$official = 'services.gradle.org/distributions'
$sources = @('mirrors.cloud.tencent.com/gradle', 'mirrors.huaweicloud.com/gradle', $official)
$lastSource = '.gradle\bootstrap\last-source'
if (Test-Path -LiteralPath $lastSource) {
    $last = (Get-Content -LiteralPath $lastSource -Raw).Trim()
    if ($sources -ccontains $last) {
        $sources = @($last) + @($sources | Where-Object { $_ -ne $last })
    }
}

foreach ($mirror in $sources) {
    if ($mirror -eq $official) {
        & .\gradlew.bat --version
        if ($LASTEXITCODE -eq 0) {
            if (Test-Path -LiteralPath $lastSource) {
                Set-Content -LiteralPath $lastSource -Value $official -Encoding ASCII
            }
            & .\gradlew.bat @options
            exit $LASTEXITCODE
        }
        continue
    }
    # Keep the distribution checksum intact. Never rewrite the tracked wrapper.
    $dir = New-Item -ItemType Directory -Force -Path ".gradle\bootstrap\$($mirror.Split('/')[0])"
    $jar = Join-Path $dir.FullName 'gradle-wrapper.jar'
    Copy-Item -LiteralPath (Join-Path $wrapper 'gradle-wrapper.jar') -Destination $jar
    $config = $properties.Replace($official, $mirror)
    [IO.File]::WriteAllText((Join-Path $dir.FullName 'gradle-wrapper.properties'), $config)
    Write-Host "Trying Gradle distribution from $mirror"
    & $java -jar $jar --version
    if ($LASTEXITCODE -eq 0) {
        Set-Content -LiteralPath $lastSource -Value $mirror -Encoding ASCII
        & $java -jar $jar @options
        exit $LASTEXITCODE
    }
}
throw 'Gradle bootstrap failed. Check JDK 17 and network access.'
