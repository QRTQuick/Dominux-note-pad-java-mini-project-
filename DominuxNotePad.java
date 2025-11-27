import java.io.*;
import java.util.ArrayList;
import java.util.Scanner;

/**
 * Dominux NotePad (CLI Version)
 * ----------------------------------------------
 * A clean, scalable command-line notepad designed
 * for speed and future expansion into a full GUI
 * and multi-language IDE.
 *
 * Version: 1.0.0
 * Author: Quick Red Tech
 */
public class DominuxNotePad {

    // File where all notes are stored
    private static final String FILE_NAME = "dominux_notes.txt";

    // In-memory note storage
    private static ArrayList<String> notes = new ArrayList<>();

    // ANSI Styling (optional)
    private static final String RESET = "\u001B[0m";
    private static final String RED = "\u001B[31m";
    private static final String GREEN = "\u001B[32m";
    private static final String BLACK = "\u001B[30m";
    private static final String BOLD = "\u001B[1m";

    public static void main(String[] args) {
        clearScreen();
        showWelcomeScreen();
        loadNotes(); // load existing notes from file

        Scanner sc = new Scanner(System.in);

        while (true) {
            showMenu();
            System.out.print(GREEN + "\nSelect an option (1-4): " + RESET);
            String input = sc.nextLine().trim();

            switch (input) {
                case "1" -> createNote(sc);
                case "2" -> viewNotes();
                case "3" -> deleteNote(sc);
                case "4" -> {
                    saveNotes();
                    System.out.println(RED + "\nDominux shutting down... Goodbye!" + RESET);
                    return;
                }
                default -> System.out.println(RED + "Invalid option. Try again." + RESET);
            }
        }
    }

    // -----------------------------------------------------
    //                   WELCOME SCREEN
    // -----------------------------------------------------
    private static void showWelcomeScreen() {
        System.out.println(GREEN + "==================================================" + RESET);
        System.out.println(RED + BOLD + "                DOMINUX NOTEPAD" + RESET);
        System.out.println(GREEN + "==================================================" + RESET);

        System.out.println(BLACK + "   A scalable CLI notepad designed for speed.");
        System.out.println("   Future-ready: Will evolve into a full GUI + IDE.");
        System.out.println(GREEN + "--------------------------------------------------" + RESET);

        System.out.println(BLACK + "   Created by: Quick Red Tech");
        System.out.println("   Version: 1.0.0");
        System.out.println(GREEN + "--------------------------------------------------" + RESET);

        System.out.println(RED + " Loading your notes..." + RESET);

        pause(2500);
        clearScreen();
    }

    // -----------------------------------------------------
    //                        MENU
    // -----------------------------------------------------
    private static void showMenu() {
        System.out.println(GREEN + "\n==================================================" + RESET);
        System.out.println(RED + BOLD + "                     MAIN MENU" + RESET);
        System.out.println(GREEN + "==================================================" + RESET);

        System.out.println(GREEN + " [1]" + RESET + "  Create a New Note");
        System.out.println(GREEN + " [2]" + RESET + "  View Your Notes");
        System.out.println(GREEN + " [3]" + RESET + "  Delete a Note");
        System.out.println(GREEN + " [4]" + RESET + "  Exit Program");

        System.out.println(GREEN + "--------------------------------------------------" + RESET);
    }

    // -----------------------------------------------------
    //                   CREATE A NOTE
    // -----------------------------------------------------
    private static void createNote(Scanner sc) {
        System.out.println(GREEN + "\nWrite your note below:" + RESET);
        System.out.println(BLACK + "Type '/done' on a new line to finish." + RESET);

        StringBuilder note = new StringBuilder();

        // Multi-line note input
        while (true) {
            String line = sc.nextLine();
            if (line.equalsIgnoreCase("/done")) break;
            note.append(line).append("\n");
        }

        notes.add(note.toString().trim());
        System.out.println(GREEN + "Note saved!" + RESET);
    }

    // -----------------------------------------------------
    //                   VIEW NOTES
    // -----------------------------------------------------
    private static void viewNotes() {
        if (notes.isEmpty()) {
            System.out.println(RED + "No notes found." + RESET);
            return;
        }

        System.out.println(GREEN + "\n================= YOUR NOTES =================" + RESET);

        for (int i = 0; i < notes.size(); i++) {
            System.out.println(RED + "\nNote " + (i + 1) + ":" + RESET);
            System.out.println(BLACK + notes.get(i) + RESET);
            System.out.println(GREEN + "----------------------------------------------" + RESET);
        }
    }

    // -----------------------------------------------------
    //                   DELETE A NOTE
    // -----------------------------------------------------
    private static void deleteNote(Scanner sc) {
        viewNotes();
        if (notes.isEmpty()) return;

        System.out.print(RED + "Enter note number to delete: " + RESET);
        int index = sc.nextInt() - 1;
        sc.nextLine(); // clear leftover newline

        if (index >= 0 && index < notes.size()) {
            notes.remove(index);
            System.out.println(GREEN + "Note deleted!" + RESET);
        } else {
            System.out.println(RED + "Invalid note number." + RESET);
        }
    }

    // -----------------------------------------------------
    //                   LOAD NOTES
    // -----------------------------------------------------
    private static void loadNotes() {
        try (BufferedReader br = new BufferedReader(new FileReader(FILE_NAME))) {
            StringBuilder note = new StringBuilder();
            String line;

            while ((line = br.readLine()) != null) {
                // Separator between notes
                if (line.equals("----")) {
                    notes.add(note.toString().trim());
                    note = new StringBuilder();
                } else {
                    note.append(line).append("\n");
                }
            }

            // Add last note if file doesn't end with ----
            if (note.length() > 0) {
                notes.add(note.toString().trim());
            }

        } catch (IOException ignored) {
            // File doesn't exist on first run – safe to ignore
        }
    }

    // -----------------------------------------------------
    //                   SAVE NOTES
    // -----------------------------------------------------
    private static void saveNotes() {
        try (PrintWriter pw = new PrintWriter(new FileWriter(FILE_NAME))) {
            for (String note : notes) {
                pw.println(note);
                pw.println("----"); // note separator
            }
        } catch (IOException e) {
            System.out.println(RED + "Error saving notes!" + RESET);
        }
    }

    // -----------------------------------------------------
    //                   UTILITY FUNCTIONS
    // -----------------------------------------------------
    private static void clearScreen() {
        try {
            if (System.getProperty("os.name").contains("Windows"))
                new ProcessBuilder("cmd", "/c", "cls").inheritIO().start().waitFor();
            else
                System.out.print("\033[H\033[2J");
        } catch (Exception ignored) {
        }
    }

    private static void pause(long ms) {
        try {
            Thread.sleep(ms);
        } catch (InterruptedException ignored) {
        }
    }
}
