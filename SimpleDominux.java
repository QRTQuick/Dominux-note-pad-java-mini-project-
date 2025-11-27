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

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;

public class SimpleDominux extends Application {
    private TabPane editorTabs;
    private ListView<File> fileListView;
    private TextArea consoleArea;
    private MenuBar menuBar;
    private File workspaceDir = new File(System.getProperty("user.dir"));

    public static void main(String[] args) {
        launch(args);
    }

    @Override
    public void start(Stage primaryStage) throws Exception {
        primaryStage.setTitle("Simple Dominux");

        // Basic editor UI
        menuBar = new MenuBar();
        Menu fileMenu = new Menu("File");
        MenuItem newFile = new MenuItem("New");
        MenuItem openFile = new MenuItem("Open");
        MenuItem saveFile = new MenuItem("Save");
        fileMenu.getItems().addAll(newFile, openFile, saveFile);
        menuBar.getMenus().add(fileMenu);

        editorTabs = new TabPane();
        editorTabs.setTabClosingPolicy(TabPane.TabClosingPolicy.ALL_TABS);

        consoleArea = new TextArea();
        consoleArea.setEditable(false);
        consoleArea.setPrefHeight(120);

        SplitPane split = new SplitPane(editorTabs, consoleArea);
        split.setDividerPosition(0, 0.75);

        BorderPane root = new BorderPane();
        root.setTop(menuBar);
        root.setCenter(split);

        Scene scene = new Scene(root, 800, 600);
        primaryStage.setScene(scene);
        primaryStage.show();

        // open an initial tab
        openTab(null, "");
    }

    private void openTab(File f, String content) {
        TextArea code = new TextArea(content == null ? "" : content);
        code.setWrapText(true);
        Tab t = new Tab(f == null ? "Untitled" : f.getName(), code);
        t.setUserData(f);
        editorTabs.getTabs().add(t);
        editorTabs.getSelectionModel().select(t);
    }
}