import java.awt.GraphicsEnvironment;
import java.awt.Rectangle;
import java.awt.Robot;
import java.awt.event.KeyEvent;
import java.awt.image.RenderedImage;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;
import java.util.stream.Stream;
import javax.imageio.ImageIO;

/**
 * Uses the packaged Showcase app like a person, with keys and a pointer, and keeps pictures of it.
 * `java DriveShowcase.java <program> <folder for pictures> [scale]`. Measures the start and the memory.
 * Fails when a check fails.
 */
public class DriveShowcase {
    static final String OS = System.getProperty("os.name");
    static final boolean MAC = OS.startsWith("Mac"), WINDOWS = OS.startsWith("Windows");
    static final int COMMAND = MAC ? KeyEvent.VK_META : KeyEvent.VK_CONTROL;
    static Robot robot;
    static Path out, settings;
    static String program, scale;
    static int picture, failed;
    static long startedAt;

    public static void main(String[] args) throws Exception {
        program = new File(args[0]).getAbsolutePath();
        out = Path.of(args[1]);
        scale = args.length > 2 ? args[2] : null;
        Files.createDirectories(out);
        settings = Files.createTempDirectory("showcase-settings");
        robot = new Robot();
        robot.setAutoDelay(25);

        List<Integer> starts = new ArrayList<>();
        for (int i = 0; i < 5; i++) {
            Process app = start("exit");
            starts.add(startTime(app));
            if (!app.waitFor(30, TimeUnit.SECONDS)) app.destroyForcibly();
        }
        System.out.println("start    first " + starts.get(0) + " ms, then " + starts.subList(1, 5) + " ms");

        // Not the theme of the system, so that the shortcut makes it dark.
        Files.writeString(settings.resolve("settings.properties"), "appearance=Light\n");
        Process app = start("true");
        startTime(app);
        robot.mouseMove(4, screen().height / 2);
        pause(2500);
        shot("home");
        System.out.println("memory   " + memory(app) + " MB with the home page");

        press(COMMAND, KeyEvent.VK_K);
        type("dialog");
        press(KeyEvent.VK_ENTER);
        pause(900);
        shot("search");
        press(KeyEvent.VK_ESCAPE);
        // Down from the field into the list, and on to another page.
        for (int i = 0; i < 4; i++) press(KeyEvent.VK_DOWN);
        press(KeyEvent.VK_ENTER);
        pause(900);
        shot("arrow-keys");
        press(COMMAND, KeyEvent.VK_K);
        type("button");
        press(KeyEvent.VK_ENTER);
        press(COMMAND, KeyEvent.VK_SHIFT, KeyEvent.VK_L);
        press(COMMAND, KeyEvent.VK_COMMA);
        pause(900);
        shot("theme");
        robot.mouseMove(screen().width / 2, screen().height / 2);
        for (int i = 0; i < 6; i++) {
            robot.mouseWheel(2);
            pause(60);
        }
        pause(500);
        shot("scrolled");
        press(COMMAND, KeyEvent.VK_SLASH);
        pause(900);
        shot("shortcuts");
        press(KeyEvent.VK_ESCAPE);
        pause(400);
        for (String screen : List.of("dashboard", "settings", "sign in")) {
            press(COMMAND, KeyEvent.VK_K);
            type(screen);
            press(KeyEvent.VK_ENTER);
            pause(900);
            shot(screen.replace(' ', '-'));
        }
        System.out.println("memory   " + memory(app) + " MB after some pages");

        check("it is still running", app.isAlive());
        close(app);

        Process again = start("true");
        startTime(again);
        pause(2000);
        shot("again");
        check("it remembers the theme", Files.readString(settings.resolve("settings.properties")).contains("appearance=Dark"));
        close(again);

        look("narrow", "window=40 60 430 700");
        look("right-to-left", "window=40 60 1000 700\nrightToLeft=true");
        look("large-text", "window=40 60 1000 700\ntextSize=200");
        look("high-contrast", "window=40 60 1000 700\nhighContrast=true\ncorners=None");
        System.exit(failed == 0 ? 0 : 1);
    }

