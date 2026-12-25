package com.marvelmod.companion.client;

import com.marvelmod.companion.Bond;
import com.marvelmod.companion.CompanionAction;
import com.marvelmod.companion.CompanionEntity;
import com.marvelmod.companion.CompanionPayloads;
import java.util.EnumMap;
import java.util.Map;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.network.PacketDistributor;

public class CompanionScreen extends Screen {
    private static final int W = 260;
    private static final int H = 196;
    private static final int PREVIEW = 100;

    private final CompanionEntity companion;
    private final Map<CompanionAction, Button> buttons = new EnumMap<>(CompanionAction.class);

    public CompanionScreen(CompanionEntity companion) {
        super(companion.getDisplayName());
        this.companion = companion;
    }

    private int left() {
        return (width - W) / 2;
    }

    private int top() {
        return (height - H) / 2;
    }

    @Override
    protected void init() {
        buttons.clear();
        int y = top() + 28;
        for (CompanionAction action : CompanionAction.values()) {
            Button button = Button.builder(Component.empty(), b -> send(action)).bounds(left() + PREVIEW + 16, y, W - PREVIEW - 24, 20).build();
            buttons.put(action, addRenderableWidget(button));
            y += 23;
        }
        refresh();
    }

    private void send(CompanionAction action) {
        PacketDistributor.sendToServer(new CompanionPayloads.Act(companion.getId(), action.ordinal()));
        if (action == CompanionAction.HUG) {
            onClose();
        }
    }

    private void refresh() {
        int level = companion.bondLevel();
        buttons.forEach((action, button) -> {
            button.active = level >= action.level;
            button.setMessage(level >= action.level ? label(action) : Component.translatable("gui.anto_companions.locked", action.level));
        });
    }

    private Component label(CompanionAction action) {
        boolean on = switch (action) {
            case FOLLOW -> companion.isFollowing();
            case SIT -> companion.isInSittingPose();
            case PERK -> companion.isPerkOn();
            default -> false;
        };
        return Component.translatable(action.key() + (on ? ".on" : ""));
    }

    @Override
    public void tick() {
        if (!companion.isAlive() || companion.isRemoved() || minecraft == null || minecraft.player == null
            || minecraft.player.distanceToSqr(companion) > 64.0) {
            onClose();
            return;
        }
        refresh();
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float pt) {
        super.renderBackground(g, mouseX, mouseY, pt);
        int x = left();
        int y = top();
        g.fill(x, y, x + W, y + H, 0xE0181018);
        g.renderOutline(x, y, W, H, 0xFFB3344F);
        g.fill(x + 8, y + 28, x + 8 + PREVIEW, y + H - 34, 0xFF2B1B24);
        int bar = Math.round(PREVIEW * Bond.progress(companion.points()));
        g.fill(x + 8, y + H - 14, x + 8 + PREVIEW, y + H - 8, 0xFF3A2A33);
        g.fill(x + 8, y + H - 14, x + 8 + bar, y + H - 8, 0xFFE0506E);
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float pt) {
        super.render(g, mouseX, mouseY, pt);
        int x = left();
        int y = top();
        g.drawCenteredString(font, title, width / 2, y + 10, 0xFFFFFFFF);
        g.drawString(font, Component.translatable("gui.anto_companions.bond", companion.bondLevel(), Bond.MAX_LEVEL), x + 8, y + H - 27, 0xFFFFB3C1);
        InventoryScreen.renderEntityInInventoryFollowsMouse(g, x + 9, y + 29, x + 7 + PREVIEW, y + H - 35, 58, 0.0625F, mouseX, mouseY, companion);
    }
}
