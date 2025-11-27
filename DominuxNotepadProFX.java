import javafx.application.Application;
import javafx.geometry.Insets;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyCodeCombination;
import javafx.scene.input.KeyCombination;
import javafx.scene.layout.*;
import javafx.stage.FileChooser;
import javafx.stage.Stage;
import javafx.scene.text.Text;
import javafx.scene.text.TextFlow;

import org.fxmisc.richtext.CodeArea;
import org.fxmisc.richtext.LineNumberFactory;
import org.fxmisc.richtext.model.StyleSpans;
import org.fxmisc.richtext.model.StyleSpansBuilder;

import java.awt.Desktop;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.HashMap;
import java.util.LinkedList;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import java.util.prefs.Preferences;
import javafx.animation.Timeline;
import javafx.animation.KeyFrame;
import javafx.util.Duration;
import javafx.scene.paint.Color;

/**
 * Dominux Notepad Pro (JavaFX Version)
 * -----------------------------------------
 * A scalable GUI notepad designed to evolve into
 * a full multi-language IDE.
 *
 * Version: 1.0.0
 * Author: Quick Red Tech
 */
public class DominuxNotepadProFX extends Application {

    private static final List<String> SUPPORTED_EXT = Arrays.asList(".java", ".py", ".html", ".htm", ".css", ".js", ".cpp", ".c", ".h");

    private Stage primaryStageRef;

    private ListView<File> fileListView;
    private TabPane editorTabs;
    private TextArea consoleArea;
    private File currentFile;
    private File workspaceDir = new File(System.getProperty("user.dir"));
    private LinkedList<File> recentFiles = new LinkedList<>();
    private boolean autoSaveEnabled = false;
    private Timeline autoSaveTimeline;
    private Map<String, RunConfig> runConfigs = new HashMap<>();
    private Preferences prefs = Preferences.userNodeForPackage(DominuxNotepadProFX.class);

    public static void main(String[] args) {
        launch(args);
    }

