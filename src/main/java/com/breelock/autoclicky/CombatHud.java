package com.breelock.autoclicky;

import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElement;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.EntityHitResult;

public final class CombatHud implements HudElement {
    private static final int WIDTH = 190;
    private static final int HEIGHT = 88;
    private static final int PANEL = 0xD5091420;
    private static final int BORDER = 0xFF24445A;
    private static final int CYAN = 0xFF55F0D0;
    private static final int PURPLE = 0xFFB56DFF;
    private static final int TEXT = 0xFFEAF7FF;
    private static final int MUTED = 0xFF8BA2B7;
    private static final int WARNING = 0xFFFFB45C;

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics) {
        Minecraft client = Minecraft.getInstance();
        if (!ModConfig.showCombatHud || client.player == null || client.gui.screen() != null) {
            return;
        }

        int x = 12;
        int y = 12;
        float attackCharge = client.player.getAttackStrengthScale(0.0F);
        int chargePercent = Math.round(Math.max(0.0F, Math.min(1.0F, attackCharge)) * 100.0F);
        String modeKey = ModConfig.selectedPvp == ModConfig.PvP.New
                ? "gui.autoclicky.hud.mode.new" : "gui.autoclicky.hud.mode.old";

        graphics.fill(x - 1, y - 1, x + WIDTH + 1, y + HEIGHT + 1, BORDER);
        graphics.fill(x, y, x + WIDTH, y + HEIGHT, PANEL);
        graphics.fill(x, y, x + WIDTH, y + 2, CYAN);
        graphics.fill(x + WIDTH - 2, y + 2, x + WIDTH, y + HEIGHT, PURPLE);
        graphics.fill(x + 7, y + 6, x + 17, y + 8, PURPLE);
        graphics.fill(x + 7, y + 6, x + 9, y + 16, PURPLE);
        graphics.fill(x + 8, y + 19, x + WIDTH - 8, y + 20, BORDER);

        graphics.text(client.font, "AUTOCLICKY // PVP", x + 10, y + 7, TEXT, true);
        graphics.text(client.font, Component.translatable(modeKey), x + WIDTH - 82, y + 7, CYAN, true);
        drawClickerStatus(graphics, client, x, y + 26, true);
        drawClickerStatus(graphics, client, x, y + 39, false);
        drawTargetStatus(graphics, client, x, y + 53);

        graphics.text(client.font, Component.translatable("gui.autoclicky.hud.attackCharge"), x + 9, y + 68, MUTED, false);
        graphics.text(client.font, chargePercent >= 100
                        ? Component.translatable("gui.autoclicky.hud.ready")
                        : Component.literal(chargePercent + "%"),
                x + WIDTH - 39, y + 68,
                chargePercent >= 100 ? CYAN : TEXT, true);
        graphics.fill(x + 9, y + 80, x + WIDTH - 9, y + 84, 0xFF1D2D3C);
        int barWidth = Math.round((WIDTH - 18) * (chargePercent / 100.0F));
        if (barWidth > 0) {
            graphics.fill(x + 9, y + 80, x + 9 + barWidth, y + 84, chargePercent >= 100 ? CYAN : PURPLE);
        }
    }

    private static void drawClickerStatus(GuiGraphicsExtractor graphics, Minecraft client, int x, int y, boolean left) {
        boolean enabled = left ? AutoClicky.isLeftEnabled() : AutoClicky.isRightEnabled();
        int cps = left ? AutoClicky.getLeftCps() : AutoClicky.getRightCps();
        String label = left ? "L" : "R";
        String state = Component.translatable(enabled
                ? "gui.autoclicky.hud.clicker.active" : "gui.autoclicky.hud.clicker.standby").getString();

        graphics.fill(x + 9, y + 2, x + 12, y + 9, enabled ? CYAN : MUTED);
        graphics.text(client.font, label + "  " + state, x + 17, y, enabled ? CYAN : MUTED, true);
        graphics.text(client.font, Component.translatable("gui.autoclicky.hud.cps", cps), x + WIDTH - 48, y, TEXT, false);
    }

    private static void drawTargetStatus(GuiGraphicsExtractor graphics, Minecraft client, int x, int y) {
        String targetStatusKey = "gui.autoclicky.hud.target.none";
        int color = MUTED;

        if (client.hitResult instanceof EntityHitResult entityHit) {
            Entity target = entityHit.getEntity();
            if (target instanceof Player && PlayerMethods.targetIsProtectedByShield(client, target)) {
                targetStatusKey = "gui.autoclicky.hud.target.shield";
                color = WARNING;
            } else {
                targetStatusKey = "gui.autoclicky.hud.target.entity";
                color = CYAN;
            }
        }

        graphics.text(client.font, Component.translatable("gui.autoclicky.hud.target.label"), x + 9, y, MUTED, false);
        graphics.text(client.font, Component.translatable(targetStatusKey), x + 53, y, color, true);
    }
}
