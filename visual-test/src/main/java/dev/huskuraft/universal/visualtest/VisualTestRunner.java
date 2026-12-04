package dev.huskuraft.universal.visualtest;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.TimeUnit;
import java.util.function.BooleanSupplier;

import dev.huskuraft.universal.api.events.lifecycle.ClientTick;
import dev.huskuraft.universal.api.platform.Client;
import dev.huskuraft.universal.api.platform.Platform;
import dev.huskuraft.universal.api.renderer.Renderer;
import dev.huskuraft.universal.visualtest.check.ItemDataCheck;
import dev.huskuraft.universal.visualtest.hooks.VisualTestHooks;
import dev.huskuraft.universal.visualtest.scene.Draw;
import dev.huskuraft.universal.visualtest.scene.GuiScene;
import dev.huskuraft.universal.visualtest.scene.GuiScenes;
import dev.huskuraft.universal.visualtest.scene.Scene;
import dev.huskuraft.universal.visualtest.scene.WorldScene;
import dev.huskuraft.universal.visualtest.scene.WorldScenes;

/**
 * Drives one visual test run from client ticks: wait for the title screen, open the template
 * world, shoot every scene off and on, write {@code visual-test/result.json}, quit.
 *
 * <p>In {@code bootstrap} mode (1.17.1 only) it creates the template world instead: a superflat
 * world with the player as a spectator at {@link WorldScene#CAMERA} looking north, at noon, with
 * the daylight and weather cycles off. Everything the scenes depend on lives in that world's
 * {@code level.dat}, so no later version needs code to set it up.
 */
final class VisualTestRunner {

    static final String WORLD = "visual-test";
    private static final int TITLE_TIMEOUT = 20 * 180;
    private static final int WORLD_TIMEOUT = 20 * 120;
    private static final int WORLD_SETTLE = 20 * 5;
    private static final long WATCHDOG_MINUTES = 10;

    private final VisualTestClient entrance;
    private final String mode;
    private final Path output;
    private final Deque<Step> steps = new ArrayDeque<>();
    private final Set<String> screens = new LinkedHashSet<>();
    private final List<String> errors = new ArrayList<>();
    private final List<String> prompts = new ArrayList<>();
    private final List<String[]> shots = new ArrayList<>();
    /** In-game checks: {name, PASS or FAIL, detail}. */
    private final List<String[]> checks = new ArrayList<>();
    private final long startedAt = System.currentTimeMillis();

    private Scene scene;
    private boolean sceneContent;
    /** World render events since the scene was last switched; 0 means the event never fired. */
    private volatile int worldRenders;
    private volatile boolean finished;
    private boolean joined;

    VisualTestRunner(VisualTestClient entrance, String mode) {
        this.entrance = entrance;
        this.mode = mode;
        this.output = Platform.getInstance().getGameDir().resolve("visual-test");
    }

    void register() {
        try {
            // Screenshot.grab only makes the last directory of workDir/screenshots.
            Files.createDirectories(output.resolve("screenshots"));
        } catch (IOException e) {
            throw new IllegalStateException("Cannot create " + output, e);
        }
        entrance.getEventRegistry().getClientTickEvent().register(this::onClientTick);
        entrance.getEventRegistry().getRenderWorldEvent().register(this::onRenderWorld);

        waitUntil("the title screen", () -> !VisualTestHooks.isLoading() && VisualTestHooks.screenName() != null, TITLE_TIMEOUT);
        waitTicks(20);
        if (mode.equals("bootstrap")) {
            bootstrap();
        } else {
            shoot();
        }

        var watchdog = new Thread(() -> {
            try {
                Thread.sleep(TimeUnit.MINUTES.toMillis(WATCHDOG_MINUTES));
            } catch (InterruptedException e) {
                return;
            }
            if (!finished) {
                errors.add("watchdog: not finished after " + WATCHDOG_MINUTES + " minutes");
                writeResult("timeout");
                Runtime.getRuntime().halt(2);
            }
        }, "Visual Test Watchdog");
        watchdog.setDaemon(true);
        watchdog.start();
    }

    private void shoot() {
        run(() -> VisualTestHooks.openWorld(WORLD, () -> errors.add("opening " + WORLD + " was cancelled")));
        waitUntil("the template world", this::inWorld, WORLD_TIMEOUT);
        run(() -> VisualTestHooks.setHudHidden(true));
        // Placed by command on every version, not only by the template: 26.1+ keeps player data
        // per UUID, and a dev run gets a new UUID each launch, so the saved position is not used.
        for (var command : placeCommands()) {
            run(() -> VisualTestHooks.runCommand(command));
            waitTicks(2);
        }
        waitTicks(WORLD_SETTLE);
        for (var scene : WorldScenes.all()) {
            shootScene(scene);
        }
        for (var scene : GuiScenes.all()) {
            shootScene(scene);
        }
        // After every shot: the check places blocks, which no scene must see.
        checkItemData();
    }

