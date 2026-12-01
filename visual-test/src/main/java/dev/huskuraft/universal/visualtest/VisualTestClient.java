package dev.huskuraft.universal.visualtest;

import com.google.auto.service.AutoService;

import dev.huskuraft.universal.api.events.impl.ClientEventRegistry;
import dev.huskuraft.universal.api.gui.Screen;
import dev.huskuraft.universal.api.platform.Client;
import dev.huskuraft.universal.api.platform.ClientEntrance;
import dev.huskuraft.universal.api.platform.ClientManager;
import dev.huskuraft.universal.api.platform.PlatformLoader;
import dev.huskuraft.universal.api.renderer.Shaders;

/**
 * The client entrance of the visual test harness. It does nothing unless the
 * {@code universal.visualTest} system property names a mode, which the {@code runVisualTest} run
 * configuration sets.
 */
@AutoService(ClientEntrance.class)
public final class VisualTestClient implements ClientEntrance, ClientManager {

    private final ClientEventRegistry eventRegistry = PlatformLoader.getSingleton(ClientEventRegistry.class);
    private Client client;

    public VisualTestClient() {
        eventRegistry.getClientStartEvent().register(this::setRunningClient);
        // The API's shaders only get their platform reference once a mod registers them, as
        // effortless does; render layers built on them fail without it.
        eventRegistry.getRegisterShaderEvent().register(sink -> {
            for (var shader : Shaders.values()) {
                shader.register(sink);
            }
        });
        var mode = System.getProperty("universal.visualTest");
        if (mode != null) {
            new VisualTestRunner(this, mode).register();
        }
    }

    @Override
    public String getId() {
        return VisualTest.ID;
    }

    @Override
    public ClientEventRegistry getEventRegistry() {
        return eventRegistry;
    }

    @Override
    public ClientManager getClientManager() {
        return this;
    }

    @Override
    public dev.huskuraft.universal.api.networking.NetworkChannel<?> getChannel() {
        return null;
    }

    @Override
    public Client getRunningClient() {
        return client;
    }

    @Override
    public void setRunningClient(Client client) {
        this.client = client;
    }

    @Override
    public void pushScreen(Screen screen) {
        client.setPanel(screen);
    }

    @Override
    public void popScreen(Screen screen) {
        if (client.getPanel() == screen) {
            client.setPanel(null);
        }
    }

}
