# Privacy check for the MAIN build: fails if it declares INTERNET, or if main sources contain
# network URLs or secret patterns. A future online variant must live under a path containing
# "online" (for example src/online) and is excluded.
param([string]$Root = (Resolve-Path (Join-Path $PSScriptRoot '..\..\..')).Path)
$violations = New-Object System.Collections.Generic.List[string]
$skipDir = '[\\/](build|\.gradle|\.git|\.kiro|docs|node_modules|\.idea)[\\/]'
$online = '[\\/][^\\/]*online[^\\/]*[\\/]'

# 1. INTERNET permission in main manifests (comments stripped first)
$manifests = Get-ChildItem -Path $Root -Recurse -Filter 'AndroidManifest.xml' -File -ErrorAction SilentlyContinue |
    Where-Object { $_.FullName -notmatch $skipDir -and $_.FullName -notmatch $online -and $_.FullName -match '[\\/]src[\\/]main[\\/]' }
foreach ($m in $manifests) {
    $text = [regex]::Replace((Get-Content $m.FullName -Raw), '<!--.*?-->', '', 'Singleline')
    if ($text -match 'android\.permission\.INTERNET') {
        $violations.Add("INTERNET declared in main manifest: $($m.FullName)")
    }
}

# 2. URLs and secret patterns in source and build files
$files = Get-ChildItem -Path $Root -Recurse -File -Include *.kt,*.java,*.xml,*.gradle,*.kts,*.properties -ErrorAction SilentlyContinue |
    Where-Object { $_.FullName -notmatch $skipDir -and $_.FullName -notmatch $online -and $_.Name -ne 'local.properties' }
$allowedHosts = 'schemas\.android\.com|www\.w3\.org|www\.apache\.org|developer\.android\.com|kiroween\.devpost\.com|github\.com'
$secretPatterns = @(
    'AIza[0-9A-Za-z_\-]{35}', 'sk-[A-Za-z0-9]{20,}', 'ghp_[A-Za-z0-9]{36}', 'AKIA[0-9A-Z]{16}',
    '-----BEGIN (RSA |EC |OPENSSH )?PRIVATE KEY-----',
    '(?i)(api[_-]?key|secret|token|password)\s*[:=]\s*["''][^"'']{8,}["'']'
)
foreach ($f in $files) {
    $inMain = $f.FullName -match '[\\/]src[\\/]main[\\/]' -or $f.Extension -in '.gradle','.kts','.properties'
    $text = Get-Content $f.FullName -Raw
    if ($null -eq $text) { continue }
    if ($inMain) {
        foreach ($u in [regex]::Matches($text, 'https?://([A-Za-z0-9.\-]+)')) {
            if ($u.Groups[1].Value -notmatch $allowedHosts) {
                $violations.Add("Network URL in main source: $($f.FullName): $($u.Value)")
            }
        }
    }
    foreach ($p in $secretPatterns) {
        if ($text -match $p) { $violations.Add("Possible secret in $($f.FullName) (pattern $p)") }
    }
}

if ($manifests.Count -eq 0 -and $files.Count -eq 0) {
    Write-Output 'privacy-check: no project files yet; nothing to check.'
    exit 0
}
if ($violations.Count -gt 0) {
    [Console]::Error.WriteLine('privacy-check FAILED:')
    $violations | ForEach-Object { [Console]::Error.WriteLine(' - ' + $_) }
    exit 1
}
Write-Output 'privacy-check: OK.'
exit 0
