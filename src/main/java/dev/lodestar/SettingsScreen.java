package dev.lodestar;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BooleanSupplier;
import java.util.function.Supplier;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

/** Tabbed menu with a Help page. */
public class SettingsScreen extends Screen {
    private static final String[] TABS = {"General", "Storage", "Detectors", "Finder", "Help"};
    private static final int W = 400, H = 228, SIDE = 84, ROW = 20;
    private static final int PANEL = 0xF0101018, BAR = 0xFF181826, CARD = 0xFF222233, HOVER = 0xFF2E2E46;
    private static final int ACCENT = 0xFF33D6C8, TEXT = 0xFFFFFFFF, DIM = 0xFF9A9AB0;
    private static int tab; // remembered while the game is running

    /** swatch is null for rows without a color; on is null for rows without a switch. */
    private record Card(int x, int y, int w, String label, BooleanSupplier on, Supplier<String> value,
                        Runnable click, Supplier<Integer> swatch, Runnable swatchClick) {}

    private final List<Card> cards = new ArrayList<>();

    public SettingsScreen() {
        super(Component.literal("Lodestar"));
    }

    private int left() {
        return (width - W) / 2;
    }

    private int top() {
        return (height - H) / 2;
    }

    @Override
    protected void init() {
        build();
    }

    private void build() {
        cards.clear();
        Config c = Config.get();
        if (tab == 0) {
            toggle(0, "Chest ESP", () -> c.esp, () -> c.esp = !c.esp);
            toggle(1, "Tracers", () -> c.tracers, () -> c.tracers = !c.tracers);
            value(2, "Box style", () -> c.filled ? "Filled" : "Outline", () -> c.filled = !c.filled);
            value(3, "Range", () -> c.range + " chunks", () -> c.range = c.range >= 32 ? 4 : c.range + 4);
            value(4, "Freecam speed", () -> "" + c.flySpeed, () -> c.flySpeed = c.flySpeed % 5 + 1);
        } else if (tab == 1) {
            for (int i = 0; i < Config.TYPES.length; i++) {
                int n = i;
                cards.add(new Card(column(i), line(i / 2), 150, Config.TYPES[n], () -> c.show[n], null,
                        () -> c.show[n] = !c.show[n],
                        () -> Config.COLORS[Math.floorMod(c.color[n], Config.COLORS.length)],
                        () -> c.color[n] = Math.floorMod(c.color[n] + 1, Config.COLORS.length)));
            }
        } else if (tab == 2) {
            toggle(0, "White spawners", () -> c.spawner, () -> c.spawner = !c.spawner);
            toggle(1, "Villagers", () -> c.villagers, () -> c.villagers = !c.villagers);
            toggle(2, "Respawn anchors", () -> c.anchors, () -> c.anchors = !c.anchors);
            toggle(3, "Sounds and TNT", () -> c.sound, () -> c.sound = !c.sound);
            toggle(4, "Player blocks", () -> c.playerBlocks, () -> c.playerBlocks = !c.playerBlocks);
        } else if (tab == 3) {
            toggle(0, "Base finder", () -> c.finder, () -> c.finder = !c.finder);
            value(1, "Minimum score", () -> "" + c.minScore, () -> c.minScore = c.minScore >= 100 ? 10 : c.minScore + 10);
            toggle(2, "Count shulkers high", () -> c.shulkerAlerts, () -> c.shulkerAlerts = !c.shulkerAlerts);
            toggle(3, "Save log file", () -> c.logging, () -> c.logging = !c.logging);
            toggle(4, "Base list", () -> c.baseList, () -> c.baseList = !c.baseList);
            toggle(5, "Search map", () -> c.map, () -> c.map = !c.map);
            value(6, "Found bases", () -> "Clear", BaseScorer::clearBases);
        }
    }

    private int column(int i) {
        return left() + SIDE + 8 + (i % 2) * 154;
    }

    private int line(int row) {
        return top() + 34 + row * (ROW + 4);
    }

    private void toggle(int row, String label, BooleanSupplier on, Runnable click) {
        cards.add(new Card(left() + SIDE + 8, line(row), 304, label, on, null, click, null, null));
    }

