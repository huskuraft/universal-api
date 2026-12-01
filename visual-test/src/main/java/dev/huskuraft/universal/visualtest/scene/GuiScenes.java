package dev.huskuraft.universal.visualtest.scene;

import java.util.List;

import dev.huskuraft.universal.api.core.Items;
import dev.huskuraft.universal.api.gui.AbstractPanelScreen;
import dev.huskuraft.universal.api.gui.AbstractScreen;
import dev.huskuraft.universal.api.gui.Screen;
import dev.huskuraft.universal.api.gui.button.Button;
import dev.huskuraft.universal.api.gui.button.Checkbox;
import dev.huskuraft.universal.api.gui.input.EditBox;
import dev.huskuraft.universal.api.gui.text.TextWidget;
import dev.huskuraft.universal.api.platform.Entrance;
import dev.huskuraft.universal.api.renderer.Renderer;
import dev.huskuraft.universal.api.text.Text;

/**
 * The GUI scenes. Screens paint an opaque background over the whole window and pass a fixed,
 * off-screen mouse position down, so neither the world behind them nor the real cursor reaches
 * the picture.
 */
public final class GuiScenes {

    public static final int BACKGROUND = 0xFF20242A;
    private static final int NO_MOUSE = -10000;

    private GuiScenes() {
    }

    public static List<GuiScene> all() {
        return List.of(new Widgets(), new Panel());
    }

    /** Text, rectangles, items, a tooltip and the stock widgets, straight on a screen. */
    static final class Widgets implements GuiScene {

        @Override
        public String name() {
            return "gui_widgets";
        }

        @Override
        public Screen createScreen(Entrance entrance, boolean content) {
            return new WidgetsScreen(entrance, content);
        }
    }

    /** The panel screen: its background sprite, title and widgets inside it. */
    static final class Panel implements GuiScene {

        @Override
        public String name() {
            return "gui_panel";
        }

        @Override
        public Screen createScreen(Entrance entrance, boolean content) {
            return new PanelScreen(entrance, content);
        }
    }

    private static final class WidgetsScreen extends AbstractScreen {

        private final boolean content;

        WidgetsScreen(Entrance entrance, boolean content) {
            super(entrance, Text.text("Visual Test"));
            this.content = content;
        }

        @Override
        public void onCreate() {
            if (!content) {
                return;
            }
            addWidget(new TextWidget(getEntrance(), 20, 16, Text.text("Universal API visual test")));
            addWidget(new Button(getEntrance(), 20, 32, 120, 20, Text.text("Button")));
            var inactive = addWidget(new Button(getEntrance(), 150, 32, 120, 20, Text.text("Inactive")));
            inactive.setActive(false);
            var editBox = addWidget(new EditBox(getEntrance(), 20, 60, 250, 20, Text.empty()));
            editBox.setValue("Edit box with a selection");
            editBox.moveCursorTo(5);
            editBox.setHighlightPos(14);
            addWidget(new Checkbox(getEntrance(), 20, 88, "Checked", true));
            addWidget(new Checkbox(getEntrance(), 150, 88, "Unchecked", false));
        }

        @Override
        public void render(Renderer renderer, int mouseX, int mouseY, float deltaTick) {
            // Under the screen's own translucent background (renderWidgetBackground), so what
            // shows through it never depends on the world behind.
            renderer.renderRect(0, 0, getScreenWidth(), getScreenHeight(), BACKGROUND);
            super.render(renderer, NO_MOUSE, NO_MOUSE, deltaTick);
        }

        /** Content goes after the background, where a real screen draws it. */
        @Override
        public void renderWidget(Renderer renderer, int mouseX, int mouseY, float deltaTick) {
            if (content) {
                renderer.renderRect(290, 16, 390, 66, 0xFF3366CC);
                renderer.renderRect(320, 36, 410, 86, 0x80FFCC00);
                renderer.renderGradientRect(290, 96, 410, 126, 0xFFCC3366, 0xFF33CC99);
                renderer.renderBorder(290, 136, 120, 24, 0xFFFFFFFF);
                renderer.renderText(getTypeface(), Text.text("Shadow"), 296, 144, 0xFFFFFFFF, true);
                renderer.renderText(getTypeface(), Text.text("Plain"), 350, 144, 0xFFFFFF55, false);
                renderer.renderItem(Items.STONE.item().getDefaultStack(), 20, 120);
                renderer.renderItem(Items.GLASS.item().getDefaultStack(), 40, 120);
                renderer.renderItem(Items.GRASS_BLOCK.item().getDefaultStack(), 60, 120);
                renderer.renderItem(Items.TORCH.item().getDefaultStack(), 80, 120);
                renderer.renderItem(Items.CHEST.item().getDefaultStack(), 100, 120);
            }
            super.renderWidget(renderer, mouseX, mouseY, deltaTick);
            if (content) {
                renderer.renderTooltip(getTypeface(), List.of(Text.text("Tooltip"), Text.text("Second line")), 20, 160);
            }
        }
    }

    private static final class PanelScreen extends AbstractPanelScreen {

        private final boolean content;

        PanelScreen(Entrance entrance, boolean content) {
            super(entrance, Text.text("Panel"), 220, 140);
            this.content = content;
        }

        @Override
        public void onCreate() {
            if (!content) {
                return;
            }
            addWidget(new TextWidget(getEntrance(), getLeft() + 10, getTop() + 10, Text.text("Panel title")));
            addWidget(new Button(getEntrance(), getLeft() + 10, getTop() + 30, 200, 20, Text.text("Panel button")));
            var editBox = addWidget(new EditBox(getEntrance(), getLeft() + 10, getTop() + 58, 200, 20, Text.empty()));
            editBox.setValue("Inside the panel");
        }

        @Override
        public void render(Renderer renderer, int mouseX, int mouseY, float deltaTick) {
            renderer.renderRect(0, 0, getScreenWidth(), getScreenHeight(), BACKGROUND);
            if (content) {
                super.render(renderer, NO_MOUSE, NO_MOUSE, deltaTick);
            }
        }
    }

}
