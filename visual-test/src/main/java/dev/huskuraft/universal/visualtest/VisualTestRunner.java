package dev.huskuraft.universal.visualtest;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Deque;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.TimeUnit;
import java.util.function.BooleanSupplier;

import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;

import dev.huskuraft.universal.api.events.lifecycle.ClientTick;
import dev.huskuraft.universal.api.platform.Client;
import dev.huskuraft.universal.api.platform.Platform;
import dev.huskuraft.universal.api.platform.Server;
import dev.huskuraft.universal.api.renderer.Renderer;
import dev.huskuraft.universal.visualtest.check.CheckResult;
import dev.huskuraft.universal.visualtest.check.ItemDataCheck;
import dev.huskuraft.universal.visualtest.hooks.VisualTestHooks;
import dev.huskuraft.universal.visualtest.scene.Draw;
import dev.huskuraft.universal.visualtest.scene.GuiScene;
import dev.huskuraft.universal.visualtest.scene.GuiScenes;
import dev.huskuraft.universal.visualtest.scene.Scene;
import dev.huskuraft.universal.visualtest.scene.WorldScene;
import dev.huskuraft.universal.visualtest.scene.WorldScenes;

// drives a run from client ticks; bootstrap mode recreates the template world, see AGENTS.md
final class VisualTestRunner {

    static final String WORLD = "visual-test";

    private static final int TITLE_TIMEOUT = 20 * 180;
    private static final int WORLD_TIMEOUT = 20 * 120;
    private static final int WORLD_SETTLE = 20 * 5;
    private static final int RESULT_TIMEOUT = 200;
    private static final long WATCHDOG_MINUTES = 10;

    private final VisualTestClient entrance;
    private final String mode;
    private final Path output;
    private final long startedAt = System.currentTimeMillis();

    private final Deque<Step> steps = new ArrayDeque<>();
    private final Set<String> screens = new LinkedHashSet<>();
    private final List<String> prompts = new ArrayList<>();
    private final List<String> errors = new ArrayList<>();
    private final List<Shot> shots = new ArrayList<>();
    private final List<CheckResult> checks = new ArrayList<>();

    private Scene scene;
    private boolean sceneContent;
    private boolean joined;
    private volatile int worldRenders;
    private volatile boolean finished;

    VisualTestRunner(VisualTestClient entrance, String mode) {
        this.entrance = entrance;
        this.mode = mode;
        this.output = Platform.getInstance().getGameDir().resolve("visual-test");
    }

