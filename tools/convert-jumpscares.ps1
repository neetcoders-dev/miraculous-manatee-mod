<#
.SYNOPSIS
    Turns every image in jumpscare-originals/ into a Minecraft-ready jumpscare PNG.

.DESCRIPTION
    Minecraft can only load PNGs, and resource file names must be lowercase (a-z, 0-9, _ . -).
    This script fixes both and shrinks big photos so they use less memory:

      - reads PNG, JPG/JPEG, AVIF, WEBP, BMP, GIF (first frame) and TIFF
      - scales each image down to fit inside MaxSize x MaxSize pixels (never scales up)
      - writes it as <lowercase_name>.png into the mod's textures/gui/jumpscares/ folder

    Originals stay in jumpscare-originals/ (git-ignored). Re-running overwrites the PNGs it made.
    Needs ffmpeg on PATH (winget install Gyan.FFmpeg).

.EXAMPLE
    .\tools\convert-jumpscares.ps1
    .\tools\convert-jumpscares.ps1 -MaxSize 1920
#>
param(
    [string]$Source = (Join-Path $PSScriptRoot '..\jumpscare-originals'),
    [string]$Destination = (Join-Path $PSScriptRoot '..\src\main\resources\assets\miraculousmanatee\textures\gui\jumpscares'),
    [int]$MaxSize = 1280
)

$ErrorActionPreference = 'Stop'

if (-not (Get-Command ffmpeg -ErrorAction SilentlyContinue)) {
    throw 'ffmpeg was not found. Install it with: winget install Gyan.FFmpeg (then open a new terminal).'
}
if (-not (Test-Path $Source)) {
    throw "No originals folder at $Source. Create it and put your images in it."
}
New-Item -ItemType Directory -Force $Destination | Out-Null

$images = Get-ChildItem -File $Source |
    Where-Object { $_.Extension -match '^\.(png|jpe?g|avif|webp|bmp|gif|tiff?)$' }
if (-not $images) {
    Write-Host "No images found in $Source."
    return
}

$scale = "scale='min($MaxSize,iw)':'min($MaxSize,ih)':force_original_aspect_ratio=decrease"
foreach ($image in $images) {
    $name = ($image.BaseName.ToLowerInvariant() -replace '[^a-z0-9_.-]+', '_').Trim('_', '.')
    if (-not $name) {
        $name = 'jumpscare'
    }
    $output = Join-Path $Destination "$name.png"

    & ffmpeg -hide_banner -loglevel error -y -i $image.FullName -frames:v 1 -update 1 -vf $scale $output
    if ($LASTEXITCODE -ne 0) {
        Write-Warning "Could not convert $($image.Name)"
        continue
    }
    $kb = [math]::Round((Get-Item $output).Length / 1KB)
    Write-Host ("{0} -> {1}.png ({2} KB)" -f $image.Name, $name, $kb)
}