    /** Opens the app with these settings: the home page, a component, and the theme panel. */
    static void look(String name, String choices) throws Exception {
        Files.writeString(settings.resolve("settings.properties"), choices + "\nappearance=Light\n");
        Process app = start("true");
        startTime(app);
        pause(1500);
        shot(name + "-home");
        press(COMMAND, KeyEvent.VK_K);
        pause(500);
        shot(name + "-search");
        type("card");
        press(KeyEvent.VK_ENTER);
        press(COMMAND, KeyEvent.VK_COMMA);
        pause(900);
        shot(name + "-theme");
        close(app);
    }

    /** `mode` is what the app does after its first frame: go on, or leave. */
    static Process start(String mode) throws IOException {
        ProcessBuilder builder = new ProcessBuilder(program).redirectErrorStream(true);
        String options = "-Dkui.showcase.start=" + mode + " \"-Dkui.showcase.settings=" + settings + "\"" + (scale == null ? "" : " -Dsun.java2d.uiScale=" + scale);
        builder.environment().put("JAVA_TOOL_OPTIONS", options);
        startedAt = System.nanoTime();
        return builder.start();
    }

    /** From the start of the program until its window has content, in milliseconds. */
    static int startTime(Process app) throws IOException {
        var reader = app.inputReader();
        for (String line; (line = reader.readLine()) != null; ) {
            if (line.equals("Started")) return (int) ((System.nanoTime() - startedAt) / 1_000_000);
            System.out.println("app      " + line);
        }
        throw new IllegalStateException("The app ended before it had a window");
    }

    static void close(Process app) throws Exception {
        press(COMMAND, KeyEvent.VK_Q);
        // The app ends itself after two seconds when it cannot close. What it waits for is in the list of its threads.
        if (!app.waitFor(1500, TimeUnit.MILLISECONDS)) {
            System.out.println("note     it takes more than 1.5 s to close");
            if (!WINDOWS) {
                for (ProcessHandle one : Stream.concat(Stream.of(app.toHandle()), app.descendants()).toList()) {
                    new ProcessBuilder("kill", "-3", "" + one.pid()).start().waitFor();
                }
            }
        }
        boolean closed = app.waitFor(10, TimeUnit.SECONDS);
        check("it closes with the keyboard", closed);
        if (closed) app.inputReader().lines().forEach(line -> System.out.println("app      " + line));
        app.destroyForcibly();
    }

    /** Of the app with the processes it started, in MB. The launcher on Windows is one of its own. */
    static long memory(Process app) throws Exception {
        long sum = memory(app.pid());
        for (ProcessHandle child : app.descendants().toList()) sum += memory(child.pid());
        return sum;
    }

    static long memory(long pid) throws Exception {
        String[] command = WINDOWS
            ? new String[] {"powershell", "-NoProfile", "-Command", "(Get-Process -Id " + pid + ").WorkingSet64 / 1024"}
            : new String[] {"ps", "-o", "rss=", "-p", "" + pid};
        String text = new String(new ProcessBuilder(command).start().getInputStream().readAllBytes()).trim();
        return Math.round(Double.parseDouble(text) / 1024);
    }

    static void check(String what, boolean ok) {
        System.out.println((ok ? "ok       " : "FAIL     ") + what);
        if (!ok) failed++;
    }

    static Rectangle screen() {
        return GraphicsEnvironment.getLocalGraphicsEnvironment().getDefaultScreenDevice().getDefaultConfiguration().getBounds();
    }

    static void shot(String name) throws IOException {
        File file = out.resolve(String.format("%02d-%s.png", ++picture, name)).toFile();
        // Every pixel, also with a scale of more than 100%.
        var pictures = robot.createMultiResolutionScreenCapture(screen()).getResolutionVariants();
        ImageIO.write((RenderedImage) pictures.get(pictures.size() - 1), "png", file);
    }

    static void press(int... keys) {
        for (int key : keys) robot.keyPress(key);
        for (int i = keys.length - 1; i >= 0; i--) robot.keyRelease(keys[i]);
        pause(150);
    }

    static void type(String text) {
        for (char c : text.toCharArray()) press(KeyEvent.getExtendedKeyCodeForChar(c));
        pause(300);
    }

    static void pause(int millis) {
        robot.delay(millis);
    }
}