    @Override
    public void start(Stage primaryStage) {
        primaryStageRef = primaryStage;
        primaryStage.setTitle("Dominux Notepad Pro FX - Mini IDE");

        // -----------------------------
        // LEFT PANEL - File List (workspace)
        // -----------------------------
        fileListView = new ListView<>();
        refreshFileList();

        fileListView.getSelectionModel().selectedItemProperty().addListener((obs, oldF, newF) -> openSelectedFile(newF));

        VBox leftPanel = new VBox(fileListView);
        leftPanel.setPadding(new Insets(10));
        leftPanel.setPrefWidth(300);

        // -----------------------------
        // CENTER PANEL - Tabs (CodeArea per tab) + Console
        // -----------------------------
        editorTabs = new TabPane();
        editorTabs.setTabClosingPolicy(TabPane.TabClosingPolicy.ALL_TABS);

        consoleArea = new TextArea();
        consoleArea.setId("consoleArea");
        consoleArea.setEditable(false);
        consoleArea.setPrefHeight(150);

        VBox centerPanel = new VBox(editorTabs, new Label("Console:"), consoleArea);
        centerPanel.setPadding(new Insets(10));
        VBox.setVgrow(editorTabs, Priority.ALWAYS);

        // -----------------------------
        // TOP MENU BAR
        // -----------------------------
        MenuBar menuBar = new MenuBar();

        Menu fileMenu = new Menu("File");
        MenuItem newFile = new MenuItem("New File");
        MenuItem openFile = new MenuItem("Open File");
        MenuItem saveFile = new MenuItem("Save");
        MenuItem saveAsFile = new MenuItem("Save As...");
        MenuItem exit = new MenuItem("Exit");

        newFile.setAccelerator(new KeyCodeCombination(KeyCode.N, KeyCombination.CONTROL_DOWN));
        saveFile.setAccelerator(new KeyCodeCombination(KeyCode.S, KeyCombination.CONTROL_DOWN));

        newFile.setOnAction(e -> newFile());
        openFile.setOnAction(e -> showOpenDialog());
        saveFile.setOnAction(e -> saveCurrentFile());
        saveAsFile.setOnAction(e -> showSaveAsDialog());
        exit.setOnAction(e -> closeApp());

        fileMenu.getItems().addAll(newFile, openFile, saveFile, saveAsFile, new SeparatorMenuItem(), exit);

        Menu editMenu = new Menu("Edit");
        MenuItem clearEditor = new MenuItem("Clear Editor");
        clearEditor.setOnAction(e -> {
            Tab t = editorTabs.getSelectionModel().getSelectedItem();
            if (t != null) {
                CodeArea c = getEditorForTab(t);
                if (c != null) c.clear();
            }
        });
        editMenu.getItems().add(clearEditor);
        MenuItem runCfg = new MenuItem("Run Configuration...");
        runCfg.setOnAction(e -> openRunConfigDialog());
        editMenu.getItems().add(runCfg);

        Menu helpMenu = new Menu("Help");
        MenuItem about = new MenuItem("About Dominux");
        about.setOnAction(e -> showAbout());
        helpMenu.getItems().add(about);

        // Run menu
        Menu runMenu = new Menu("Run");
        MenuItem runItem = new MenuItem("Run Current File");
        runItem.setAccelerator(new KeyCodeCombination(KeyCode.R, KeyCombination.CONTROL_DOWN));
        runItem.setOnAction(e -> runCurrentFile());
        runMenu.getItems().add(runItem);

        menuBar.getMenus().addAll(fileMenu, editMenu, runMenu, helpMenu);

        // -----------------------------
        // VIEW menu - theme toggle
        // -----------------------------
        Menu viewMenu = new Menu("View");
        ToggleGroup themeGroup = new ToggleGroup();
        RadioMenuItem lightTheme = new RadioMenuItem("Light Theme");
        RadioMenuItem darkTheme = new RadioMenuItem("Dark Theme");
        lightTheme.setToggleGroup(themeGroup);
        darkTheme.setToggleGroup(themeGroup);
        lightTheme.setSelected(true);
        CheckMenuItem autosaveItem = new CheckMenuItem("Autosave (60s)");
        autosaveItem.setSelected(false);
        autosaveItem.selectedProperty().addListener((obs, oldV, newV) -> {
            autoSaveEnabled = newV;
            if (newV) autoSaveTimeline.play(); else autoSaveTimeline.stop();
        });
        viewMenu.getItems().addAll(lightTheme, darkTheme, new SeparatorMenuItem(), autosaveItem);
        lightTheme.setOnAction(e -> applyTheme(false));
        darkTheme.setOnAction(e -> applyTheme(true));

        menuBar.getMenus().add(viewMenu);

        // Recent files submenu under File menu
        Menu recentMenu = new Menu("Recent Files");
        fileMenu.getItems().add(0, recentMenu);
        // populate later

        // -----------------------------
        // TOOLBAR
        // -----------------------------
        ToolBar toolBar = new ToolBar();
        Button btnNew = new Button("New");
        Button btnOpen = new Button("Open");
        Button btnSave = new Button("Save");
        Button btnRun = new Button("Run");

        btnNew.setOnAction(e -> newFile());
        btnOpen.setOnAction(e -> showOpenDialog());
        btnSave.setOnAction(e -> saveCurrentFile());
        btnRun.setOnAction(e -> runCurrentFile());

        toolBar.getItems().addAll(btnNew, btnOpen, btnSave, new Separator(), btnRun);

        // Context menu for file list (open, delete, new)
        ContextMenu fileCtx = new ContextMenu();
        MenuItem ctxOpen = new MenuItem("Open");
        MenuItem ctxDelete = new MenuItem("Delete");
        MenuItem ctxNew = new MenuItem("New File...");
        ctxOpen.setOnAction(e -> openSelectedFile(fileListView.getSelectionModel().getSelectedItem()));
        ctxDelete.setOnAction(e -> deleteSelectedFile());
        ctxNew.setOnAction(e -> createFileInWorkspace());
        fileCtx.getItems().addAll(ctxOpen, ctxDelete, new SeparatorMenuItem(), ctxNew);
        fileListView.setContextMenu(fileCtx);

        // run configs defaults
        prepareDefaultRunConfigs();

        // autosave timeline (disabled by default)
        autoSaveTimeline = new Timeline(new javafx.animation.KeyFrame(javafx.util.Duration.seconds(60), e -> {
            if (autoSaveEnabled) autoSaveOpenFiles();
        }));
        autoSaveTimeline.setCycleCount(Timeline.INDEFINITE);

        // -----------------------------
        // MAIN LAYOUT
        // -----------------------------
        BorderPane mainLayout = new BorderPane();
        mainLayout.setTop(new VBox(menuBar, toolBar));
        mainLayout.setLeft(leftPanel);
        mainLayout.setCenter(centerPanel);

        Scene scene = new Scene(mainLayout, 900, 600);
        primaryStage.setScene(scene);
        // apply default (light) theme if resources exist
        applyTheme(false);
        primaryStage.show();
    }

