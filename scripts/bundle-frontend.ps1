param(
    [Parameter(Mandatory=$true)]
    [string]$FrontendDistPath
)

$targetDir = Join-Path $PSScriptRoot "..\src\main\resources\static"

if (-not (Test-Path $FrontendDistPath)) {
    Write-Error "Frontend dist path not found: $FrontendDistPath"
    exit 1
}

Write-Host "Cleaning $targetDir..."
Get-ChildItem -Path $targetDir -Exclude ".gitkeep" | Remove-Item -Recurse -Force

Write-Host "Copying Angular build from $FrontendDistPath to $targetDir..."
Copy-Item -Path "$FrontendDistPath\*" -Destination $targetDir -Recurse -Force

Write-Host "Done! Now run 'mvn clean package -DskipTests' to build the single JAR."
