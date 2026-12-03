package com.example.tensuraleveling.client;

import com.example.tensuraleveling.network.AllocateSubordinateStatPayload;
import com.example.tensuraleveling.network.SubordinateProgressSnapshotPayload;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/** RPG stat screen for one subordinate. The player's own K-key screen is not changed. */
public final class SubordinateProgressionScreen extends Screen {
    private static final int PANEL_WIDTH = 430;
    private static final int PANEL_HEIGHT = 390;
    private static final String[] STAT_KEYS = {
            "strength", "vitality", "agility", "potential", "defense", "intelligence", "magic"
    };

    private final UUID subordinateId;
    private final List<Button> allocateButtons = new ArrayList<>();
    private int panelLeft;
    private int panelTop;

    public SubordinateProgressionScreen(UUID subordinateId) {
        super(Component.translatable("screen.tensuraleveling.subordinate_title"));
        this.subordinateId = subordinateId;
    }

    public UUID getSubordinateId() {
        return subordinateId;
    }

    @Override
    protected void init() {
        allocateButtons.clear();
        panelLeft = (this.width - PANEL_WIDTH) / 2;
        panelTop = (this.height - PANEL_HEIGHT) / 2;

        int firstRowY = panelTop + 145;
        for (int index = 0; index < STAT_KEYS.length; index++) {
            final int statIndex = index;
            int rowY = firstRowY + index * 22;
            Button button = Button.builder(Component.literal("+"), ignored ->
                    PacketDistributor.sendToServer(new AllocateSubordinateStatPayload(subordinateId, statIndex)))
                    .bounds(panelLeft + PANEL_WIDTH - 58, rowY - 3, 38, 19).build();
            allocateButtons.add(this.addRenderableWidget(button));
        }

        this.addRenderableWidget(Button.builder(Component.translatable("gui.done"), ignored -> this.onClose())
                .bounds(panelLeft + PANEL_WIDTH - 104, panelTop + PANEL_HEIGHT - 29, 84, 20).build());
    }

    @Override
    public void renderBackground(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        // Draw an opaque custom panel; do not invoke vanilla blur.
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        int left = panelLeft;
        int top = panelTop;
        graphics.fill(left, top, left + PANEL_WIDTH, top + PANEL_HEIGHT, 0xFF111827);
        graphics.fill(left, top, left + PANEL_WIDTH, top + 3, 0xFF7ED6C0);
        graphics.fill(left + 12, top + 42, left + PANEL_WIDTH - 12, top + 43, 0xFF35465D);

        graphics.drawCenteredString(this.font, this.title, this.width / 2, top + 12, 0xFFFFFFFF);

        SubordinateProgressSnapshotPayload data = ClientSubordinateProgressCache.get(subordinateId);
        if (data == null) {
            graphics.drawCenteredString(this.font, Component.translatable("screen.tensuraleveling.subordinate_loading"),
                    this.width / 2, top + 100, 0xFFB8C7D9);
            super.render(graphics, mouseX, mouseY, partialTick);
            return;
        }

        graphics.drawString(this.font, Component.translatable("screen.tensuraleveling.subordinate_name",
                data.subordinateName()), left + 20, top + 29, 0xFF9DB4CD, false);
        graphics.drawString(this.font, Component.translatable("screen.tensuraleveling.level", data.level()),
                left + 20, top + 57, 0xFFFFFFFF, false);
        graphics.drawString(this.font, Component.translatable("screen.tensuraleveling.points", data.unspentPoints()),
                left + PANEL_WIDTH - 155, top + 57, 0xFFFFD36A, false);

        int barX = left + 20;
        int barY = top + 81;
        int barWidth = PANEL_WIDTH - 40;
        graphics.fill(barX, barY, barX + barWidth, barY + 9, 0xFF263244);
        double ratio = data.xpToNext() <= 0 ? 0.0D : Math.min(1.0D, (double) data.xp() / data.xpToNext());
        graphics.fill(barX, barY, barX + (int) (barWidth * ratio), barY + 9, 0xFF36A6A0);
        graphics.drawString(this.font,
                Component.translatable("screen.tensuraleveling.xp", data.xp(), data.xpToNext()),
                barX, barY + 13, 0xFFB8C7D9, false);
        graphics.drawString(this.font, Component.translatable("screen.tensuraleveling.attributes"),
                left + 20, top + 123, 0xFF78C7E8, false);

        int firstRowY = top + 145;
        for (int index = 0; index < STAT_KEYS.length; index++) {
            int rowY = firstRowY + index * 22;
            if (index % 2 == 0) {
                graphics.fill(left + 16, rowY - 6, left + PANEL_WIDTH - 16, rowY + 15, 0x55304055);
            }
            graphics.drawString(this.font, Component.translatable("stat.tensuraleveling." + STAT_KEYS[index]),
                    left + 23, rowY, 0xFFE7EDF5, false);
            graphics.drawString(this.font, Integer.toString(statValue(data, index)),
                    left + PANEL_WIDTH - 91, rowY, 0xFFFFD36A, false);
        }

        for (Button button : allocateButtons) {
            button.active = data.unspentPoints() > 0;
        }

        graphics.drawString(this.font, Component.translatable("screen.tensuraleveling.intelligence_hint",
                        data.intelligence() * 5),
                left + 20, top + 310, 0xFF9DB4CD, false);
        graphics.drawString(this.font, Component.translatable("screen.tensuraleveling.magic_hint",
                        data.magic() * 5),
                left + 20, top + 326, 0xFFFFD36A, false);
        graphics.drawString(this.font, Component.translatable("screen.tensuraleveling.potential_hint",
                        data.potential() * 5),
                left + 20, top + 342, 0xFF7ED6C0, false);
        super.render(graphics, mouseX, mouseY, partialTick);
    }

    private static int statValue(SubordinateProgressSnapshotPayload data, int index) {
        return switch (index) {
            case 0 -> data.strength();
            case 1 -> data.vitality();
            case 2 -> data.agility();
            case 3 -> data.potential();
            case 4 -> data.defense();
            case 5 -> data.intelligence();
            case 6 -> data.magic();
            default -> 0;
        };
    }

    @Override
    public void onClose() {
        Minecraft.getInstance().setScreen(null);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
