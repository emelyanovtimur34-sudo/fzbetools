package com.fzbetools.client.screen;

import com.fzbetools.util.AmmoConfigManager;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.util.List;

/**
 * Ammunition settings panel styled to match ComparisonScreen.
 * Uses the same charcoal palette, restrained blue accent and compact controls.
 */
public final class AmmoConfigScreen extends Screen {
    // Shared visual palette from ComparisonScreen.
    private static final int C_PANEL   = 0xF01B1B1F;
    private static final int C_BAR     = 0xFF26262C;
    private static final int C_HEAD    = 0xFF2E2E36;
    private static final int C_SECTION = 0xFF33333D;
    private static final int C_ROW     = 0xFF212127;
    private static final int C_LINE    = 0xFF3C3C46;
    private static final int C_BORDER  = 0xFF50505C;
    private static final int C_TEXT    = 0xFFECECF2;
    private static final int C_DIM     = 0xFF8A8A96;
    private static final int C_MARK    = 0xFF6BE07A;
    private static final int C_ACCENT  = 0xFF6C8CD5;
    private static final int C_HOVER   = 0xFF3A3A52;

    private static final int PANEL_WIDTH = 390;
    private static final int PANEL_HEIGHT = 184;

    private final Screen parent;
    private int panelX, panelY;
    private int cardX, cardY, cardW, cardH;
    private int switchX, switchY;
    private int closeX, closeY, closeW;

    public AmmoConfigScreen(Screen parent) {
        super(Component.translatable("gui.fzbetools.ammo_config.title"));
        this.parent = parent;
    }

    @Override
    public void renderBackground(GuiGraphics graphics) {
        // The screen draws its own dim layer in render().
    }

    @Override
    protected void init() {
        super.init();
        int pw = Math.min(PANEL_WIDTH, Math.max(280, width - 20));
        int ph = Math.min(PANEL_HEIGHT, Math.max(160, height - 20));
        panelX = (width - pw) / 2;
        panelY = (height - ph) / 2;

        cardX = panelX + 10;
        cardY = panelY + 91;
        cardW = pw - 20;
        cardH = 54;

        switchX = cardX + cardW - 39;
        switchY = cardY + 20;

        closeW = 76;
        closeX = panelX + pw - closeW - 10;
        closeY = panelY + ph - 27;
    }

    private int panelWidth() {
        return Math.min(PANEL_WIDTH, Math.max(280, width - 20));
    }

    private int panelHeight() {
        return Math.min(PANEL_HEIGHT, Math.max(160, height - 20));
    }

