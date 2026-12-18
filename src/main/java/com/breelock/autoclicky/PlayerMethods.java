package com.breelock.autoclicky;

import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.SwingAnimation;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.util.Mth;

public class PlayerMethods {
    public static void attack(Minecraft client, boolean isNewPvP) {
        if (client.player == null || client.hitResult == null || client.player.isSpectator()
                || client.gameMode == null || client.level == null) {
            return;
        }

        boolean isInLava = client.level.getBlockState(BlockPos.containing(
                client.player.getX(), client.player.getY(), client.player.getZ())).is(Blocks.LAVA)
                || client.player.isInLava();
        boolean isOnGround = client.player.onGround() && !client.player.isInWater() && !isInLava;

        float jumpCooldown = 400.0F;
        float cooldownTime = getAttackSpeedInTicks(client.player) * 50.0F;
        float attackCooldown = getAttackCooldownInTicks(client.player) * 50.0F;

        if (isNewPvP) {
            if (ModConfig.NewPvP.onlyEntity) {
                if (client.hitResult instanceof EntityHitResult entityHit
                        && !targetIsProtectedByShield(client, entityHit.getEntity())) {
                    if (attackCooldown >= cooldownTime - jumpCooldown && ModConfig.NewPvP.autoJump
                            && client.player.onGround() && !client.player.isInWater() && !isInLava) {
                        client.player.jumpFromGround();
                    }

                    if (attackCooldown >= cooldownTime && canAttackWhileFalling(client, isOnGround, isInLava)) {
                        if (interrupt(client, true)) {
                            return;
                        }
                        attackEntity(client, entityHit);
                    }
                }
            } else {
                if (client.hitResult instanceof EntityHitResult entityHit
                        && attackCooldown >= cooldownTime - jumpCooldown && ModConfig.NewPvP.autoJump
                        && client.player.onGround() && !client.player.isInWater() && !isInLava
                        && !targetIsProtectedByShield(client, entityHit.getEntity())) {
                    client.player.jumpFromGround();
                }

                if (attackCooldown >= cooldownTime) {
                    if (interrupt(client, true)) {
                        return;
                    }

                    if (client.hitResult instanceof EntityHitResult entityHit) {
                        if (!targetIsProtectedByShield(client, entityHit.getEntity())
                                && canAttackWhileFalling(client, isOnGround, isInLava)) {
                            attackEntity(client, entityHit);
                        }
                    } else if (client.hitResult instanceof BlockHitResult blockHit) {
                        breakBlock(client, blockHit);
                    } else if (client.hitResult.getType() == HitResult.Type.MISS) {
                        client.player.swing(InteractionHand.MAIN_HAND, SwingAnimation.DEFAULT, false);
                        client.player.resetAttackStrengthTicker();
                    }
                }
            }
        } else {
            if (client.hitResult instanceof EntityHitResult && ModConfig.OldPvP.autoJump
                    && client.player.onGround() && !client.player.isInWater() && !isInLava) {
                client.player.jumpFromGround();
            }

            if (ModConfig.OldPvP.onlyEntity) {
                if (client.hitResult instanceof EntityHitResult entityHit) {
                    if (interrupt(client, false)) {
                        return;
                    }
                    attackEntity(client, entityHit);
                }
            } else {
                if (interrupt(client, false)) {
                    return;
                }

                if (client.hitResult instanceof EntityHitResult entityHit) {
                    attackEntity(client, entityHit);
                } else if (client.hitResult instanceof BlockHitResult blockHit) {
                    breakBlock(client, blockHit);
                } else if (client.hitResult.getType() == HitResult.Type.MISS) {
                    client.player.swing(InteractionHand.MAIN_HAND, SwingAnimation.DEFAULT, false);
                    client.player.resetAttackStrengthTicker();
                }
            }
        }
    }

    public static void interact(Minecraft client) {
        if (client.player == null || client.player.isSpectator() || client.gameMode == null
                || client.player.isPassenger()) {
            return;
        }

        for (InteractionHand hand : InteractionHand.values()) {
            if (client.hitResult instanceof EntityHitResult entityHit && interactEntity(client, entityHit, hand)) {
                return;
            }
            if (client.hitResult instanceof BlockHitResult blockHit && interactBlock(client, blockHit, hand)) {
                return;
            }
            interactItem(client, hand);
        }
    }

    private static boolean canAttackWhileFalling(Minecraft client, boolean isOnGround, boolean isInLava) {
        return !isOnGround && client.player.getDeltaMovement().y < -0.1
                || client.player.onGround() || client.player.getAbilities().flying
                || client.player.isInWater() || isInLava;
    }

    private static boolean interrupt(Minecraft client, boolean isNewPvP) {
        if (client.player.isUsingItem()) {
            boolean shouldInterrupt = isNewPvP ? ModConfig.NewPvP.interrupt : ModConfig.OldPvP.interrupt;
            if (shouldInterrupt) {
                client.gameMode.releaseUsingItem(client.player);
            } else {
                return true;
            }
        }

        return false;
    }

    private static void attackEntity(Minecraft client, EntityHitResult hit) {
        client.gameMode.attack(client.player, hit.getEntity());
        client.player.swing(InteractionHand.MAIN_HAND, SwingAnimation.DEFAULT, false);
    }

    public static boolean targetIsProtectedByShield(Minecraft client, Entity targetEntity) {
        if (client.player == null) {
            return false;
        }

        if (targetEntity instanceof Player targetPlayer) {
            ItemStack heldItem = client.player.getMainHandItem();
            if (heldItem.is(ItemTags.AXES)) {
                return false;
            }

            return targetPlayer.isUsingItem() && targetPlayer.getUseItem().getItem() == Items.SHIELD;
        }
        return false;
    }

    private static int getAttackCooldownInTicks(Player player) {
        float cooldown = player.getAttackStrengthScale(0.0F);
        return Mth.ceil(cooldown * getAttackSpeedInTicks(player));
    }

    private static float getAttackSpeedInTicks(Player player) {
        float attackSpeed = (float) player.getAttributeValue(Attributes.ATTACK_SPEED);
        return (1.0F / attackSpeed) * 20.0F;
    }

    private static void breakBlock(Minecraft client, BlockHitResult hit) {
        BlockPos blockPos = hit.getBlockPos();
        if (!client.level.getBlockState(blockPos).isAir()) {
            client.gameMode.startDestroyBlock(blockPos, hit.getDirection());
        }
        client.player.swing(InteractionHand.MAIN_HAND, SwingAnimation.DEFAULT, false);
    }

    private static boolean interactEntity(Minecraft client, EntityHitResult hit, InteractionHand hand) {
        InteractionResult result = client.gameMode.interact(client.player, hit.getEntity(), hit, hand);
        if (result.consumesAction()) {
            client.player.swing(hand, SwingAnimation.DEFAULT, false);
            return true;
        }
        return false;
    }

    private static boolean interactBlock(Minecraft client, BlockHitResult hit, InteractionHand hand) {
        InteractionResult result = client.gameMode.useItemOn(client.player, hand, hit);
        if (result.consumesAction()) {
            client.player.swing(hand, SwingAnimation.DEFAULT, false);
            return true;
        }
        return result == InteractionResult.FAIL;
    }

    private static void interactItem(Minecraft client, InteractionHand hand) {
        ItemStack itemStack = client.player.getItemInHand(hand);
        if (!itemStack.isEmpty()) {
            InteractionResult result = client.gameMode.useItem(client.player, hand);
            if (result.consumesAction()) {
                client.player.swing(hand, SwingAnimation.DEFAULT, false);
            }
        }
    }
}