        // ============================
        // FILE / EDITOR METHODS
        // ============================

    private void refreshFileList() {
        File[] files = workspaceDir.listFiles((dir, name) -> {
            String lower = name.toLowerCase();
            for (String ext : SUPPORTED_EXT) if (lower.endsWith(ext)) return true;
            return false;
        });
        fileListView.getItems().clear();
        if (files != null) {
            List<File> sorted = Arrays.stream(files).sorted().collect(Collectors.toList());
            fileListView.getItems().addAll(sorted);
        }
    }


    private void createFileInWorkspace() {
        TextInputDialog d = new TextInputDialog("new_file.txt");
        d.setTitle("Create File");
        d.setHeaderText("Create new file in workspace");
        d.setContentText("Filename:");
        d.showAndWait().ifPresent(name -> {
            File f = new File(workspaceDir, name);
            try {
                if (f.createNewFile()) {
                    refreshFileList();
                    openSelectedFile(f);
                } else {
                    showAlert(Alert.AlertType.ERROR, "File already exists.");
                }
            } catch (IOException ex) {
                showAlert(Alert.AlertType.ERROR, "Error creating file: " + ex.getMessage());
            }
        });
    }

    private void deleteSelectedFile() {
        File f = fileListView.getSelectionModel().getSelectedItem();
        if (f == null) {
            showAlert(Alert.AlertType.ERROR, "No file selected.");
            return;
        }
        Alert a = new Alert(Alert.AlertType.CONFIRMATION, "Delete " + f.getName() + "?", ButtonType.YES, ButtonType.NO);
        a.showAndWait().ifPresent(btn -> {
            if (btn == ButtonType.YES) {
                if (f.delete()) {
                    consoleInfo("Deleted: " + f.getName());
                    refreshFileList();
                    if (f.equals(currentFile)) {
                        currentFile = null;
                        Tab tabToRemove = findTabForFile(f);
                        if (tabToRemove != null) {
                            editorTabs.getTabs().remove(tabToRemove);
                        }
                    }
                } else {
                    showAlert(Alert.AlertType.ERROR, "Failed to delete file.");
                }
            }
        });
    }

    // Tabs helpers
    private Tab findTabForFile(File f) {
        if (f == null) return null;
        for (Tab t : editorTabs.getTabs()) {
            Object ud = t.getUserData();
            if (ud instanceof File && f.equals(ud)) return t;
        }
        return null;
    }

    private CodeArea getEditorForTab(Tab t) {
        if (t == null) return null;
        if (t.getContent() instanceof CodeArea) {
            return (CodeArea) t.getContent();
        }
        return null;
    }

    private void openTab(File f, String content) {
        Tab existing = findTabForFile(f);
        if (existing != null) {
            editorTabs.getSelectionModel().select(existing);
            return;
        }
        
        // Get file extension for syntax highlighting
        String extension = "";
        if (f != null) {
            String name = f.getName().toLowerCase();
            extension = name.contains(".") ? name.substring(name.lastIndexOf('.')) : "";
        }
        
        // Create CodeArea with syntax highlighting
        CodeArea code = new CodeArea(content == null ? "" : content);
        code.setStyle("-fx-font-family: 'Consolas', 'Monaco', 'Courier New'; -fx-font-size: 13;");
        code.setWrapText(true);
        
        // Add line numbers
        code.setParagraphGraphicFactory(LineNumberFactory.get(code));
        
        // Set up syntax highlighting for this file type
        final String ext = extension;
        Pattern pattern = getSyntaxPattern(extension);
        
        if (pattern != null) {
            // Apply initial highlighting
            code.textProperty().addListener((obs, oldVal, newVal) -> {
                code.setStyleSpans(0, applyHighlighting(newVal, pattern, ext));
            });
        }
        
        Tab t = new Tab(f == null ? "Untitled" : f.getName(), code);
        t.setUserData(f);
        t.setOnClosed(e -> {
            // nothing for now
        });
        editorTabs.getTabs().add(t);
        editorTabs.getSelectionModel().select(t);
        // update recent menu
        populateRecentMenu();
    }