    private void value(int row, String label, Supplier<String> value, Runnable click) {
        cards.add(new Card(left() + SIDE + 8, line(row), 304, label, null, value, click, null, null));
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        super.render(g, mouseX, mouseY, partialTick);
        int x = left(), y = top();
        g.fill(x, y, x + W, y + H, PANEL);
        g.fill(x, y, x + W, y + 26, BAR);
        g.fill(x, y + 26, x + W, y + 28, ACCENT);
        g.drawString(font, "LODESTAR", x + 10, y + 9, ACCENT);
        g.drawString(font, TABS[tab], x + SIDE + 8, y + 9, TEXT);
        g.fill(x, y + 28, x + SIDE, y + H, BAR);

        for (int i = 0; i < TABS.length; i++) {
            int ty = y + 34 + i * 24;
            boolean selected = i == tab;
            if (selected || inside(mouseX, mouseY, x + 4, ty, SIDE - 8, ROW)) {
                g.fill(x + 4, ty, x + SIDE - 4, ty + ROW, selected ? CARD : HOVER);
            }
            if (selected) g.fill(x + 4, ty, x + 6, ty + ROW, ACCENT);
            g.drawString(font, TABS[i], x + 12, ty + 6, selected ? TEXT : DIM);
        }

        if (TABS[tab].equals("Help")) {
            drawHelp(g, x + SIDE + 8, y + 34);
            return;
        }
        for (Card card : cards) {
            boolean hover = inside(mouseX, mouseY, card.x(), card.y(), card.w(), ROW);
            g.fill(card.x(), card.y(), card.x() + card.w(), card.y() + ROW, hover ? HOVER : CARD);
            g.drawString(font, card.label(), card.x() + 6, card.y() + 6, TEXT);
            int end = card.x() + card.w() - 6;
            if (card.on() != null) {
                boolean on = card.on().getAsBoolean();
                g.fill(end - 20, card.y() + 5, end, card.y() + 15, on ? ACCENT : 0xFF44445A);
                int knob = on ? end - 9 : end - 19;
                g.fill(knob, card.y() + 6, knob + 8, card.y() + 14, TEXT);
                end -= 26;
            }
            if (card.swatch() != null) {
                g.fill(end - 11, card.y() + 4, end + 1, card.y() + 16, TEXT);
                g.fill(end - 10, card.y() + 5, end, card.y() + 15, card.swatch().get());
            }
            if (card.value() != null) {
                String text = card.value().get();
                g.drawString(font, text, end - font.width(text), card.y() + 6, ACCENT);
            }
        }
        if (tab == 1) g.drawString(font, "Click a color square to change it", x + SIDE + 8, y + H - 16, DIM);
    }

    private void drawHelp(GuiGraphics g, int x, int y) {
        g.drawString(font, "Keys", x, y, ACCENT);
        int i = 0;
        for (KeyMapping key : Lodestar.KEYS) {
            int kx = x + (i % 2) * 154;
            int ky = y + 12 + (i / 2) * 11;
            String name = key.getTranslatedKeyMessage().getString();
            g.drawString(font, name, kx, ky, TEXT);
            g.drawString(font, Component.translatable(key.getName()).getString().replace("Toggle ", ""),
                    kx + Math.max(font.width(name) + 5, 14), ky, DIM);
            i++;
        }
        int ty = y + 12 + ((i + 1) / 2) * 11 + 6;
        g.drawString(font, "Finding a base", x, ty, ACCENT);
        String[] tips = {
            "1. Turn on Base finder, Search map and Chest ESP.",
            "2. Travel through areas the map has not marked.",
            "3. Check the highest scores in the top left list.",
            "4. Use Freecam to look before you dig.",
            "Only things the server sends you can be shown."
        };
        for (String tip : tips) {
            g.drawString(font, tip, x, ty += 11, TEXT);
        }
    }

    private static boolean inside(double mx, double my, int x, int y, int w, int h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        double mx = event.x(), my = event.y();
        for (int i = 0; i < TABS.length; i++) {
            if (inside(mx, my, left() + 4, top() + 34 + i * 24, SIDE - 8, ROW)) {
                tab = i;
                build();
                return true;
            }
        }
        for (Card card : cards) {
            if (!inside(mx, my, card.x(), card.y(), card.w(), ROW)) continue;
            // the color square sits just left of the switch
            int end = card.x() + card.w() - 32;
            if (card.swatch() != null && mx >= end - 12 && mx <= end + 2) card.swatchClick().run();
            else card.click().run();
            return true;
        }
        return super.mouseClicked(event, doubleClick);
    }

    @Override
    public void removed() {
        Config.get().save();
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
