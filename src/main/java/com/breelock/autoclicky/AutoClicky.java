package com.breelock.autoclicky;

import com.breelock.autoclicky.pages.AutoClickyScreen;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;

import net.minecraft.client.Minecraft;
import net.minecraft.client.KeyMapping;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import com.mojang.blaze3d.platform.InputConstants;

import java.util.ArrayDeque;
import java.util.Deque;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

public class AutoClicky implements ClientModInitializer {
	public static final String MOD_ID = "autoclicky";
	public static final Logger LOGGER = LogManager.getLogger(MOD_ID);

	private static KeyMapping leftBind;
	private static KeyMapping rightBind;
	private static KeyMapping settingsBind;
	private static KeyMapping switchPvPSystemBind;

	private static boolean leftIsNowEnabled = false;
	private static boolean rightIsNowEnabled = false;
	private static int currentDelay = 0;
	private static final long CPS_WINDOW_NANOS = 1_000_000_000L;
	private static final Deque<Long> leftClickTimes = new ArrayDeque<>();
	private static final Deque<Long> rightClickTimes = new ArrayDeque<>();

	@Override
	public void onInitializeClient() {
		// Load configuration
		ModConfig.load();

		// Register key binds
		leftBind = KeyMappingHelper.registerKeyMapping(new KeyMapping("gui.autoclicky.leftBind", InputConstants.Type.KEYBOARD, InputConstants.KEY_R, KeyMapping.Category.MISC));
		rightBind = KeyMappingHelper.registerKeyMapping(new KeyMapping("gui.autoclicky.rightBind", InputConstants.Type.KEYBOARD, InputConstants.KEY_V, KeyMapping.Category.MISC));
		settingsBind = KeyMappingHelper.registerKeyMapping(new KeyMapping("gui.autoclicky.settingsBind", InputConstants.Type.KEYBOARD, InputConstants.KEY_N, KeyMapping.Category.MISC));
		switchPvPSystemBind = KeyMappingHelper.registerKeyMapping(new KeyMapping("gui.autoclicky.switchPvPSystemBind", InputConstants.Type.KEYBOARD, InputConstants.KEY_H, KeyMapping.Category.MISC));
		HudElementRegistry.addLast(Identifier.fromNamespaceAndPath(MOD_ID, "combat_hud"), new CombatHud());

		// Called every tick
		ClientTickEvents.END_CLIENT_TICK.register(client -> {
			boolean isNewPvp = ModConfig.selectedPvp == ModConfig.PvP.New;
			if (client.player == null) {
				return;
			}

			if (client.gui.screen() == null) {
				// Left mouse button activation
				if (leftBind.consumeClick()) {
					autoClickyActivation(client, true, isNewPvp);
                }

				// Right mouse button activation
                else if (rightBind.consumeClick()) {
					autoClickyActivation(client, false, isNewPvp);
                }

				// Open config screen
				else if (settingsBind.consumeClick())
					client.gui.setScreen(new AutoClickyScreen());

				// Switch PvP system to new
				else if (switchPvPSystemBind.consumeClick()) {
					ModConfig.selectedPvp = isNewPvp ? ModConfig.PvP.Old : ModConfig.PvP.New;
					isNewPvp = ModConfig.selectedPvp == ModConfig.PvP.New;

					String combatTranslate = Component.translatable(isNewPvp ? "gui.autoclicky.newCombatTitle" : "gui.autoclicky.oldCombatTitle").getString();

					if (isNewPvp && ModConfig.NewPvP.showMessage || !isNewPvp && ModConfig.OldPvP.showMessage)
						client.player.sendSystemMessage(Component.literal(Component.translatable("gui.autoclicky.toggle.pvpSwitch").getString() + " " + combatTranslate));

					ModConfig.save();
				}
			}

			if (client.gui.screen() == null) {
				// Left mouse button click
				if (leftIsNowEnabled) {
					if (currentDelay <= 0) {
						recordClick(leftClickTimes);
						PlayerMethods.attack(client, isNewPvp);
						if (isNewPvp)
							currentDelay = Utils.randint(ModConfig.NewPvP.leftMinDelay, ModConfig.NewPvP.leftMaxDelay);
						else
							currentDelay = Utils.randint(ModConfig.OldPvP.leftMinDelay, ModConfig.OldPvP.leftMaxDelay);
					}
					else
						currentDelay--;
				}

				// Right mouse button click
				else if (rightIsNowEnabled) {
					if (currentDelay <= 0) {
						recordClick(rightClickTimes);
						PlayerMethods.interact(client);
						if (isNewPvp)
							currentDelay = Utils.randint(ModConfig.NewPvP.rightMinDelay, ModConfig.NewPvP.rightMaxDelay);
						else
							currentDelay = Utils.randint(ModConfig.OldPvP.rightMinDelay, ModConfig.OldPvP.rightMaxDelay);
					}
					else
						currentDelay--;
				}
			}
		});
	}

	public static void toggleClicker(Minecraft client, boolean isLeft) {
		autoClickyActivation(client, isLeft, ModConfig.selectedPvp == ModConfig.PvP.New);
	}

	public static boolean isLeftEnabled() {
		return leftIsNowEnabled;
	}

	public static boolean isRightEnabled() {
		return rightIsNowEnabled;
	}

	public static int getLeftCps() {
		return getCps(leftClickTimes);
	}

	public static int getRightCps() {
		return getCps(rightClickTimes);
	}

	private static void recordClick(Deque<Long> clickTimes) {
		long now = System.nanoTime();
		clickTimes.addLast(now);
		removeExpiredClicks(clickTimes, now);
	}

	private static int getCps(Deque<Long> clickTimes) {
		removeExpiredClicks(clickTimes, System.nanoTime());
		return clickTimes.size();
	}

	private static void removeExpiredClicks(Deque<Long> clickTimes, long now) {
		while (!clickTimes.isEmpty() && now - clickTimes.peekFirst() >= CPS_WINDOW_NANOS) {
			clickTimes.removeFirst();
		}
	}

	private static void autoClickyActivation(Minecraft client, boolean isLeft, boolean isNewPvP) {
		if (client != null && client.player != null) {
			boolean btnIsNowEnabled;

			if (isLeft) { // left mouse button
				leftIsNowEnabled = !leftIsNowEnabled;
				rightIsNowEnabled = false;
				btnIsNowEnabled = leftIsNowEnabled;
			}

			else { // right mouse button
				rightIsNowEnabled = !rightIsNowEnabled;
				leftIsNowEnabled = false;
				btnIsNowEnabled = rightIsNowEnabled;
			}

			currentDelay = 0;

			String isLeftTranslate = Component.translatable(isLeft ? "gui.autoclicky.left" : "gui.autoclicky.right").getString();
			String btnIsNowEnabledTranslate = Component.translatable(btnIsNowEnabled ? "gui.autoclicky.activated" : "gui.autoclicky.deactivated").getString();
			String isNewPvPTranslate = "[" + Component.translatable(isNewPvP ? "gui.autoclicky.newCombatTitle" : "gui.autoclicky.oldCombatTitle").getString() + "]";

			if (isNewPvP && ModConfig.NewPvP.showMessage || !isNewPvP && ModConfig.OldPvP.showMessage) {
				String text = "[" + isLeftTranslate + " " + Component.translatable("gui.autoclicky.toggle.mouseButton").getString() + "] AutoClicky " + btnIsNowEnabledTranslate;
				if (isLeft)
					text += " " + isNewPvPTranslate;

				client.player.sendSystemMessage(Component.literal(text));
			}
		}
	}
}
