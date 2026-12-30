package pl.chunkfinder;

import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

public class MenuScreen extends Screen {
    public MenuScreen() {
        super(Component.literal("ChunkFinder - czego szukac?"));
    }

    @Override
    protected void init() {
        int y = 30;
        for (ChunkFinder.Target t : ChunkFinder.TARGETS) {
            addRenderableWidget(Button.builder(label(t), button -> {
                if (!ChunkFinder.SELECTED.remove(t)) ChunkFinder.SELECTED.add(t);
                button.setMessage(label(t));
            }).bounds(width / 2 - 154, y, 200, 18).build());
            addRenderableWidget(Button.builder(colorLabel(t), button -> {
                ChunkFinder.COLOR_OF.put(t, (ChunkFinder.colorIndex(t) + 1) % ChunkFinder.COLORS.length);
                button.setMessage(colorLabel(t));
            }).bounds(width / 2 + 50, y, 104, 18).build());
            y += 20;
        }
        addRenderableWidget(Button.builder(flareLabel(), button -> {
            ChunkFinder.flare = !ChunkFinder.flare;
            button.setMessage(flareLabel());
        }).bounds(width / 2 - 154, y + 4, 152, 20).build());
        addRenderableWidget(Button.builder(Component.literal("Gotowe"), b -> onClose())
            .bounds(width / 2 + 2, y + 4, 152, 20).build());
    }

    private static Component colorLabel(ChunkFinder.Target t) {
        int i = ChunkFinder.colorIndex(t);
        return Component.literal(ChunkFinder.COLOR_NAMES[i]).withColor(ChunkFinder.COLORS[i]);
    }

    private static Component flareLabel() {
        return Component.literal("Flara: " + (ChunkFinder.flare ? "WL" : "WYL"));
    }

    private static Component label(ChunkFinder.Target t) {
        return Component.literal((ChunkFinder.SELECTED.contains(t) ? "[X] " : "[ ] ") + t.name());
    }

    @Override
    public void render(net.minecraft.client.gui.GuiGraphics graphics, int mouseX, int mouseY, float delta) {
        super.render(graphics, mouseX, mouseY, delta);
        graphics.drawCenteredString(font, title, width / 2, 18, 0xFFFFFFFF);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