    private void addRecent(File f) {
        if (f == null) return;
        recentFiles.remove(f);
        recentFiles.addFirst(f);
        while (recentFiles.size() > 10) recentFiles.removeLast();
        populateRecentMenu();
    }

    private void populateRecentMenu() {
        // find recentMenu under File menu
        MenuBar mb = (MenuBar) ((VBox) primaryStageRef.getScene().getRoot().getChildrenUnmodifiable().get(0)).getChildren().get(0);
        Menu fileMenu = mb.getMenus().get(0);
        Menu recent = null;
        for (MenuItem it : fileMenu.getItems()) if (it instanceof Menu && ((Menu) it).getText().equals("Recent Files")) recent = (Menu) it;
        if (recent == null) return;
        recent.getItems().clear();
        for (File rf : recentFiles) {
            MenuItem mi = new MenuItem(rf.getName());
            mi.setOnAction(e -> openSelectedFile(rf));
            recent.getItems().add(mi);
        }
    }

    private void openSelectedFile(File f) {
        if (f == null) return;
        currentFile = f;
        // read content
        try (BufferedReader br = new BufferedReader(new InputStreamReader(new FileInputStream(f), StandardCharsets.UTF_8))) {
            StringBuilder sb = new StringBuilder();
            String line;
            while ((line = br.readLine()) != null) {
                sb.append(line).append('\n');
            }
            openTab(f, sb.toString());
            addRecent(f);
            consoleSuccess("Opened: " + f.getName());
        } catch (IOException ex) {
            showAlert(Alert.AlertType.ERROR, "Error opening file: " + ex.getMessage());
        }
    }

    private void newFile() {
        currentFile = null;
        openTab(null, "");
        consoleInfo("New file (unsaved).");
    }

    private void showOpenDialog() {
        FileChooser fc = new FileChooser();
        fc.setTitle("Open File");
        fc.setInitialDirectory(workspaceDir);
        File f = fc.showOpenDialog(primaryStageRef);
        if (f != null) {
            openSelectedFile(f);
            refreshFileList();
        }
    }

    private void showSaveAsDialog() {
        FileChooser fc = new FileChooser();
        fc.setTitle("Save As");
        fc.setInitialDirectory(workspaceDir);
        File f = fc.showSaveDialog(primaryStageRef);
        if (f != null) {
            Tab t = editorTabs.getSelectionModel().getSelectedItem();
            if (t != null) {
                CodeArea code = getEditorForTab(t);
                try (Writer w = new BufferedWriter(new OutputStreamWriter(new FileOutputStream(f), StandardCharsets.UTF_8))) {
                    w.write(code.getText());
                    t.setUserData(f);
                    t.setText(f.getName());
                    currentFile = f;
                    consoleSuccess("Saved: " + f.getName());
                    refreshFileList();
                    addRecent(f);
                } catch (IOException ex) {
                    showAlert(Alert.AlertType.ERROR, "Error saving file: " + ex.getMessage());
                }
            }
        }
    }

    private void saveCurrentFile() {
        Tab t = editorTabs.getSelectionModel().getSelectedItem();
        if (t == null) return;
        CodeArea code = getEditorForTab(t);
        Object ud = t.getUserData();
        if (ud == null || !(ud instanceof File)) {
            // no file yet -> Save As
            showSaveAsDialog();
            return;
        }
        File f = (File) ud;
        try (Writer w = new BufferedWriter(new OutputStreamWriter(new FileOutputStream(f), StandardCharsets.UTF_8))) {
            w.write(code.getText());
            consoleSuccess("Saved: " + f.getName());
            refreshFileList();
            addRecent(f);
        } catch (IOException ex) {
            showAlert(Alert.AlertType.ERROR, "Error saving file: " + ex.getMessage());
        }
    }