    void register() {
        try {
            // Screenshot.grab only makes the last directory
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
        startWatchdog();
    }

    private void shoot() {
        run(() -> VisualTestHooks.openWorld(WORLD, () -> errors.add("opening " + WORLD + " was cancelled")));
        waitUntil("the template world", this::inWorld, WORLD_TIMEOUT);
        run(() -> VisualTestHooks.setHudHidden(true));
        // 26.1+ keeps player data per UUID, and a dev run gets a new one each launch
        runCommands(placeCommands());
        waitTicks(WORLD_SETTLE);
        for (var scene : WorldScenes.all()) {
            shootScene(scene);
        }
        for (var scene : GuiScenes.all()) {
            shootScene(scene);
        }
        // after every shot: the check places blocks, which no scene must see
        runCommands(ItemDataCheck.GIVE_COMMANDS);
        steps.add(new ItemDataCheckStep());
    }

    private void bootstrap() {
        run(() -> VisualTestHooks.createWorld(WORLD));
        waitUntil("the new world", this::inWorld, WORLD_TIMEOUT);
        waitTicks(WORLD_SETTLE);
        runCommands(List.of(
                "gamerule doDaylightCycle false",
                "gamerule doWeatherCycle false",
                "gamerule doMobSpawning false"));
        runCommands(placeCommands());
        waitTicks(40);
    }

    // spectator (no gravity, no hand) at WorldScene.CAMERA, looking north, at noon, clear weather
    private static List<String> placeCommands() {
        var camera = WorldScene.CAMERA;
        return List.of(
                "gamemode spectator @a",
                "tp @a " + camera[0] + " " + camera[1] + " " + camera[2] + " 180 0",
                "time set 6000",
                "weather clear 1000000");
    }

    private void shootScene(Scene scene) {
        var off = scene.name() + "_off.png";
        var on = scene.name() + "_on.png";
        if (scene instanceof WorldScene worldScene) {
            runCommands(worldScene.setupCommands());
        }
        run(() -> show(scene, false));
        waitTicks(scene.settleTicks());
        steps.add(new ScreenshotStep(off));
        run(() -> show(scene, true));
        waitTicks(scene.settleTicks());
        steps.add(new ScreenshotStep(on));
        run(() -> show(null, false));
        if (scene instanceof WorldScene worldScene) {
            runCommands(worldScene.cleanupCommands());
        }
        run(() -> shots.add(new Shot(scene.name(), off, on)));
    }

    private void show(Scene next, boolean content) {
        var client = getClient();
        if (scene instanceof GuiScene) {
            client.setPanel(null);
        }
        scene = next;
        sceneContent = content;
        worldRenders = 0;
        if (next instanceof GuiScene guiScene) {
            client.setPanel(guiScene.createScreen(entrance, content));
        }
    }

    private boolean inWorld() {
        // 26.1+ asks to back up any older world; recorded, since it is a real difference
        var prompt = VisualTestHooks.screenName();
        if (VisualTestHooks.answerPrompt()) {
            prompts.add(prompt);
            log("answered " + prompt);
        }
        var client = getClient();
        joined = client != null && client.getWorld() != null && client.getPlayer() != null && VisualTestHooks.screenName() == null;
        return joined;
    }

    private Client getClient() {
        return entrance.getRunningClient();
    }

    private void onRenderWorld(Renderer renderer, float deltaTick) {
        worldRenders++;
        if (scene instanceof WorldScene worldScene) {
            Draw.backdrop(renderer);
            if (sceneContent) {
                worldScene.render(renderer, getClient().getWorld());
            }
        }
    }

    private void onClientTick(Client client, ClientTick.Phase phase) {
        if (phase != ClientTick.Phase.END || finished) {
            return;
        }
        if (joined) {
            // a grabbed mouse turns the camera whenever it moves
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
            throwable.printStackTrace();
            errors.add(throwable.toString());
            finish("error");
        }
    }

    private void finish(String status) {
        finished = true;
        writeResult(status);
        log(status + " in " + getSeconds() + "s");
        VisualTestHooks.quit();
    }

    private void startWatchdog() {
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

    private void run(Runnable action) {
        steps.add(() -> {
            action.run();
            return true;
        });
    }

    private void runCommands(List<String> commands) {
        for (var command : commands) {
            run(() -> VisualTestHooks.runCommand(command));
            waitTicks(2);
        }
    }

    private void waitTicks(int ticks) {
        steps.add(new WaitTicksStep(ticks));
    }

    private void waitUntil(String what, BooleanSupplier condition, int timeout) {
        steps.add(new WaitUntilStep(what, condition, timeout));
    }

    private long getSeconds() {
        return (System.currentTimeMillis() - startedAt) / 1000;
    }

    private synchronized void writeResult(String status) {
        var json = new JsonObject();
        json.addProperty("status", status);
        json.addProperty("mode", mode);
        json.addProperty("module", System.getProperty("universal.visualTest.module", ""));
        json.addProperty("minecraft", Platform.getInstance().getGameVersion());
        json.addProperty("loader", Platform.getInstance().getLoaderType().name());
        json.addProperty("loaderVersion", Platform.getInstance().getLoaderVersion());
        json.addProperty("seconds", getSeconds());
        json.add("screens", toJsonArray(screens));
        json.add("prompts", toJsonArray(prompts));
        json.add("errors", toJsonArray(errors));

        var scenes = new JsonArray();
        for (var shot : shots) {
            var scene = new JsonObject();
            scene.addProperty("name", shot.name());
            scene.addProperty("off", "screenshots/" + shot.off());
            scene.addProperty("on", "screenshots/" + shot.on());
            scenes.add(scene);
        }
        json.add("scenes", scenes);

        var results = new JsonArray();
        for (var check : checks) {
            var result = new JsonObject();
            result.addProperty("name", check.name());
            result.addProperty("status", check.status());
            result.addProperty("detail", check.detail());
            results.add(result);
        }
        json.add("checks", results);

        try {
            Files.createDirectories(output);
            Files.writeString(output.resolve("result.json"), new GsonBuilder().setPrettyPrinting().create().toJson(json));
            var options = output.getParent().resolve("options.txt");
            if (Files.exists(options)) {
                Files.copy(options, output.resolve("options.txt"), StandardCopyOption.REPLACE_EXISTING);
            }
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    private static JsonArray toJsonArray(Collection<String> values) {
        var array = new JsonArray();
        for (var value : values) {
            array.add(value);
        }
        return array;
    }

    private static void log(String message) {
        System.out.println("[VisualTest] " + message);
    }

    private interface Step {
        boolean tick();
    }

    private record Shot(String name, String off, String on) {
    }

    private static final class WaitTicksStep implements Step {

        private int remaining;

        WaitTicksStep(int ticks) {
            this.remaining = ticks;
        }

        @Override
        public boolean tick() {
            return --remaining <= 0;
        }
    }

    private static final class WaitUntilStep implements Step {

        private final String what;
        private final BooleanSupplier condition;
        private final int timeout;
        private int waited;

        WaitUntilStep(String what, BooleanSupplier condition, int timeout) {
            this.what = what;
            this.condition = condition;
            this.timeout = timeout;
        }

        @Override
        public boolean tick() {
            if (condition.getAsBoolean()) {
                return true;
            }
            if (++waited > timeout) {
                throw new IllegalStateException("timed out waiting for " + what + " (screen: " + VisualTestHooks.screenName() + ")");
            }
            return false;
        }
    }

    private final class ScreenshotStep implements Step {

        private final String fileName;
        private boolean requested;
        private volatile String message;
        private int waited;

        ScreenshotStep(String fileName) {
            this.fileName = fileName;
        }

        @Override
        public boolean tick() {
            if (!requested) {
                requested = true;
                VisualTestHooks.screenshot(output.toFile(), fileName, text -> message = text);
                return false;
            }
            if (message != null && Files.exists(output.resolve("screenshots").resolve(fileName))) {
                log("shot " + fileName + " after " + worldRenders + " world render events");
                return true;
            }
            if (++waited > RESULT_TIMEOUT) {
                throw new IllegalStateException("screenshot " + fileName + " was not written (" + message + ")");
            }
            return false;
        }
    }

    private final class ItemDataCheckStep implements Step {

        private boolean requested;
        private volatile List<CheckResult> results;
        private int waited;

        @Override
        public boolean tick() {
            if (!requested) {
                requested = true;
                var server = VisualTestHooks.server();
                if (server == null) {
                    results = List.of(CheckResult.fail("item_data", "no singleplayer server"));
                } else {
                    server.execute(() -> results = runOnServer(server));
                }
                return false;
            }
            if (results != null) {
                for (var result : results) {
                    checks.add(result);
                    log("check " + result.name() + " " + result.status() + ": " + result.detail());
                }
                return true;
            }
            if (++waited > RESULT_TIMEOUT) {
                throw new IllegalStateException("the item data check did not finish on the server");
            }
            return false;
        }
    }

    private static List<CheckResult> runOnServer(Server server) {
        try {
            return ItemDataCheck.run(server);
        } catch (Throwable throwable) {
            throwable.printStackTrace();
            return List.of(CheckResult.fail("item_data", throwable.toString()));
        }
    }

}
