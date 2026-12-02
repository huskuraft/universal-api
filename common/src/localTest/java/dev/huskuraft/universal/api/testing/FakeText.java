package dev.huskuraft.universal.api.testing;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

import dev.huskuraft.universal.api.text.Style;
import dev.huskuraft.universal.api.text.Text;

/**
 * A {@link Text} with Minecraft's semantics where they matter: {@link #getString()} includes the
 * siblings' text, as {@code Component#getString} does.
 */
public record FakeText(String contents, Style style, List<Text> siblings) implements Text {

    public FakeText(String contents) {
        this(contents, Style.EMPTY, List.of());
    }

    @Override
    public Object refs() {
        return this;
    }

    @Override
    public Style getStyle() {
        return style;
    }

    @Override
    public Text withStyle(Style style) {
        return new FakeText(contents, style, siblings);
    }

    @Override
    public String getString() {
        var builder = new StringBuilder(contents);
        siblings.forEach(sibling -> builder.append(sibling.getString()));
        return builder.toString();
    }

    @Override
    public Collection<Text> getSiblings() {
        return siblings;
    }

    @Override
    public Text withSiblings(Collection<Text> siblings) {
        return new FakeText(contents, style, List.copyOf(siblings));
    }

    @Override
    public Text copy() {
        return new FakeText(contents, style, new ArrayList<>(siblings));
    }

    @Override
    public void decompose(Sink sink) {
        sink.accept(0, contents, style);
        siblings.forEach(sibling -> sibling.decompose(sink));
    }

}
