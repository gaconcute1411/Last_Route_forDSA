# Offline export for the six approved 24x24 SVGs. Requires Windows PowerShell.
$ErrorActionPreference = 'Stop'
Add-Type -AssemblyName WindowsBase,PresentationCore
$root = Split-Path $PSScriptRoot
$folder = Join-Path $root 'assets/game/inventory'
New-Item -ItemType Directory -Path $folder -Force | Out-Null

function Export-InventoryIcon($name, $source, $color) {
    [xml]$svg = Get-Content -Raw -LiteralPath (Join-Path $root "assets/references/$source.svg")
    $visual = New-Object Windows.Media.DrawingVisual
    $dc = $visual.RenderOpen()
    $pen = [Windows.Media.Pen]::new([Windows.Media.BrushConverter]::new().ConvertFromString($color), 2)
    $pen.StartLineCap = 'Round'
    $pen.EndLineCap = 'Round'
    $pen.LineJoin = 'Round'
    foreach ($node in $svg.svg.ChildNodes) {
        switch ($node.LocalName) {
            path { $shape = [Windows.Media.Geometry]::Parse($node.d) }
            polyline { $shape = [Windows.Media.Geometry]::Parse("M" + $node.points) }
            circle {
                $center = [Windows.Point]::new($node.cx, $node.cy)
                $shape = [Windows.Media.EllipseGeometry]::new($center, $node.r, $node.r)
            }
            default { throw "Unsupported element in $source" }
        }
        $dc.DrawGeometry($null, $pen, $shape)
    }
    $dc.Close()
    $image = [Windows.Media.Imaging.RenderTargetBitmap]::new(24,24,96,96,[Windows.Media.PixelFormats]::Pbgra32)
    $image.Render($visual)
    $encoder = New-Object Windows.Media.Imaging.PngBitmapEncoder
    $encoder.Frames.Add([Windows.Media.Imaging.BitmapFrame]::Create($image))
    $file = [IO.File]::Create((Join-Path $folder "$name.png"))
    try { $encoder.Save($file) } finally { $file.Dispose() }
}

Export-InventoryIcon GUN inventory/gun '#E9D6B3'
Export-InventoryIcon KNIFE inventory/knife '#CCDAE5'
Export-InventoryIcon AMMO ui/package '#FFCE76'
Export-InventoryIcon BOMB ui/bomb '#FF936C'
Export-InventoryIcon MEDKIT inventory/first-aid-kit '#88DAA5'
Export-InventoryIcon SERUM inventory/vaccine-bottle '#8DDDE3'
Export-InventoryIcon BACKPACK ui/backpack '#FFCE76'
foreach ($source in 'ui','inventory') {
    Copy-Item -LiteralPath "$root/assets/references/$source/LICENSE" -Destination "$folder/LICENSE-$source.txt"
}
