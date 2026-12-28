[CmdletBinding()]
param(
    [Parameter(Mandatory)][ValidatePattern('^[a-z0-9_.-]+:[a-z0-9_./-]+$')][string]$Fish,
    [string]$Log = 'run/logs/latest.log',
    [guid]$RunId,
    [ValidateSet('Completed','Canceled','Failed')][string]$Expect = 'Completed',
    [ValidateRange(0,2147483647)][int]$MinHits = 0,
    [switch]$Perfect
)
$ErrorActionPreference = 'Stop'
$run = $null
$result = $null
$target = [regex]::Escape($Fish)
$stream = [IO.File]::Open((Resolve-Path -LiteralPath $Log).Path, [IO.FileMode]::Open, [IO.FileAccess]::Read, [IO.FileShare]::ReadWrite -bor [IO.FileShare]::Delete)
$reader = [IO.StreamReader]::new($stream)
try {
    while ($null -ne ($line = $reader.ReadLine())) {
        if ($line -cmatch "SCTK_TEST start=([0-9a-f-]{36}) fish=$target\s*$") {
            if ($PSBoundParameters.ContainsKey('RunId') -and $RunId.ToString() -cne $Matches[1]) { continue }
            $run = $Matches[1]
            $result = $null
        } elseif ($run -and $line -cmatch "SCTK_TEST result=$run fish=$target completed=(true|false) canceled=(true|false) hits=(-?\d+) perfect=(true|false)\s*$") {
            $result = [pscustomobject]@{
                Run = $run
                Fish = $Fish
                Outcome = if ($Matches[2] -eq 'true') { 'Canceled' } elseif ($Matches[1] -eq 'true') { 'Completed' } else { 'Failed' }
                Hits = [int]$Matches[3]
                Perfect = $Matches[4] -eq 'true'
            }
        }
    }
} finally {
    $reader.Dispose()
}
if (!$run) { throw 'No matching SCTK test started.' }
if (!$result) { throw 'The selected test has no result yet.' }
if ($result.Outcome -ne $Expect -or ($MinHits -gt 0 -and $result.Hits -lt $MinHits) -or ($Perfect -and !$result.Perfect)) {
    throw "Unexpected result for $Fish ($run): $($result.Outcome), hits=$($result.Hits), perfect=$($result.Perfect)"
}
$result
