package dev.opencraft;

import android.content.Context;

import java.io.File;
import java.io.FileWriter;
import java.io.PrintWriter;
import java.io.StringWriter;

/**
 * Crash and progress reporting for a build that runs where nobody can attach a debugger.
 *
 * <p>Two files carry the evidence. {@code crash.txt} holds a Java exception with its stack, written
 * by the default uncaught handler and by any subsystem that catches a fatal problem itself.
 * {@code state.txt} holds the last heartbeat of the render loop — stage, frame count, heap use and
 * the entity counts — and exists only while the loop is running. A process that dies from a native
 * fault, an out of memory kill or a driver abort writes no exception, so the state file is what
 * says where it was when the process vanished.</p>
 *
 * <p>Both files are shown in a dialog on the next launch and then deleted, so a report is never
 * swallowed silently and never repeated.</p>
 */
public final class Diagnostics {

    private static final String CRASH_FILE = "crash.txt";
    private static final String STATE_FILE = "state.txt";
    private static final long SNAPSHOT_INTERVAL_NANOS = 2_000_000_000L;

    /** Set once by {@link #install(Context)}; all writes are ignored until then. */
    private static File directory;

    /** The work the render thread is doing, so a native death leaves a trace of the stage. */
    private static volatile String stage = "start";

    private static long lastSnapshotNanos;

    private Diagnostics() {
    }

    /** Installs the uncaught handler and remembers where the reports live. */
    public static void install(Context context) {
        directory = context.getFilesDir();
        final Thread.UncaughtExceptionHandler previous = Thread.getDefaultUncaughtExceptionHandler();
        Thread.setDefaultUncaughtExceptionHandler((thread, problem) -> {
            record("uncaught on " + thread.getName(), problem);
            if (previous != null) previous.uncaughtException(thread, problem);
        });
    }

    /** Names the current stage of the render loop: {@code tick}, {@code stream}, {@code render}. */
    public static void stage(String name) {
        stage = name;
    }

    /** Appends one exception with the state that led to it. */
    public static void record(String tag, Throwable problem) {
        if (directory == null) return;
        StringWriter buffer = new StringWriter();
        problem.printStackTrace(new PrintWriter(buffer));
        try (FileWriter writer = new FileWriter(new File(directory, CRASH_FILE), true)) {
            writer.write("--- " + tag + " at " + new java.util.Date() + "\n");
            writer.write("stage=" + stage + "\n");
            writer.write(buffer.toString());
            writer.write("\n");
        } catch (Exception ignored) {
            // Reporting must never itself crash the app.
        }
    }

    /** Appends a note that is not an exception, such as a failed shader compile. */
    public static void note(String tag, String text) {
        if (directory == null) return;
        try (FileWriter writer = new FileWriter(new File(directory, CRASH_FILE), true)) {
            writer.write("--- " + tag + " at " + new java.util.Date() + "\n");
            writer.write("stage=" + stage + "\n");
            writer.write(text);
            writer.write("\n");
        } catch (Exception ignored) {
            // Reporting must never itself crash the app.
        }
    }

    /**
     * True at most once every two seconds, so the caller only assembles the state text when it is
     * about to be written.
     */
    public static boolean heartbeatDue() {
        if (directory == null) return false;
        long now = System.nanoTime();
        if (now - lastSnapshotNanos < SNAPSHOT_INTERVAL_NANOS) return false;
        lastSnapshotNanos = now;
        return true;
    }

    /** Rewrites the heartbeat file with the state text assembled by the render loop. */
    public static void heartbeat(String detail) {
        if (directory == null) return;
        Runtime runtime = Runtime.getRuntime();
        long usedMb = (runtime.totalMemory() - runtime.freeMemory()) / (1024L * 1024L);
        long totalMb = runtime.totalMemory() / (1024L * 1024L);
        long maxMb = runtime.maxMemory() / (1024L * 1024L);
        String text = "stage=" + stage
                + " heap=" + usedMb + "/" + totalMb + "MB max=" + maxMb + "MB"
                + " threads=" + Thread.activeCount()
                + " " + detail;
        // Overwrite rather than append: only the last heartbeat matters.
        try (FileWriter writer = new FileWriter(new File(directory, STATE_FILE), false)) {
            writer.write(text);
            writer.write("\n");
        } catch (Exception ignored) {
            // Reporting must never itself crash the app.
        }
    }

    /** The render loop stopped cleanly, so the state file is not evidence of a crash. */
    public static void stoppedCleanly() {
        if (directory == null) return;
        new File(directory, STATE_FILE).delete();
        stage = "paused";
    }

    /**
     * @return the report to show, or {@code null} when the previous run ended cleanly
     */
    public static String pendingReport(Context context) {
        File crash = new File(context.getFilesDir(), CRASH_FILE);
        File state = new File(context.getFilesDir(), STATE_FILE);
        if (crash.isFile()) {
            String text = read(crash, 120);
            return "The app stopped with an exception:\n\n" + text;
        }
        if (state.isFile()) {
            String text = read(state, 20);
            state.delete();
            return "The app was killed without a Java exception, most likely by the system:"
                    + " out of memory, or the graphics driver. Last state:\n\n" + text;
        }
        return null;
    }

    /** Removes the reports once they have been shown. */
    public static void clear(Context context) {
        new File(context.getFilesDir(), CRASH_FILE).delete();
        new File(context.getFilesDir(), STATE_FILE).delete();
    }

    private static String read(File file, int maxLines) {
        StringBuilder text = new StringBuilder();
        try (java.io.BufferedReader reader = new java.io.BufferedReader(
                new java.io.FileReader(file))) {
            String line;
            int lines = 0;
            while ((line = reader.readLine()) != null && lines < maxLines) {
                text.append(line).append('\n');
                lines++;
            }
            if (line != null) text.append("... (truncated)\n");
        } catch (Exception problem) {
            text.append("unreadable: ").append(problem);
        }
        return text.toString();
    }
}