    /** {@link ItemDataCheck}: gives the player a filled shulker box, then checks on the server thread. */
    private void checkItemData() {
        for (var command : ItemDataCheck.GIVE_COMMANDS) {
            run(() -> VisualTestHooks.runCommand(command));
            waitTicks(5);
        }
        var state = new Object() {
            boolean requested;
            volatile List<String[]> results;
            int waited;
        };
        steps.add(() -> {
            if (!state.requested) {
                state.requested = true;
                var server = VisualTestHooks.server();
                if (server == null) {
                    state.results = List.<String[]>of(new String[]{"item_data", "FAIL", "no singleplayer server"});
                } else {
                    server.execute(() -> {
                        try {
                            state.results = ItemDataCheck.run(server);
                        } catch (Throwable throwable) {
                            throwable.printStackTrace();
                            state.results = List.<String[]>of(new String[]{"item_data", "FAIL", throwable.toString()});
                        }
                    });
                }
                return false;
            }
            if (state.results != null) {
                for (var result : state.results) {
                    checks.add(result);
                    log("check " + result[0] + " " + result[1] + ": " + result[2]);
                }
                return true;
            }
            if (++state.waited > 200) {
                throw new IllegalStateException("the item data check did not finish on the server");
            }
            return false;
        });
    }

    private void shootScene(Scene scene) {
        var off = scene.name() + "_off.png";
        var on = scene.name() + "_on.png";
        run(() -> show(scene, false));
        waitTicks(scene.settleTicks());
        screenshot(off);
        run(() -> show(scene, true));
        waitTicks(scene.settleTicks());
        screenshot(on);
        run(() -> show(null, false));
        run(() -> shots.add(new String[]{scene.name(), off, on}));
    }

    private void bootstrap() {
        run(() -> VisualTestHooks.createWorld(WORLD));
        waitUntil("the new world", this::inWorld, WORLD_TIMEOUT);
        waitTicks(WORLD_SETTLE);
        var camera = WorldScene.CAMERA;
        for (var command : List.of(
                "gamerule doDaylightCycle false",
                "gamerule doWeatherCycle false",
                "gamerule doMobSpawning false",
                "time set 6000",
                "weather clear 1000000",
                "gamemode spectator @a",
                "tp @a " + camera[0] + " " + camera[1] + " " + camera[2] + " 180 0")) {
            run(() -> VisualTestHooks.runCommand(command));
            waitTicks(2);
        }
        waitTicks(40);
    }

    /** Spectator (no gravity, no hand) at {@link WorldScene#CAMERA}, looking north, at noon, in clear weather. */
    private static List<String> placeCommands() {
        var camera = WorldScene.CAMERA;
        return List.of(
                "gamemode spectator @a",
                "tp @a " + camera[0] + " " + camera[1] + " " + camera[2] + " 180 0",
                "time set 6000",
                "weather clear 1000000");
    }

    private boolean inWorld() {
        // 26.1+ asks to back up any world saved before it; recorded, since it is a real difference.
        var prompt = VisualTestHooks.screenName();
        if (VisualTestHooks.answerPrompt()) {
            prompts.add(prompt);
            log("answered " + prompt);
        }
        var client = client();
        joined = client != null && client.getWorld() != null && client.getPlayer() != null && VisualTestHooks.screenName() == null;
        return joined;
    }

    private Client client() {
        return entrance.getRunningClient();
    }

    private void show(Scene next, boolean content) {
        var client = client();
        if (scene instanceof GuiScene) {
            client.setPanel(null);
        }
        scene = next;
        sceneContent = content;
        worldRenders = 0;
        if (next instanceof GuiScene gui) {
            client.setPanel(gui.createScreen(entrance, content));
        }
    }

    private void onRenderWorld(Renderer renderer, float deltaTick) {
        worldRenders++;
        if (scene instanceof WorldScene world) {
            Draw.backdrop(renderer);
            if (sceneContent) {
                world.render(renderer, client().getWorld());
            }
        }
    }

    private void onClientTick(Client client, ClientTick.Phase phase) {
        if (phase != ClientTick.Phase.END || finished) {
            return;
        }
        if (joined) {
            // A grabbed mouse turns the camera whenever it moves; the scenes need a fixed view.
            VisualTestHooks.releaseMouse();
        }
        var screen = VisualTestHooks.screenName();
        if (screen != null && screens.add(screen)) {
            log("screen " + screen);
        }
        try {
            var step = steps.peek();
            if (step == null) {
                finish("ok");
            } else if (step.tick()) {
                steps.poll();
            }
        } catch (Throwable throwable) {
            errors.add(throwable.toString());
            throwable.printStackTrace();
            finish("error");
        }
    }

