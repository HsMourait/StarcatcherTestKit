[CmdletBinding()]
param(
    [Parameter(Mandatory)][string]$Screenshot,
    [ValidateRange(1, 12)][int]$GuiScale = 2,
    [ValidateSet('Visible','Hidden')][string]$Expect = 'Visible'
)
# Check unscaled screenshots with the default font and no chat covering the panel.
$ErrorActionPreference = 'Stop'
Add-Type -AssemblyName System.Drawing
$image = [System.Drawing.Bitmap]::new((Resolve-Path -LiteralPath $Screenshot).Path)
try {
    $statusColors = @(0x55FF55,0xFFFF55,0xFF5555,0xAAAAAA,0xCC66FF)
    # Minecraft may slightly dim text during blending (e.g. white becomes FCFCFC).
    # Compare channels separately to avoid carry between adjacent RGB components.
    $statusColors = foreach ($rgb in $statusColors) {
        [System.Drawing.Color]::FromArgb($rgb)
    }
    $rows = foreach ($row in 0..3) {
        # The status baseline is fixed. The optional nearest-spot line shifts the header up.
        $top = $image.Height - (16 + 10 * $row) * $GuiScale
        if ($top -lt 0) { throw 'GUI scale exceeds screenshot height.' }
        $count = 0
        $right = [Math]::Min($image.Width, 110 * $GuiScale)
        for ($x = 10 * $GuiScale; $x -lt $right; $x++) {
            for ($y = $top; $y -lt $top + 9 * $GuiScale; $y++) {
                $pixel = $image.GetPixel($x, $y)
                if ($row -gt 0) {
                    if ($pixel.R -ge 251 -and $pixel.G -ge 251 -and $pixel.B -ge 251) { $count++ }
                    continue
                }
                foreach ($color in $statusColors) {
                    if ([Math]::Abs([int]$pixel.R - $color.R) -le 4 -and
                        [Math]::Abs([int]$pixel.G - $color.G) -le 4 -and
                        [Math]::Abs([int]$pixel.B - $color.B) -le 4) {
                        $count++
                        break
                    }
                }
            }
        }
        $count -ge (15 * $GuiScale * $GuiScale)
    }
    $visible = $rows[0] -and $rows[1] -and $rows[2]
    if (($Expect -eq 'Visible' -and !$visible) -or ($Expect -eq 'Hidden' -and ($rows -contains $true))) {
        throw "Expected $Expect. Text rows detected from bottom to top: $rows"
    }
    [pscustomobject]@{ Visible = $visible; TextRows = @($rows -eq $true).Count }
} finally {
    $image.Dispose()
}