    private void border(GuiGraphics g, int x, int y, int w, int h, int color) {
        g.fill(x, y, x + w, y + 1, color);
        g.fill(x, y + h - 1, x + w, y + h, color);
        g.fill(x, y, x + 1, y + h, color);
        g.fill(x + w - 1, y, x + w, y + h, color);
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        g.fill(0, 0, width, height, 0xA9000000);

        int pw = panelWidth();
        int ph = panelHeight();

        // Main frame and top bar follow the weapon comparison palette.
        g.fill(panelX - 3, panelY - 3, panelX + pw + 3, panelY + ph + 3, 0x50000000);
        g.fill(panelX, panelY, panelX + pw, panelY + ph, C_PANEL);
        border(g, panelX, panelY, pw, ph, C_BORDER);
        g.fill(panelX + 1, panelY + 1, panelX + pw - 1, panelY + 27, C_BAR);
        g.fill(panelX + 1, panelY + 27, panelX + pw - 1, panelY + 28, C_LINE);

        // Header: title first, secondary line below, no decorative oversized accents.
        g.drawString(font, title.copy().withStyle(s -> s.withBold(true)),
                panelX + 12, panelY + 8, C_TEXT, false);
        g.drawString(font, Component.translatable("gui.fzbetools.ammo_config.subtitle"),
                panelX + 12, panelY + 18, C_DIM, false);

        // Section heading uses the same section strip and blue label as comparison groups.
        g.fill(panelX + 8, panelY + 35, panelX + pw - 8, panelY + 55, C_SECTION);
        g.drawString(font,
                Component.translatable("gui.fzbetools.ammo_config.section_recognition")
                        .copy().withStyle(s -> s.withBold(true)),
                panelX + 14, panelY + 41, C_ACCENT, false);

        boolean rowHovered = mouseX >= cardX && mouseX <= cardX + cardW
                && mouseY >= cardY && mouseY <= cardY + cardH;
        g.fill(cardX, cardY, cardX + cardW, cardY + cardH, rowHovered ? C_HOVER : C_ROW);
        g.fill(cardX, cardY, cardX + cardW, cardY + 1, C_LINE);
        g.fill(cardX, cardY + cardH - 1, cardX + cardW, cardY + cardH, C_LINE);

        // Reserve a fixed right-hand control column so copy can never collide with the switch.
        int textX = cardX + 10;
        int textMaxWidth = Math.max(90, switchX - textX - 12);
        g.drawString(font, Component.translatable("gui.fzbetools.ammo_config.auto_numeric"),
                textX, cardY + 10, C_TEXT, false);

        List<net.minecraft.util.FormattedCharSequence> lines = font.split(
                Component.translatable("gui.fzbetools.ammo_config.auto_numeric.desc"), textMaxWidth);
        int descY = cardY + 27;
        for (int i = 0; i < Math.min(2, lines.size()); i++) {
            g.drawString(font, lines.get(i), textX, descY + i * 9, C_DIM, false);
        }

        // Compact switch, visually secondary to the setting label.
        boolean enabled = AmmoConfigManager.isAutoNumericCalibers();
        int sw = 28, sh = 14;
        int track = enabled ? C_ACCENT : C_BORDER;
        g.fill(switchX, switchY, switchX + sw, switchY + sh, track);
        g.fill(switchX + 1, switchY + 1, switchX + sw - 1, switchY + sh - 1,
                enabled ? C_ACCENT : C_SECTION);
        int knobX = enabled ? switchX + sw - 12 : switchX + 2;
        g.fill(knobX, switchY + 2, knobX + 10, switchY + 12, C_TEXT);

        // Footer divider and quiet hint; action button uses the same neutral palette as the UI.
        int footerY = panelY + ph - 37;
        g.fill(panelX + 8, footerY, panelX + pw - 8, footerY + 1, C_LINE);
        g.enableScissor(panelX + 8, panelY + ph - 25, closeX - 8, panelY + ph - 8);
        g.drawString(font, Component.translatable("gui.fzbetools.ammo_config.hint"),
                panelX + 12, panelY + ph - 20, C_DIM, false);
        g.disableScissor();

        boolean closeHovered = mouseX >= closeX && mouseX <= closeX + closeW
                && mouseY >= closeY && mouseY <= closeY + 18;
        g.fill(closeX, closeY, closeX + closeW, closeY + 18,
                closeHovered ? C_HOVER : C_HEAD);
        border(g, closeX, closeY, closeW, 18, closeHovered ? C_ACCENT : C_BORDER);
        g.drawCenteredString(font, Component.translatable("gui.fzbetools.ammo_config.done"),
                closeX + closeW / 2, closeY + 5, C_TEXT);

        super.render(g, mouseX, mouseY, partialTick);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0) {
            if (mouseX >= cardX && mouseX <= cardX + cardW
                    && mouseY >= cardY && mouseY <= cardY + cardH) {
                AmmoConfigManager.setAutoNumericCalibers(!AmmoConfigManager.isAutoNumericCalibers());
                return true;
            }
            if (mouseX >= closeX && mouseX <= closeX + closeW
                    && mouseY >= closeY && mouseY <= closeY + 18) {
                onClose();
                return true;
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public void onClose() {
        if (minecraft != null) minecraft.setScreen(parent);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
