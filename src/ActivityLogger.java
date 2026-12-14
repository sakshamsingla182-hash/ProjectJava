package voyageverse;

import java.io.FileWriter;
import java.io.IOException;
import java.util.Date;

/** Writes activity lines to activity_log.txt using FileWriter, on a separate thread. */
public class ActivityLogger {
    private static final String FILE = "activity_log.txt";

    public static void log(String message) {
        final String line = new Date() + " | " + message;
        Thread t = new Thread(() -> write(line));
        t.start();
    }

    // synchronized: two threads must never write to the file at the same time
    private static synchronized void write(String line) {
        try (FileWriter fw = new FileWriter(FILE, true)) {
            fw.write(line + "\n");
        } catch (IOException e) {
            System.out.println("Log write failed: " + e.getMessage());
        }
    }
}