    private void finish(String status) {
        finished = true;
        writeResult(status);
        log(status + " in " + (System.currentTimeMillis() - startedAt) / 1000 + "s");
        VisualTestHooks.quit();
    }

    // ---- steps ----------------------------------------------------------------------------------

    private interface Step {
        /** Advances one tick; true when the step is complete. */
        boolean tick();
    }

    private void run(Runnable action) {
        steps.add(() -> {
            action.run();
            return true;
        });
    }

    private void waitTicks(int ticks) {
        var remaining = new int[]{ticks};
        steps.add(() -> --remaining[0] <= 0);
    }

    private void waitUntil(String what, BooleanSupplier condition, int timeoutTicks) {
        var waited = new int[]{0};
        steps.add(() -> {
            if (condition.getAsBoolean()) {
                return true;
            }
            if (++waited[0] > timeoutTicks) {
                throw new IllegalStateException("timed out waiting for " + what + " (screen: " + VisualTestHooks.screenName() + ")");
            }
            return false;
        });
    }

    private void screenshot(String fileName) {
        var state = new Object() {
            boolean requested;
            volatile String message;
            int waited;
        };
        steps.add(() -> {
            if (!state.requested) {
                state.requested = true;
                VisualTestHooks.screenshot(output.toFile(), fileName, message -> state.message = message);
                return false;
            }
            if (state.message != null && Files.exists(output.resolve("screenshots").resolve(fileName))) {
                log("shot " + fileName + " after " + worldRenders + " world render events");
                return true;
            }
            if (++state.waited > 200) {
                throw new IllegalStateException("screenshot " + fileName + " was not written (" + state.message + ")");
            }
            return false;
        });
    }

    // ---- result ---------------------------------------------------------------------------------

    private synchronized void writeResult(String status) {
        var json = new StringBuilder("{\n");
        json.append("  \"status\": ").append(quote(status)).append(",\n");
        json.append("  \"mode\": ").append(quote(mode)).append(",\n");
        json.append("  \"module\": ").append(quote(System.getProperty("universal.visualTest.module", ""))).append(",\n");
        json.append("  \"minecraft\": ").append(quote(Platform.getInstance().getGameVersion())).append(",\n");
        json.append("  \"loader\": ").append(quote(Platform.getInstance().getLoaderType().name())).append(",\n");
        json.append("  \"loaderVersion\": ").append(quote(Platform.getInstance().getLoaderVersion())).append(",\n");
        json.append("  \"seconds\": ").append((System.currentTimeMillis() - startedAt) / 1000).append(",\n");
        json.append("  \"screens\": [").append(String.join(", ", screens.stream().map(VisualTestRunner::quote).toList())).append("],\n");
        json.append("  \"prompts\": [").append(String.join(", ", prompts.stream().map(VisualTestRunner::quote).toList())).append("],\n");
        json.append("  \"errors\": [").append(String.join(", ", errors.stream().map(VisualTestRunner::quote).toList())).append("],\n");
        json.append("  \"scenes\": [");
        for (var i = 0; i < shots.size(); i++) {
            var shot = shots.get(i);
            json.append(i == 0 ? "\n" : ",\n");
            json.append("    {\"name\": ").append(quote(shot[0]))
                    .append(", \"off\": ").append(quote("screenshots/" + shot[1]))
                    .append(", \"on\": ").append(quote("screenshots/" + shot[2])).append("}");
        }
        json.append(shots.isEmpty() ? "]" : "\n  ]").append(",\n  \"checks\": [");
        for (var i = 0; i < checks.size(); i++) {
            var check = checks.get(i);
            json.append(i == 0 ? "\n" : ",\n");
            json.append("    {\"name\": ").append(quote(check[0]))
                    .append(", \"status\": ").append(quote(check[1]))
                    .append(", \"detail\": ").append(quote(check[2])).append("}");
        }
        json.append(checks.isEmpty() ? "]\n" : "\n  ]\n").append("}\n");
        try {
            Files.createDirectories(output);
            Files.writeString(output.resolve("result.json"), json, StandardCharsets.UTF_8);
            var options = output.getParent().resolve("options.txt");
            if (Files.exists(options)) {
                Files.copy(options, output.resolve("options.txt"), java.nio.file.StandardCopyOption.REPLACE_EXISTING);
            }
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    private static String quote(String value) {
        var builder = new StringBuilder("\"");
        for (var c : value.toCharArray()) {
            switch (c) {
                case '"' -> builder.append("\\\"");
                case '\\' -> builder.append("\\\\");
                case '\n' -> builder.append("\\n");
                case '\r' -> builder.append("\\r");
                case '\t' -> builder.append("\\t");
                default -> builder.append(c < 0x20 ? String.format("\\u%04x", (int) c) : String.valueOf(c));
            }
        }
        return builder.append('"').toString();
    }

    private static void log(String message) {
        System.out.println("[VisualTest] " + message);
    }

}
