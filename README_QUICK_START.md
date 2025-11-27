# DominuxNotepadProFX - Multi-Language IDE

A lightweight Java-based IDE supporting Java, Python, and C++ with tabs, file management, autosave, and a simple run button.

## Features
- **Multi-file support** with tabs
- **File management**: Create, open, delete files in workspace
- **Run support**: Compile and run Java, Python, and C++ files
- **Autosave**: Automatically saves all open files every 60 seconds
- **Recent Files**: Quick access to recently opened files
- **Run Configuration**: Customize compile/run commands per language
- **Light/Dark themes**: Switch between themes via View menu
- **Console output**: See compilation and execution results in real-time

## Requirements
- **Java 11+** (with `javac` and `java` on PATH)
- **JavaFX 20** (or similar) SDK installed at: `C:\javafx-sdk-20.0.2\lib`
- **Python** (for running .py files) on PATH
- **g++** (for running .cpp files) on PATH

## Compilation

### Windows (PowerShell)
```powershell
$FX_LIB = "C:\javafx-sdk-20.0.2\lib"
javac --module-path "$FX_LIB" --add-modules javafx.controls,javafx.fxml DominuxNotepadProFX.java
```

### macOS/Linux
```bash
FX_LIB="/path/to/javafx-sdk-20/lib"
javac --module-path "$FX_LIB" --add-modules javafx.controls,javafx.fxml DominuxNotepadProFX.java
```

## Running

### Windows (PowerShell)
```powershell
# Using the provided run script
.\run.ps1

# Or manually:
$FX_LIB = "C:\javafx-sdk-20.0.2\lib"
java --module-path "$FX_LIB" --add-modules javafx.controls,javafx.fxml DominuxNotepadProFX
```

### macOS/Linux
```bash
FX_LIB="/path/to/javafx-sdk-20/lib"
java --module-path "$FX_LIB" --add-modules javafx.controls,javafx.fxml DominuxNotepadProFX
```

## Usage

1. **Open/Create Files**: 
   - Right-click in the file list (left panel) to create or open files
   - Use File menu for Save, Save As, New File

2. **Edit**:
   - Use tabs to switch between open files
   - All open files are autosaved every 60 seconds

3. **Run Code**:
   - Click "Run" button (or use Run menu) to compile and execute the current file
   - Output appears in the console area at the bottom
   - Use Run > Configuration to customize compile/run commands per language

4. **Theme**:
   - Use View menu to toggle between Light and Dark themes

## Supported Languages

- **.java** — Compiled with `javac`, executed with `java`
- **.py** — Executed with `python` interpreter
- **.cpp** — Compiled with `g++`, executed as `.cpp.out`

## File Structure
```
├── DominuxNotepadProFX.java      # Main application
├── src/main/resources/styles/
│   ├── light.css                 # Light theme
│   └── dark.css                  # Dark theme
├── run.ps1                        # PowerShell run script
└── README.md                      # This file
```

## Troubleshooting

**"JavaFX SDK not found"**: Update the `FX_LIB` path in the run script or compilation command.

**"python: command not found"**: Add Python to your PATH.

**"g++ not found"**: Install MinGW (Windows) or use your system's C++ compiler, then add to PATH.

**Compilation errors about missing modules**: Ensure JavaFX SDK is correct version and path is right.

## License
See LICENSE file.
