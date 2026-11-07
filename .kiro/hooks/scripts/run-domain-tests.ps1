# Runs the JVM tests of the domain module. Skips quietly when there is no Gradle project yet,
# and debounces repeated saves so the build is not started more often than needed.
param([string]$Root = (Resolve-Path (Join-Path $PSScriptRoot '..\..\..')).Path)
$wrapper = Join-Path $Root 'gradlew.bat'
$domain = Join-Path $Root 'domain'
if (-not (Test-Path $wrapper) -or -not (Test-Path $domain)) {
    Write-Output 'domain-tests: no Gradle project or domain module yet; skipping.'
    exit 0
}
$stamp = Join-Path $env:TEMP 'fuga-domain-tests.stamp'
if (Test-Path $stamp) {
    $age = (Get-Date) - (Get-Item $stamp).LastWriteTime
    if ($age.TotalSeconds -lt 20) {
        Write-Output 'domain-tests: ran less than 20 seconds ago; skipping.'
        exit 0
    }
}
New-Item -ItemType File -Force -Path $stamp | Out-Null
# Gradle needs a JDK. Fall back to the JDK bundled with Android Studio when JAVA_HOME is unset.
if (-not $env:JAVA_HOME) {
    $jbr = 'C:\Program Files\Android\Android Studio\jbr'
    if (Test-Path $jbr) { $env:JAVA_HOME = $jbr }
}
Push-Location $Root
try {
    & $wrapper ':domain:test' '--console=plain' '-q'
    exit $LASTEXITCODE
} finally { Pop-Location }
