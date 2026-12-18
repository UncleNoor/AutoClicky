package com.breelock.autoclicky.pages;

import com.breelock.autoclicky.AutoClicky;
import com.breelock.autoclicky.ModConfig;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Checkbox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.function.IntConsumer;

public class AutoClickyScreen extends Screen {
    private static final int PANEL_WIDTH = 278;
    private static final int PANEL_HEIGHT = 370;
    private static final int PANEL_MARGIN = 8;
    private static final int CONTENT_MARGIN = 12;
    private static final int PANEL_COLOR = 0xF00A1321;
    private static final int BORDER_COLOR = 0xFF24445A;
    private static final int ACCENT_COLOR = 0xFF55F0D0;
    private static final int SECONDARY_COLOR = 0xFFB56DFF;
    private static final int TEXT_COLOR = 0xFFF1F5F9;
    private static final int MUTED_COLOR = 0xFF9BAABD;

    private final List<PositionedWidget> drawerWidgets = new ArrayList<>();
    private float slideProgress;

    public AutoClickyScreen() {
        super(Component.literal("AutoClicky"));
    }

    @Override
    protected void init() {
        drawerWidgets.clear();

        int x = CONTENT_MARGIN;
        int width = PANEL_WIDTH - CONTENT_MARGIN * 2;
        int buttonGap = 6;
        int halfWidth = (width - buttonGap) / 2;
        boolean isNewPvp = ModConfig.selectedPvp == ModConfig.PvP.New;

        addButton(Button.builder(
                Component.translatable(isNewPvp ? "gui.autoclicky.newCombatTitle" : "gui.autoclicky.oldCombatTitle"),
                button -> {
                    ModConfig.save();
                    ModConfig.selectedPvp = isNewPvp ? ModConfig.PvP.Old : ModConfig.PvP.New;
                    minecraft.gui.setScreen(new AutoClickyScreen());
                }).bounds(x, 46, width, 20).build(), x);

        Button leftButton = Button.builder(clickerMessage(true), button -> {
            AutoClicky.toggleClicker(Minecraft.getInstance(), true);
            button.setMessage(clickerMessage(true));
        }).bounds(x, 72, halfWidth, 20).build();
        addButton(leftButton, x);

        int rightX = x + halfWidth + buttonGap;
        Button rightButton = Button.builder(clickerMessage(false), button -> {
            AutoClicky.toggleClicker(Minecraft.getInstance(), false);
            button.setMessage(clickerMessage(false));
        }).bounds(rightX, 72, halfWidth, 20).build();
        addButton(rightButton, rightX);

        if (isNewPvp) {
            addDelaySlider(x, 113, width, "gui.autoclicky.left", "gui.autoclicky.minDelay", ModConfig.NewPvP.leftMinDelay, value -> ModConfig.NewPvP.leftMinDelay = value);
            addDelaySlider(x, 136, width, "gui.autoclicky.left", "gui.autoclicky.maxDelay", ModConfig.NewPvP.leftMaxDelay, value -> ModConfig.NewPvP.leftMaxDelay = value);
            addDelaySlider(x, 177, width, "gui.autoclicky.right", "gui.autoclicky.minDelay", ModConfig.NewPvP.rightMinDelay, value -> ModConfig.NewPvP.rightMinDelay = value);
            addDelaySlider(x, 200, width, "gui.autoclicky.right", "gui.autoclicky.maxDelay", ModConfig.NewPvP.rightMaxDelay, value -> ModConfig.NewPvP.rightMaxDelay = value);

            addCheckbox(x, 226, width, "gui.autoclicky.interrupt", ModConfig.NewPvP.interrupt, value -> ModConfig.NewPvP.interrupt = value);
            addCheckbox(x, 248, width, "gui.autoclicky.messages", ModConfig.NewPvP.showMessage, value -> ModConfig.NewPvP.showMessage = value);
            addCheckbox(x, 270, width, "gui.autoclicky.autoJump", ModConfig.NewPvP.autoJump, value -> ModConfig.NewPvP.autoJump = value);
            addCheckbox(x, 292, width, "gui.autoclicky.onlyEntity", ModConfig.NewPvP.onlyEntity, value -> ModConfig.NewPvP.onlyEntity = value);
        } else {
            addDelaySlider(x, 113, width, "gui.autoclicky.left", "gui.autoclicky.minDelay", ModConfig.OldPvP.leftMinDelay, value -> ModConfig.OldPvP.leftMinDelay = value);
            addDelaySlider(x, 136, width, "gui.autoclicky.left", "gui.autoclicky.maxDelay", ModConfig.OldPvP.leftMaxDelay, value -> ModConfig.OldPvP.leftMaxDelay = value);
            addDelaySlider(x, 177, width, "gui.autoclicky.right", "gui.autoclicky.minDelay", ModConfig.OldPvP.rightMinDelay, value -> ModConfig.OldPvP.rightMinDelay = value);
            addDelaySlider(x, 200, width, "gui.autoclicky.right", "gui.autoclicky.maxDelay", ModConfig.OldPvP.rightMaxDelay, value -> ModConfig.OldPvP.rightMaxDelay = value);

            addCheckbox(x, 226, width, "gui.autoclicky.interrupt", ModConfig.OldPvP.interrupt, value -> ModConfig.OldPvP.interrupt = value);
            addCheckbox(x, 248, width, "gui.autoclicky.messages", ModConfig.OldPvP.showMessage, value -> ModConfig.OldPvP.showMessage = value);
            addCheckbox(x, 270, width, "gui.autoclicky.autoJump", ModConfig.OldPvP.autoJump, value -> ModConfig.OldPvP.autoJump = value);
            addCheckbox(x, 292, width, "gui.autoclicky.onlyEntity", ModConfig.OldPvP.onlyEntity, value -> ModConfig.OldPvP.onlyEntity = value);
        }

        addCheckbox(x, 314, width, "gui.autoclicky.combatHud", ModConfig.showCombatHud, value -> ModConfig.showCombatHud = value);

        addButton(Button.builder(Component.translatable("gui.autoclicky.save"), button -> {
            ModConfig.save();
            minecraft.gui.setScreen(null);
        }).bounds(x, 340, halfWidth, 20).build(), x);

        addButton(Button.builder(Component.translatable("gui.autoclicky.cancel"), button -> minecraft.gui.setScreen(null))
                .bounds(rightX, 340, halfWidth, 20).build(), rightX);

        positionDrawerWidgets();
    }

