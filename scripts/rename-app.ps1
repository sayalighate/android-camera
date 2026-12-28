param(
    [Parameter(Mandatory)][ValidatePattern('^[a-z][a-z0-9_]*(\.[a-z][a-z0-9_]*)+$')][string]$Package,
    [Parameter(Mandatory)][string]$Name
)
$ErrorActionPreference = 'Stop'
$root = Split-Path $PSScriptRoot
$old = 'com.example.template'
$utf8 = New-Object Text.UTF8Encoding $false

# Move source directories
foreach ($set in 'main', 'test') {
    $base = Join-Path $root "app/src/$set/kotlin"
    $src = Join-Path $base ($old -replace '\.', '/')
    if (Test-Path $src) {
        $dst = Join-Path $base ($Package -replace '\.', '/')
        New-Item -ItemType Directory $dst -Force | Out-Null
        Get-ChildItem $src -File | Move-Item -Destination $dst
        Remove-Item (Join-Path $base 'com/example') -Recurse -Force -ErrorAction SilentlyContinue
    }
}

# Replace package references and app name
$files = Get-ChildItem (Join-Path $root 'app') -Recurse -Include *.kt, *.kts, *.xml |
    Where-Object { $_.FullName -notmatch '\\build\\' }
foreach ($f in $files) {
    $t = [IO.File]::ReadAllText($f.FullName)
    $n = $t.Replace($old, $Package).Replace('<string name="app_name">Mobile App Template</string>', "<string name=`"app_name`">$Name</string>")
    if ($n -ne $t) { [IO.File]::WriteAllText($f.FullName, $n, $utf8) }
}
Write-Host "Renamed to $Package ($Name)"
