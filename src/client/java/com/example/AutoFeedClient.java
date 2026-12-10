package com.example;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.animal.bee.Bee;
import net.minecraft.world.entity.animal.cow.Cow;
import net.minecraft.world.entity.animal.turtle.Turtle;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.EntityHitResult;

public class AutoFeedClient implements ClientModInitializer {
    private static final KeyMapping.Category CATEGORY =
            KeyMapping.Category.register(Identifier.fromNamespaceAndPath("donutfarmer", "autofeed"));
    private static KeyMapping openGuiKey;
    private static final AutoFeedSettings SETTINGS = AutoFeedSettings.load();
    private static final double FEED_REACH_SQUARED = 3.5 * 3.5;
    private static int cooldown = 0;

    @Override
    public void onInitializeClient() {
        openGuiKey = KeyMappingHelper.registerKeyMapping(new KeyMapping(
                "key.donutfarmer.open_gui",
                InputConstants.Type.KEYBOARD,
                InputConstants.KEY_RSHIFT,
                CATEGORY
        ));

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (openGuiKey.consumeClick()) {
                if (client.player != null && client.gui.screen() == null) {
                    client.gui.setScreen(new AutoFeedScreen(Component.literal("Donutfarmer AutoFeed")));
                }
            }

            if (cooldown > 0) {
                cooldown--;
            } else if (SETTINGS.isEnabled()
                    && client.player != null
                    && client.level != null
                    && client.gameMode != null
                    && !client.gameMode.isSpectator()
                    && !client.isPaused()
                    && client.gui.screen() == null) {
                if (tryFeedNearbyAnimal(client)) {
                    cooldown = 12;
                }
            }
        });
    }

    private static boolean matchesTargetAnimal(Animal animal) {
        if (SETTINGS.getTargetMode() == AutoFeedSettings.TargetMode.ALL) {
            return true;
        }
        return animal instanceof Bee || animal instanceof Turtle || animal instanceof Cow;
    }

    private static boolean tryFeedNearbyAnimal(Minecraft client) {
        ItemStack stack = client.player.getMainHandItem();
        InteractionHand hand = InteractionHand.MAIN_HAND;
        if (stack.isEmpty()) {
            stack = client.player.getOffhandItem();
            hand = InteractionHand.OFF_HAND;
        }
        if (stack.isEmpty()) {
            return false;
        }

        AABB area = client.player.getBoundingBox().inflate(3.5);
        for (Entity entity : client.level.getEntities(client.player, area)) {
            if (!(entity instanceof Animal animal)) {
                continue;
            }
            if (!animal.isAlive()
                    || animal.isBaby()
                    || !matchesTargetAnimal(animal)
                    || !animal.canFallInLove()) {
                continue;
            }
            if (animal.distanceToSqr(client.player) > FEED_REACH_SQUARED) {
                continue;
            }
            if (!animal.isFood(stack)) {
                continue;
            }

            EntityHitResult hitResult = new EntityHitResult(animal, animal.position());
            InteractionResult result = client.gameMode.interact(client.player, animal, hitResult, hand);
            if (result.consumesAction()) {
                return true;
            }
        }
        return false;
    }

    private static class AutoFeedScreen extends Screen {
        protected AutoFeedScreen(Component title) {
            super(title);
        }

        @Override
        protected void init() {
            int cx = this.width / 2;
            int cy = this.height / 2;

            this.addRenderableWidget(Button.builder(
                    Component.literal("AutoFeed: " + (SETTINGS.isEnabled() ? "ON" : "OFF")),
                    btn -> {
                        SETTINGS.toggleEnabled();
                        SETTINGS.save();
                        btn.setMessage(Component.literal("AutoFeed: " + (SETTINGS.isEnabled() ? "ON" : "OFF")));
                    }
            ).bounds(cx - 110, cy - 32, 220, 20).build());

            this.addRenderableWidget(Button.builder(
                    Component.literal("Target: " + SETTINGS.getTargetMode().label()),
                    btn -> {
                        SETTINGS.cycleTargetMode();
                        SETTINGS.save();
                        btn.setMessage(Component.literal("Target: " + SETTINGS.getTargetMode().label()));
                    }
            ).bounds(cx - 110, cy - 6, 220, 20).build());

            this.addRenderableWidget(Button.builder(
                    Component.literal("Done"),
                    btn -> this.onClose()
            ).bounds(cx - 110, cy + 24, 220, 20).build());
        }

        @Override
        public boolean isPauseScreen() {
            return false;
        }
    }
}