    private void showAlert(Alert.AlertType type, String msg) {
        Alert alert = new Alert(type, msg, ButtonType.OK);
        alert.showAndWait();
    }

    private void showAbout() {
        showAlert(Alert.AlertType.INFORMATION, "Dominux Notepad Pro FX - Mini IDE\nVersion 1.0.0\nAuthor: Quick Red Tech");
    }

    private void closeApp() {
        System.exit(0);
    }

    private void applyTheme(boolean dark) {
        Scene s = primaryStageRef.getScene();
        s.getStylesheets().clear();
        String fileName = dark ? "dark.css" : "light.css";
        
        // Try multiple possible locations
        File[] possiblePaths = {
            new File("src/main/resources/styles/" + fileName),
            new File("src/resources/styles/" + fileName),
            new File("resources/styles/" + fileName),
            new File("styles/" + fileName)
        };
        
        File cssFile = null;
        for (File path : possiblePaths) {
            if (path.exists()) {
                cssFile = path;
                break;
            }
        }
        
        if (cssFile != null) {
            try {
                s.getStylesheets().add(cssFile.toURI().toURL().toExternalForm());
                consoleInfo("Loaded " + (dark ? "dark" : "light") + " theme");
            } catch (Exception ex) {
                consoleError("Failed to load theme: " + ex.getMessage());
            }
        } else {
            consoleWarning("CSS file not found: " + fileName);
        }
    }

    // ============================
    // RUN / BUILD SUPPORT
    // ============================

    private void runCurrentFile() {
        if (currentFile == null) {
            // if current tab has content, save to temp and run via extension
            Tab t0 = editorTabs.getSelectionModel().getSelectedItem();
            if (t0 == null) { showAlert(Alert.AlertType.ERROR, "No file open to run."); return; }
            Object ud0 = t0.getUserData();
            if (ud0 instanceof File) currentFile = (File) ud0; else {
                // create temp file if untitled
                try {
                    File tmp = File.createTempFile("dominux_tmp", ".tmp");
                    try (Writer w = new BufferedWriter(new OutputStreamWriter(new FileOutputStream(tmp), StandardCharsets.UTF_8))) {
                        CodeArea c = getEditorForTab(t0);
                        w.write(c.getText());
                    }
                    currentFile = tmp;
                } catch (IOException ex) { showAlert(Alert.AlertType.ERROR, "Cannot create temp file: " + ex.getMessage()); return; }
            }
        }
        saveCurrentFile();
        String name = currentFile.getName().toLowerCase();
        try {
            // look for per-extension custom run config
            String ext = name.contains(".") ? name.substring(name.lastIndexOf('.')) : "";
            RunConfig cfg = runConfigs.get(ext);
            if (cfg != null && cfg.command != null && !cfg.command.isEmpty()) {
                // build command
                List<String> cmd = new ArrayList<>();
                cmd.addAll(Arrays.asList(cfg.command.split(" ")));
                if (cfg.args != null && !cfg.args.isEmpty()) cmd.addAll(Arrays.asList(cfg.args.split(" ")));
                cmd.replaceAll(s -> s.replace("{file}", currentFile.getAbsolutePath()));
                runProcess(cmd.toArray(new String[0]));
                return;
            }
            if (name.endsWith(".py")) {
                runProcess(new String[]{detectPython(), currentFile.getAbsolutePath()});
            } else if (name.endsWith(".js")) {
                runProcess(new String[]{"node", currentFile.getAbsolutePath()});
            } else if (name.endsWith(".html") || name.endsWith(".htm")) {
                Desktop.getDesktop().browse(currentFile.toURI());
                consoleInfo("Opened in default browser: " + currentFile.getName());
            } else if (name.endsWith(".java")) {
                // compile then run
                String javac = "javac";
                runProcess(new String[]{javac, currentFile.getAbsolutePath()});
                String className = currentFile.getName().replaceFirst("\\\\.java$", "");
                runProcess(new String[]{"java", "-cp", currentFile.getParent(), className});
            } else if (name.endsWith(".cpp") || name.endsWith(".c")) {
                // compile to exe/out then run
                String outName = new File(currentFile.getParentFile(), "a_out").getAbsolutePath();
                if (System.getProperty("os.name").toLowerCase().contains("win")) outName += ".exe";
                runProcess(new String[]{"g++", currentFile.getAbsolutePath(), "-o", outName});
                runProcess(new String[]{outName});
            } else {
                showAlert(Alert.AlertType.INFORMATION, "Run not supported for this file type.");
            }
        } catch (IOException ex) {
            showAlert(Alert.AlertType.ERROR, "Error running file: " + ex.getMessage());
        }
    }

