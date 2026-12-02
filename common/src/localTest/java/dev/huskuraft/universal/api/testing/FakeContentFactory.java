package dev.huskuraft.universal.api.testing;

import java.util.Optional;

import com.google.auto.service.AutoService;

import dev.huskuraft.universal.api.core.Item;
import dev.huskuraft.universal.api.core.ItemStack;
import dev.huskuraft.universal.api.core.ResourceLocation;
import dev.huskuraft.universal.api.core.StatType;
import dev.huskuraft.universal.api.core.StatTypes;
import dev.huskuraft.universal.api.core.fluid.Fluid;
import dev.huskuraft.universal.api.core.fluid.Fluids;
import dev.huskuraft.universal.api.platform.ContentFactory;
import dev.huskuraft.universal.api.platform.OperatingSystem;
import dev.huskuraft.universal.api.platform.PlatformReference;
import dev.huskuraft.universal.api.sound.Sound;
import dev.huskuraft.universal.api.sound.Sounds;
import dev.huskuraft.universal.api.tag.InputStreamTagReader;
import dev.huskuraft.universal.api.tag.OutputStreamTagWriter;
import dev.huskuraft.universal.api.text.Text;

/**
 * The tests' {@link ContentFactory}: text only. Its package carries no loader marker, so
 * {@code PlatformLoader} accepts it like a vanilla implementation.
 */
@AutoService(ContentFactory.class)
public final class FakeContentFactory implements ContentFactory {

    @Override
    public Text newText() {
        return new FakeText("");
    }

    @Override
    public Text newText(String text) {
        return new FakeText(text);
    }

    @Override
    public Text newTranslatableText(String text) {
        return new FakeText(text);
    }

    @Override
    public Text newTranslatableText(String text, Object... args) {
        return new FakeText(text);
    }

    @Override
    public ResourceLocation newResourceLocation(String namespace, String path) {
        throw unsupported();
    }

    @Override
    public Optional<Item> newOptionalItem(ResourceLocation location) {
        throw unsupported();
    }

    @Override
    public ItemStack newItemStack() {
        throw unsupported();
    }

    @Override
    public ItemStack newItemStack(Item item, int count) {
        throw unsupported();
    }

    @Override
    public InputStreamTagReader getInputStreamTagReader() {
        throw unsupported();
    }

    @Override
    public OutputStreamTagWriter getOutputStreamTagWriter() {
        throw unsupported();
    }

    @Override
    public OperatingSystem getOperatingSystem() {
        throw unsupported();
    }

    @Override
    public Sound getSound(Sounds sounds) {
        throw unsupported();
    }

    @Override
    public Fluid getFluid(Fluids fluids) {
        throw unsupported();
    }

    @Override
    public <T extends PlatformReference> StatType<T> getStatType(StatTypes statTypes) {
        throw unsupported();
    }

    private static UnsupportedOperationException unsupported() {
        return new UnsupportedOperationException("not available in unit tests");
    }

}
