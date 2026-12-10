package com.example;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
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
import org.lwjgl.glfw.GLFW;

public class AutoFeedClient implements ClientModInitializer {
    private static final KeyMapping.Category CATEGORY =
            KeyMapping.Category.register(Identifier.fromNamespaceAndPath("donutfarmer", "autofeed"));
    private static KeyMapping openGuiKey;
    private static boolean autoFeedEnabled = true;
    private static boolean beesTurtlesCowsOnly = true;
    private static int cooldown = 0;

    @Override
    public void onInitializeClient() {
        openGuiKey = KeyBindingHelper.registerKeyBinding(new KeyMapping(
                "key.donutfarmer.open_gui",
                InputConstants.Type.KEYSYM,
                GLFW.GLFW_KEY_RIGHT_SHIFT,
                CATEGORY
        ));

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (openGuiKey.consumeClick()) {
                if (client.player != null && client.screen == null) {
                    client.setScreen(new AutoFeedScreen(Component.literal("Donutfarmer AutoFeed")));
                }
            }

            if (cooldown > 0) {
                cooldown--;
                return;
            }

            if (autoFeedEnabled && client.player != null && client.level != null && client.gameMode != null) {
                if (tryFeedNearbyAnimal(client)) {
                    cooldown = 6;
                }
            }
        });
    }

    private static boolean matchesTargetAnimal(Animal animal) {
        if (!beesTurtlesCowsOnly) {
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

        AABB area = client.player.getBoundingBox().inflate(4.5);
        for (Entity entity : client.level.getEntities(client.player, area)) {
            if (!(entity instanceof Animal animal)) {
                continue;
            }
            if (!animal.isAlive() || animal.isBaby() || !matchesTargetAnimal(animal)) {
                continue;
            }
            if (!animal.isFood(stack)) {
                continue;
            }
            if (animal.getAge() != 0) {
                continue;
            }

            InteractionResult result = client.gameMode.interact(client.player, animal, hand);
            if (result.consumesAction()) {
                client.player.swing(hand);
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
            int panelW = 224;
            int left = cx - panelW / 2;
            int top = cy - 64;

            this.addRenderableWidget(Button.builder(
                    Component.literal("AutoFeed: " + (autoFeedEnabled ? "ON" : "OFF")),
                    btn -> {
                        autoFeedEnabled = !autoFeedEnabled;
                        btn.setMessage(Component.literal("AutoFeed: " + (autoFeedEnabled ? "ON" : "OFF")));
                    }
            ).bounds(left + 12, top + 28, panelW - 24, 20).build());

            this.addRenderableWidget(Button.builder(
                    Component.literal("Animals: " + (beesTurtlesCowsOnly ? "Bees / Turtles / Cows" : "All Animals")),
                    btn -> {
                        beesTurtlesCowsOnly = !beesTurtlesCowsOnly;
                        btn.setMessage(Component.literal("Animals: " + (beesTurtlesCowsOnly ? "Bees / Turtles / Cows" : "All Animals")));
                    }
            ).bounds(left + 12, top + 54, panelW - 24, 20).build());

            this.addRenderableWidget(Button.builder(
                    Component.literal("Done"),
                    btn -> this.onClose()
            ).bounds(left + 12, top + 96, panelW - 24, 20).build());
        }

        @Override
        public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
            super.render(graphics, mouseX, mouseY, partialTick);
            int cx = this.width / 2;
            int cy = this.height / 2;
            int panelW = 224;
            int panelH = 128;
            int left = cx - panelW / 2;
            int top = cy - 64;

            graphics.fill(left, top, left + panelW, top + panelH, 0xCC121218);
            graphics.renderOutline(left, top, panelW, panelH, 0xFF4A90E2);
            graphics.drawCenteredString(this.font, this.title, cx, top + 10, 0xFFFFFF);

            String held = (minecraft != null && minecraft.player != null && !minecraft.player.getMainHandItem().isEmpty())
                    ? minecraft.player.getMainHandItem().getHoverName().getString()
                    : "None (hold flowers, seagrass, wheat...)";
            graphics.drawCenteredString(this.font, Component.literal("Held: " + held), cx, top + 80, 0xA0D8FF);
        }

        @Override
        public boolean isPauseScreen() {
            return false;
        }
    }
}