    private String detectPython() {
        // prefer python3 if available
        return "python";
    }

    private void prepareDefaultRunConfigs() {
        // placeholders: {file}
        runConfigs.put(".py", new RunConfig("python", "{file}", workspaceDir.getAbsolutePath()));
        runConfigs.put(".js", new RunConfig("node", "{file}", workspaceDir.getAbsolutePath()));
        runConfigs.put(".html", new RunConfig("", "", workspaceDir.getAbsolutePath()));
        runConfigs.put(".java", new RunConfig("javac", "{file}", workspaceDir.getAbsolutePath()));
        runConfigs.put(".cpp", new RunConfig("g++", "{file} -o {file}.out", workspaceDir.getAbsolutePath()));
    }

    private void openRunConfigDialog() {
        Tab t = editorTabs.getSelectionModel().getSelectedItem();
        if (t == null) { showAlert(Alert.AlertType.ERROR, "No file selected for run config."); return; }
        Object ud = t.getUserData();
        final String ext;
        if (ud instanceof File) {
            String name = ((File) ud).getName();
            ext = name.contains(".") ? name.substring(name.lastIndexOf('.')) : "";
        } else {
            ext = "";
        }
        RunConfig cfg = runConfigs.getOrDefault(ext, new RunConfig("", "", workspaceDir.getAbsolutePath()));
        Dialog<RunConfig> dlg = new Dialog<>();
        dlg.setTitle("Run Configuration");
        dlg.getDialogPane().getButtonTypes().addAll(ButtonType.OK, ButtonType.CANCEL);
        GridPane grid = new GridPane();
        grid.setHgap(10);
        grid.setVgap(10);
        TextField cmdField = new TextField(cfg.command);
        TextField argsField = new TextField(cfg.args);
        TextField wdField = new TextField(cfg.workdir);
        grid.add(new Label("Command:"), 0, 0);
        grid.add(cmdField, 1, 0);
        grid.add(new Label("Args (space-separated, use {file}):"), 0, 1);
        grid.add(argsField, 1, 1);
        grid.add(new Label("Work dir:"), 0, 2);
        grid.add(wdField, 1, 2);
        dlg.getDialogPane().setContent(grid);
        dlg.setResultConverter(bt -> bt == ButtonType.OK ? new RunConfig(cmdField.getText(), argsField.getText(), wdField.getText()) : null);
        Optional<RunConfig> res = dlg.showAndWait();
        res.ifPresent(r -> runConfigs.put(ext, r));
    }

    private static class RunConfig {
        String command;
        String args;
        String workdir;
        RunConfig(String c, String a, String w) { command = c; args = a; workdir = w; }
    }

    private void runProcess(String[] cmd) throws IOException {
        consoleInfo("Running: " + String.join(" ", cmd));
        ProcessBuilder pb = new ProcessBuilder(cmd);
        pb.directory(currentFile != null ? currentFile.getParentFile() : workspaceDir);
        pb.redirectErrorStream(false); // Keep stderr and stdout separate
        Process p = pb.start();
        
        // Read standard output
        new Thread(() -> {
            try (BufferedReader r = new BufferedReader(new InputStreamReader(p.getInputStream(), StandardCharsets.UTF_8))) {
                String line;
                while ((line = r.readLine()) != null) {
                    final String ln = line;
                    javafx.application.Platform.runLater(() -> appendConsoleText(ln + "\n", "info"));
                }
            } catch (IOException ignored) {}
        }).start();
        
        // Read error output
        new Thread(() -> {
            try (BufferedReader r = new BufferedReader(new InputStreamReader(p.getErrorStream(), StandardCharsets.UTF_8))) {
                String line;
                while ((line = r.readLine()) != null) {
                    final String ln = line;
                    javafx.application.Platform.runLater(() -> appendConsoleText(ln + "\n", "error"));
                }
            } catch (IOException ignored) {}
        }).start();
    }

