package net.fabricmc.example;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.entity.Entity;
import net.minecraft.entity.passive.AnimalEntity;
import net.minecraft.entity.passive.BeeEntity;
import net.minecraft.entity.passive.CowEntity;
import net.minecraft.entity.passive.TurtleEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.math.Box;
import org.lwjgl.glfw.GLFW;

public class ExampleMod implements ModInitializer {
    private static KeyBinding openGuiKey;
    private static boolean autoFeedEnabled = true;
    private static boolean priorityFarmOnly = false;
    private static int feedCooldown = 0;

    @Override
    public void onInitialize() {
        openGuiKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.donutfarmer.gui",
                InputUtil.Type.KEYSYM,
                GLFW.GLFW_KEY_RIGHT_SHIFT,
                "category.donutfarmer.client"
        ));

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (openGuiKey.wasPressed()) {
                if (client.player != null && client.currentScreen == null) {
                    client.setScreen(new AutoFeedScreen(Text.literal("Donutfarmer AutoFeed")));
                }
            }

            if (feedCooldown > 0) {
                feedCooldown--;
                return;
            }

            if (autoFeedEnabled && client.player != null && client.world != null && client.interactionManager != null) {
                if (tryFeedNearbyAnimal(client)) {
                    feedCooldown = 6;
                }
            }
        });
    }

    private static boolean isSupportedAnimal(AnimalEntity animal) {
        if (!priorityFarmOnly) {
            return true;
        }
        return animal instanceof BeeEntity || animal instanceof TurtleEntity || animal instanceof CowEntity;
    }

    private static boolean tryFeedNearbyAnimal(MinecraftClient client) {
        ItemStack held = client.player.getMainHandStack();
        if (held.isEmpty()) {
            held = client.player.getOffHandStack();
        }
        if (held.isEmpty()) {
            return false;
        }

        Box reachBox = client.player.getBoundingBox().expand(4.5);
        for (Entity entity : client.world.getOtherEntities(client.player, reachBox)) {
            if (!(entity instanceof AnimalEntity animal)) {
                continue;
            }
            if (!animal.isAlive() || !isSupportedAnimal(animal)) {
                continue;
            }
            if (!animal.isBreedingItem(held)) {
                continue;
            }
            if (animal.getBreedingAge() != 0) {
                continue;
            }

            Hand hand = client.player.getMainHandStack().equals(held) ? Hand.MAIN_HAND : Hand.OFF_HAND;
            ActionResult result = client.interactionManager.interactEntity(client.player, animal, hand);
            if (result.isAccepted()) {
                client.player.swingHand(hand);
                return true;
            }
        }
        return false;
    }

    private static class AutoFeedScreen extends Screen {
        protected AutoFeedScreen(Text title) {
            super(title);
        }

        @Override
        protected void init() {
            int cx = this.width / 2;
            int cy = this.height / 2;
            int panelW = 220;
            int panelH = 132;
            int left = cx - panelW / 2;
            int top = cy - panelH / 2;

            this.addDrawableChild(ButtonWidget.builder(
                    Text.literal("AutoFeed: " + (autoFeedEnabled ? "ON" : "OFF")),
                    btn -> {
                        autoFeedEnabled = !autoFeedEnabled;
                        btn.setMessage(Text.literal("AutoFeed: " + (autoFeedEnabled ? "ON" : "OFF")));
                    }
            ).dimensions(left + 14, top + 30, panelW - 28, 20).build());

            this.addDrawableChild(ButtonWidget.builder(
                    Text.literal("Animals: " + (priorityFarmOnly ? "Bees/Turtles/Cows" : "All Breedable")),
                    btn -> {
                        priorityFarmOnly = !priorityFarmOnly;
                        btn.setMessage(Text.literal("Animals: " + (priorityFarmOnly ? "Bees/Turtles/Cows" : "All Breedable")));
                    }
            ).dimensions(left + 14, top + 56, panelW - 28, 20).build());

            this.addDrawableChild(ButtonWidget.builder(
                    Text.literal("Done"),
                    btn -> this.close()
            ).dimensions(left + 14, top + 96, panelW - 28, 20).build());
        }

        @Override
        public void render(DrawContext context, int mouseX, int mouseY, float delta) {
            super.render(context, mouseX, mouseY, delta);
            int cx = this.width / 2;
            int cy = this.height / 2;
            int panelW = 220;
            int panelH = 132;
            int left = cx - panelW / 2;
            int top = cy - panelH / 2;

            context.fill(left, top, left + panelW, top + panelH, 0xCC121218);
            context.drawBorder(left, top, panelW, panelH, 0xFF4A90E2);
            context.drawCenteredTextWithShadow(this.textRenderer, this.title, cx, top + 10, 0xFFFFFF);

            String heldName = (client != null && client.player != null && !client.player.getMainHandStack().isEmpty())
                    ? client.player.getMainHandStack().getName().getString()
                    : "None (hold flowers, seagrass, wheat...)";
            context.drawCenteredTextWithShadow(this.textRenderer, Text.literal("Held: " + heldName), cx, top + 81, 0xA0D8FF);
        }

        @Override
        public boolean shouldPause() {
            return false;
        }
    }
}
