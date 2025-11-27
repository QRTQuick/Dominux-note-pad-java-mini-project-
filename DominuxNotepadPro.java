import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.event.*;
import java.io.*;
import java.util.ArrayList;

/**
 * Dominux Notepad Pro (GUI Version)
 * --------------------------------------------------------------
 * A scalable GUI notepad that will later evolve
 * into a full multi-language IDE.
 *
 * Version: 1.0.0
 * Author: Quick Red Tech
 */
public class DominuxNotepadPro extends JFrame {

    private static final String FILE_NAME = "dominux_notes.txt";
    private ArrayList<String> notes = new ArrayList<>();

    // GUI Components
    private JList<String> notesList;
    private DefaultListModel<String> listModel;
    private JTextArea noteEditor;

    public DominuxNotepadPro() {
        setTitle("Dominux Notepad Pro");
        setSize(900, 600);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLocationRelativeTo(null);

        loadNotes();
        setupUI();
    }

    /**
     * Initialize and arrange all GUI components
     */
    private void setupUI() {
        // Main layout
        setLayout(new BorderLayout());

        // -------------------------------
        //          LEFT PANEL
        // -------------------------------
        listModel = new DefaultListModel<>();
        for (String n : notes) listModel.addElement(shortPreview(n));

        notesList = new JList<>(listModel);
        notesList.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        notesList.addListSelectionListener(e -> loadSelectedNote());

        JScrollPane listScroll = new JScrollPane(notesList);
        listScroll.setPreferredSize(new Dimension(250, 600));
        listScroll.setBorder(new EmptyBorder(10, 10, 10, 10));

        // -------------------------------
        //          RIGHT PANEL
        // -------------------------------
        noteEditor = new JTextArea();
        noteEditor.setFont(new Font("Consolas", Font.PLAIN, 15));

        JScrollPane editorScroll = new JScrollPane(noteEditor);

        // -------------------------------
        //          TOP MENU BAR
        // -------------------------------
        JMenuBar menuBar = new JMenuBar();

        JMenu fileMenu = new JMenu("File");
        JMenuItem newNote = new JMenuItem("New Note");
        JMenuItem saveNote = new JMenuItem("Save");
        JMenuItem deleteNote = new JMenuItem("Delete");
        JMenuItem exit = new JMenuItem("Exit");

        newNote.addActionListener(e -> createNewNote());
        saveNote.addActionListener(e -> saveCurrentNote());
        deleteNote.addActionListener(e -> deleteCurrentNote());
        exit.addActionListener(e -> closeApp());

        fileMenu.add(newNote);
        fileMenu.add(saveNote);
        fileMenu.add(deleteNote);
        fileMenu.addSeparator();
        fileMenu.add(exit);

        menuBar.add(fileMenu);
        setJMenuBar(menuBar);

        // -------------------------------
        //          ADD PANELS
        // -------------------------------
        add(listScroll, BorderLayout.WEST);
        add(editorScroll, BorderLayout.CENTER);
    }

    /**
     * Create a short preview of a note
     */
    private String shortPreview(String text) {
        text = text.replace("\n", " ");
        return text.length() <= 30 ? text : text.substring(0, 30) + "...";
    }

    /**
     * Load selected note into the editor
     */
    private void loadSelectedNote() {
        int index = notesList.getSelectedIndex();
        if (index >= 0 && index < notes.size()) {
            noteEditor.setText(notes.get(index));
        }
    }

    /**
     * Create a new empty note
     */
    private void createNewNote() {
        notes.add("");
        listModel.addElement("New Note");
        notesList.setSelectedIndex(notes.size() - 1);
        noteEditor.setText("");
    }

    /**
     * Save the note that is currently open
     */
    private void saveCurrentNote() {
        int index = notesList.getSelectedIndex();
        if (index == -1) {
            JOptionPane.showMessageDialog(this, "No note selected.", "Error", JOptionPane.ERROR_MESSAGE);
            return;
        }

        String newContent = noteEditor.getText();
        notes.set(index, newContent);
        listModel.set(index, shortPreview(newContent));

        saveNotes();

        JOptionPane.showMessageDialog(this, "Note saved!", "Saved", JOptionPane.INFORMATION_MESSAGE);
    }

    /**
     * Delete the currently selected note
     */
    private void deleteCurrentNote() {
        int index = notesList.getSelectedIndex();
        if (index == -1) {
            JOptionPane.showMessageDialog(this, "No note selected.", "Error", JOptionPane.ERROR_MESSAGE);
            return;
        }

        notes.remove(index);
        listModel.remove(index);

        noteEditor.setText("");
        saveNotes();
    }

    /**
     * Load notes from the storage file
     */
    private void loadNotes() {
        try (BufferedReader br = new BufferedReader(new FileReader(FILE_NAME))) {
            StringBuilder note = new StringBuilder();
            String line;

            while ((line = br.readLine()) != null) {
                if (line.equals("----")) {
                    notes.add(note.toString().trim());
                    note = new StringBuilder();
                } else {
                    note.append(line).append("\n");
                }
            }

            if (note.length() > 0) {
                notes.add(note.toString().trim());
            }

        } catch (IOException ignored) {}
    }

    /**
     * Save all notes to disk
     */
    private void saveNotes() {
        try (PrintWriter pw = new PrintWriter(new FileWriter(FILE_NAME))) {
            for (String n : notes) {
                pw.println(n);
                pw.println("----");
            }
        } catch (IOException e) {
            JOptionPane.showMessageDialog(this, "Error saving notes!", "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    /**
     * Clean closing of the app
     */
    private void closeApp() {
        saveNotes();
        System.exit(0);
    }

    /**
     * Start the application
     */
    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            new DominuxNotepadPro().setVisible(true);
        });
    }
}