    private void autoSaveOpenFiles() {
        for (Tab t : editorTabs.getTabs()) {
            Object ud = t.getUserData();
            CodeArea code = getEditorForTab(t);
            if (ud instanceof File && code != null) {
                File f = (File) ud;
                try (Writer w = new BufferedWriter(new OutputStreamWriter(new FileOutputStream(f), StandardCharsets.UTF_8))) {
                    w.write(code.getText());
                    javafx.application.Platform.runLater(() -> appendConsoleText("Autosaved: " + f.getName() + "\n", "info"));
                } catch (IOException ignored) {}
            }
        }
    }

    // ============================
    // SYNTAX HIGHLIGHTING
    // ============================
    private static final String JAVA_KEYWORDS = "abstract|assert|boolean|break|byte|case|catch|char|class|const|continue|default|do|double|else|enum|extends|final|finally|float|for|goto|if|implements|import|instanceof|int|interface|long|native|new|package|private|protected|public|return|short|static|strictfp|super|switch|synchronized|this|throw|throws|transient|try|void|volatile|while";
    
    private StyleSpans<Collection<String>> applyHighlighting(String text, Pattern pattern, String extension) {
        if (text == null || text.isEmpty()) {
            return new StyleSpansBuilder<Collection<String>>().add(Collections.emptyList(), 0).create();
        }
        
        Matcher matcher = pattern.matcher(text);
        int lastKwEnd = 0;
        StyleSpansBuilder<Collection<String>> spansBuilder = new StyleSpansBuilder<>();
        
        while (matcher.find()) {
            String styleClass = null;
            
            // Check which group matched
            if (matcher.group("keyword") != null) {
                styleClass = "keyword";
            } else if (matcher.group("string") != null) {
                styleClass = "string";
            } else if (matcher.group("comment") != null) {
                styleClass = "comment";
            }
            
            if (styleClass != null) {
                spansBuilder.add(Collections.emptyList(), matcher.start() - lastKwEnd);
                spansBuilder.add(Collections.singleton(styleClass), matcher.end() - matcher.start());
                lastKwEnd = matcher.end();
            }
        }
        spansBuilder.add(Collections.emptyList(), text.length() - lastKwEnd);
        
        return spansBuilder.create();
    }
    
    private Pattern getSyntaxPattern(String extension) {
        if (extension.equals(".java")) {
            return Pattern.compile("(?<keyword>\\b(" + JAVA_KEYWORDS + ")\\b)|(?<string>\"([^\\\\\"]|\\\\.)*\")|(?<comment>//.*?$|/\\*.*?\\*/)", Pattern.DOTALL | Pattern.MULTILINE);
        } else if (extension.equals(".py")) {
            return Pattern.compile("(?<keyword>\\b(False|None|True|and|as|assert|async|await|break|class|continue|def|del|elif|else|except|finally|for|from|global|if|import|in|is|lambda|nonlocal|not|or|pass|raise|return|try|while|with|yield)\\b)|(?<string>\"\"\".*?\"\"\"|'''.*?'''|\"([^\\\\\"]|\\\\.)*\"|'([^\\\\']|\\\\.)*')|(?<comment>#.*?$)", Pattern.DOTALL | Pattern.MULTILINE);
        } else if (extension.equals(".cpp") || extension.equals(".c") || extension.equals(".h")) {
            return Pattern.compile("(?<keyword>\\b(int|float|double|char|void|bool|auto|const|static|volatile|extern|inline|struct|class|union|enum|typedef|return|if|else|for|while|do|break|continue|switch|case|default|namespace|using|try|catch|throw|new|delete|nullptr|true|false|public|private|protected)\\b)|(?<string>\"([^\\\\\"]|\\\\.)*\")|(?<comment>//.*?$|/\\*.*?\\*/)", Pattern.DOTALL | Pattern.MULTILINE);
        } else if (extension.equals(".js") || extension.equals(".html") || extension.equals(".htm")) {
            return Pattern.compile("(?<keyword>\\b(function|const|let|var|if|else|for|while|do|return|break|continue|switch|case|default|try|catch|finally|throw|new|class|extends|async|await|true|false|null|undefined)\\b)|(?<string>\"([^\\\\\"]|\\\\.)*\"|'([^\\\\']|\\\\.)*'|`([^\\\\`]|\\\\.)*`)|(?<comment>//.*?$|/\\*.*?\\*/|<!--.*?-->)", Pattern.DOTALL | Pattern.MULTILINE);
        } else if (extension.equals(".css")) {
            return Pattern.compile("(?<keyword>\\b(color|background|font|margin|padding|border|width|height|display|position|flex|grid|animation|transition)\\b)|(?<string>#[0-9a-fA-F]{3,6}|\"([^\\\\\"]|\\\\.)*\")|(?<comment>/\\*.*?\\*/)", Pattern.DOTALL | Pattern.MULTILINE);
        }
        return null;
    }

