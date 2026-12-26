package com.cuerpos.client;

import com.cuerpos.BodyNet;
import com.cuerpos.BodyState;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.network.PacketDistributor;

public class BodyScreen extends Screen {
    private Button nude;

    public BodyScreen() {
        super(Component.translatable("gui.cuerpos.title"));
    }

    @Override
    public boolean shouldCloseOnEsc() {
        return BodyClient.localSex() != BodyState.UNSET;
    }

    @Override
    protected void init() {
        int y = height / 2 + 70;
        addRenderableWidget(Button.builder(Component.translatable("gui.cuerpos.male"), b -> choose(BodyState.MALE)).bounds(width / 2 - 154, y, 100, 20).build());
        addRenderableWidget(Button.builder(Component.translatable("gui.cuerpos.female"), b -> choose(BodyState.FEMALE)).bounds(width / 2 - 50, y, 100, 20).build());
        nude = addRenderableWidget(Button.builder(nudeLabel(), b -> toggleNude()).bounds(width / 2 + 54, y, 100, 20).build());
        nude.active = BodyClient.localSex() != BodyState.UNSET;
    }

    private void choose(int sex) {
        PacketDistributor.sendToServer(new BodyNet.Choose(sex));
        nude.active = true;
    }

    private void toggleNude() {
        boolean next = !BodyClient.localNude();
        PacketDistributor.sendToServer(new BodyNet.Nude(next));
        nude.setMessage(Component.translatable(next ? "gui.cuerpos.nude_on" : "gui.cuerpos.nude_off"));
    }

    private Component nudeLabel() {
        return Component.translatable(BodyClient.localNude() ? "gui.cuerpos.nude_on" : "gui.cuerpos.nude_off");
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float pt) {
        super.render(g, mouseX, mouseY, pt);
        g.drawCenteredString(font, title, width / 2, height / 2 - 100, 0xFFFFFF);
        g.drawCenteredString(font, Component.translatable("gui.cuerpos.hint"), width / 2, height / 2 + 96, 0xA0A0A0);
        if (minecraft != null && minecraft.player != null && BodyClient.localSex() != BodyState.UNSET) {
            BodyClient.Look look = BodyClient.look(minecraft.player);
            int stage = (int) (look.level() + 1.0E-4F);
            g.drawCenteredString(font, Component.translatable("gym.cuerpos.stage." + stage), width / 2, height / 2 - 112, 0xFFD27A);
        }
        if (minecraft != null && minecraft.player != null) {
            InventoryScreen.renderEntityInInventoryFollowsMouse(g, width / 2 - 40, height / 2 - 90, width / 2 + 40, height / 2 + 60, 60, 0.0625F, mouseX, mouseY, minecraft.player);
        }
    }
}