    @Override
    public void tick() {
        super.tick();
        slideProgress = Math.min(1.0F, slideProgress + 0.14F);
        positionDrawerWidgets();
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor graphics) {
        int panelX = panelX();
        int panelY = panelY();
        graphics.fill(panelX - 2, panelY - 2, panelX + PANEL_WIDTH + 2, panelY + PANEL_HEIGHT + 2, 0xB31A2D42);
        graphics.fill(panelX - 1, panelY - 1, panelX + PANEL_WIDTH + 1, panelY + PANEL_HEIGHT + 1, BORDER_COLOR);
        graphics.fill(panelX, panelY, panelX + PANEL_WIDTH, panelY + PANEL_HEIGHT, PANEL_COLOR);
        graphics.fill(panelX, panelY, panelX + PANEL_WIDTH, panelY + 2, ACCENT_COLOR);
        graphics.fill(panelX + PANEL_WIDTH - 2, panelY + 2, panelX + PANEL_WIDTH, panelY + PANEL_HEIGHT, SECONDARY_COLOR);
        graphics.fill(panelX + 10, panelY + 39, panelX + PANEL_WIDTH - 10, panelY + 40, BORDER_COLOR);
        graphics.fill(panelX + 10, panelY + 98, panelX + PANEL_WIDTH - 10, panelY + 99, BORDER_COLOR);
        graphics.fill(panelX + 10, panelY + 162, panelX + PANEL_WIDTH - 10, panelY + 163, BORDER_COLOR);
        graphics.fill(panelX + 6, panelY + 6, panelX + 18, panelY + 8, SECONDARY_COLOR);
        graphics.fill(panelX + 6, panelY + 6, panelX + 8, panelY + 18, SECONDARY_COLOR);
        graphics.fill(panelX + PANEL_WIDTH - 18, panelY + PANEL_HEIGHT - 8, panelX + PANEL_WIDTH - 6, panelY + PANEL_HEIGHT - 6, ACCENT_COLOR);
        graphics.fill(panelX + PANEL_WIDTH - 8, panelY + PANEL_HEIGHT - 18, panelX + PANEL_WIDTH - 6, panelY + PANEL_HEIGHT - 6, ACCENT_COLOR);
        int hudColor = ModConfig.showCombatHud ? ACCENT_COLOR : MUTED_COLOR;
        graphics.fill(panelX + PANEL_WIDTH - 81, panelY + 8, panelX + PANEL_WIDTH - 9, panelY + 26, 0xFF142535);
        graphics.fill(panelX + PANEL_WIDTH - 81, panelY + 8, panelX + PANEL_WIDTH - 79, panelY + 26, hudColor);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics) {
        super.extractRenderState(graphics);

        int x = panelX() + CONTENT_MARGIN;
        int y = panelY();
        graphics.text(font, "AUTOCLICKY", x, y + 10, TEXT_COLOR, true);
        graphics.text(font, "26.4  //  TACTICAL INTERFACE", x, y + 25, MUTED_COLOR, false);
        graphics.text(font, Component.translatable(ModConfig.showCombatHud
                ? "gui.autoclicky.hud.active" : "gui.autoclicky.hud.off"),
                panelX() + PANEL_WIDTH - 76, y + 13, hudColor(), true);
        graphics.text(font, Component.translatable("gui.autoclicky.left"), x, y + 102, MUTED_COLOR, false);
        graphics.text(font, Component.translatable("gui.autoclicky.right"), x, y + 166, MUTED_COLOR, false);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public void onClose() {
        minecraft.gui.setScreen(null);
    }

    private void addDelaySlider(int x, int y, int width, String sideKey, String delayKey, int currentValue, IntConsumer onChange) {
        addWidget(new DelaySlider(x, y, width, 20, sideKey, delayKey, currentValue, onChange), x);
    }

    private void addCheckbox(int x, int y, int width, String translationKey, boolean selected, java.util.function.Consumer<Boolean> onChange) {
        Checkbox checkbox = Checkbox.builder(Component.translatable(translationKey), font)
                .pos(x, y)
                .maxWidth(width)
                .selected(selected)
                .onValueChange((widget, value) -> onChange.accept(value))
                .build();
        checkbox.setWidth(width);
        addWidget(checkbox, x);
    }

    private void addButton(Button button, int relativeX) {
        addWidget(button, relativeX);
    }

    private void addWidget(AbstractWidget widget, int relativeX) {
        addRenderableWidget(widget);
        widget.setY(panelY() + widget.getY());
        drawerWidgets.add(new PositionedWidget(widget, relativeX));
    }

    private void positionDrawerWidgets() {
        for (PositionedWidget positionedWidget : drawerWidgets) {
            positionedWidget.widget.setX(panelX() + positionedWidget.relativeX);
        }
    }

    private int panelX() {
        return width - PANEL_WIDTH - PANEL_MARGIN + Math.round((PANEL_WIDTH + PANEL_MARGIN) * (1.0F - slideProgress));
    }

    private int panelY() {
        return Math.max(PANEL_MARGIN, (height - PANEL_HEIGHT) / 2);
    }

    private static int hudColor() {
        return ModConfig.showCombatHud ? ACCENT_COLOR : MUTED_COLOR;
    }

    private static Component clickerMessage(boolean isLeft) {
        boolean enabled = isLeft ? AutoClicky.isLeftEnabled() : AutoClicky.isRightEnabled();
        String buttonName = Component.translatable(isLeft ? "gui.autoclicky.left" : "gui.autoclicky.right").getString();
        String status = Component.translatable(enabled ? "gui.autoclicky.activated" : "gui.autoclicky.deactivated").getString();
        return Component.literal(buttonName + ": " + status);
    }

    private static final class PositionedWidget {
        private final AbstractWidget widget;
        private final int relativeX;

        private PositionedWidget(AbstractWidget widget, int relativeX) {
            this.widget = widget;
            this.relativeX = relativeX;
        }
    }

    private static final class DelaySlider extends AbstractSliderButton {
        private final String sideKey;
        private final String delayKey;
        private final IntConsumer onChange;

        private DelaySlider(int x, int y, int width, int height, String sideKey, String delayKey, int initialValue, IntConsumer onChange) {
            super(x, y, width, height, Component.empty(), Math.max(0, Math.min(100, initialValue)) / 100.0);
            this.sideKey = sideKey;
            this.delayKey = delayKey;
            this.onChange = onChange;
            updateMessage();
        }

        @Override
        protected void updateMessage() {
            String side = Component.translatable(sideKey).getString();
            String delay = Component.translatable(delayKey).getString();
            setMessage(Component.literal(side + " " + delay + ": " + Math.round(value * 100)));
        }

        @Override
        protected void applyValue() {
            int delay = Math.round((float) value * 100);
            value = delay / 100.0;
            onChange.accept(delay);
            updateMessage();
        }
    }
}
