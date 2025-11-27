# Run DominuxNotepadProFX from the project root directory
# This ensures CSS files are found in src/main/resources/styles/

$projectRoot = Split-Path -Parent $MyInvocation.MyCommand.Path
$FX_LIB = "C:\javafx-sdk-20.0.2\lib"

# Check if javafx sdk exists
if (-not (Test-Path $FX_LIB)) {
    Write-Host "Error: JavaFX SDK not found at $FX_LIB" -ForegroundColor Red
    Write-Host "Please update the FX_LIB path in this script."
    exit 1
}

# Change to project root to ensure resources are found
Push-Location $projectRoot

# Run the application from project root
Write-Host "Starting Dominux Notepad Pro FX..." -ForegroundColor Green
java --module-path "$FX_LIB" --add-modules javafx.controls,javafx.fxml DominuxNotepadProFX

Pop-Location