    private void updateSyntaxDisplay(TextArea displayArea, String text, Pattern pattern, String extension) {
        if (text == null || text.isEmpty()) {
            displayArea.clear();
            return;
        }
        
        // Parse and display syntax highlighting
        StringBuilder highlighted = new StringBuilder();
        Matcher matcher = pattern.matcher(text);
        int lastEnd = 0;
        int keywordCount = 0;
        int stringCount = 0;
        int commentCount = 0;
        
        // Show first 5 lines with syntax analysis
        String[] lines = text.split("\n", 6);
        int lineCount = Math.min(lines.length, 5);
        
        for (int i = 0; i < lineCount; i++) {
            String line = lines[i];
            matcher.reset(line);
            lastEnd = 0;
            
            while (matcher.find()) {
                // Add non-matching text
                if (matcher.start() > lastEnd) {
                    highlighted.append(line, lastEnd, matcher.start());
                }
                
                // Add colored token
                String matchedText = matcher.group();
                if (matcher.group("keyword") != null) {
                    highlighted.append("[KW:").append(matchedText).append("]");
                    keywordCount++;
                } else if (matcher.group("string") != null) {
                    highlighted.append("[STR:").append(matchedText.substring(0, Math.min(10, matchedText.length()))).append("...]");
                    stringCount++;
                } else if (matcher.group("comment") != null) {
                    highlighted.append("[COM:").append(matchedText.substring(0, Math.min(10, matchedText.length()))).append("...]");
                    commentCount++;
                } else {
                    highlighted.append(matchedText);
                }
                lastEnd = matcher.end();
            }
            
            // Add remaining text
            if (lastEnd < line.length()) {
                highlighted.append(line, lastEnd, line.length());
            }
            
            if (i < lineCount - 1) {
                highlighted.append("\n");
            }
        }
        
        // Show summary
        highlighted.append("\n\n--- SYNTAX ANALYSIS ---\n");
        highlighted.append("Keywords: ").append(keywordCount).append("\n");
        highlighted.append("Strings: ").append(stringCount).append("\n");
        highlighted.append("Comments: ").append(commentCount).append("\n");
        highlighted.append("[KW]=Keyword | [STR]=String | [COM]=Comment");
        
        displayArea.setText(highlighted.toString());
    }
    
    private void applyBasicSyntaxHighlighting(TextArea textArea, String extension) {
        // Base styling
        textArea.setStyle("-fx-font-family: 'Consolas', 'Monaco', 'Courier New'; -fx-font-size: 13;");
        textArea.setWrapText(true);
    }

    // ============================
    // COLORED CONSOLE OUTPUT
    // ============================
    private void appendConsoleText(String text, String type) {
        // Type: "error" (red), "success" (green), "warning" (orange), "info" (default)
        javafx.application.Platform.runLater(() -> {
            String prefix = "";
            if ("error".equals(type)) {
                prefix = "[ERROR] ";
            } else if ("success".equals(type)) {
                prefix = "[OK] ";
            } else if ("warning".equals(type)) {
                prefix = "[WARN] ";
            }
            consoleArea.appendText(prefix + text);
        });
    }

    private void consoleError(String msg) {
        appendConsoleText(msg + "\n", "error");
    }

    private void consoleSuccess(String msg) {
        appendConsoleText(msg + "\n", "success");
    }

    private void consoleWarning(String msg) {
        appendConsoleText(msg + "\n", "warning");
    }

    private void consoleInfo(String msg) {
        appendConsoleText(msg + "\n", "info");
    }

}

