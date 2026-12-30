package pl.chunkfinder;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandManager;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.core.particles.DustParticleOptions;
import org.lwjgl.glfw.GLFW;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;

import java.util.*;

public class ChunkFinder implements ClientModInitializer {
    public record Target(String name, List<Block> blocks) {}
    public record Hit(int count, int x, int y, int z) {}

    public static final List<Target> TARGETS = List.of(
        new Target("Portal frame (End)", List.of(Blocks.END_PORTAL_FRAME)),
        new Target("Spawner", List.of(Blocks.SPAWNER)),
        new Target("Skrzynie", List.of(Blocks.CHEST, Blocks.TRAPPED_CHEST)),
        new Target("Ender chest", List.of(Blocks.ENDER_CHEST)),
        new Target("Diamenty", List.of(Blocks.DIAMOND_ORE, Blocks.DEEPSLATE_DIAMOND_ORE)),
        new Target("Ancient debris", List.of(Blocks.ANCIENT_DEBRIS)),
        new Target("Portal do Netheru", List.of(Blocks.NETHER_PORTAL)),
        new Target("Beacon", List.of(Blocks.BEACON))
    );
    public static final Set<Target> SELECTED = new LinkedHashSet<>();

    public static final String[] COLOR_NAMES = {"Czerwony", "Zielony", "Niebieski", "Zolty", "Fioletowy", "Cyjan", "Pomaranczowy", "Bialy"};
    public static final int[] COLORS = {0xFF3333, 0x33FF33, 0x3366FF, 0xFFFF33, 0xCC33FF, 0x33FFFF, 0xFF9933, 0xFFFFFF};
    public static final Map<Target, Integer> COLOR_OF = new HashMap<>();
    public static boolean flare = true;

    public static int colorIndex(Target t) {
        return COLOR_OF.getOrDefault(t, TARGETS.indexOf(t) % COLORS.length);
    }

    private boolean openMenu;
    private boolean wasDown;
    private int ticks;

    @Override
    public void onInitializeClient() {
        ClientCommandRegistrationCallback.EVENT.register((dispatcher, access) ->
            dispatcher.register(ClientCommandManager.literal("chunkfinder").executes(ctx -> {
                openMenu = true;
                return 1;
            })));

        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            boolean down = GLFW.glfwGetKey(GLFW.glfwGetCurrentContext(), GLFW.GLFW_KEY_M) == GLFW.GLFW_PRESS;
            if (down && !wasDown && mc.screen == null && mc.player != null) openMenu = true;
            wasDown = down;

            if (openMenu) {
                openMenu = false;
                mc.setScreen(new MenuScreen());
            }
            if (++ticks % 10 != 0 || mc.player == null || mc.level == null
                    || mc.screen != null || SELECTED.isEmpty()) return;
            Map<Target, Hit> found = scan(mc);
            MutableComponent text = Component.literal("");
            ChunkPos pos = mc.player.chunkPosition();
            text.append("Chunk " + pos.x + ", " + pos.z + ": ");
            found.forEach((t, h) -> {
                int color = COLORS[colorIndex(t)];
                text.append(Component.literal(describe(t, h) + "  ").withColor(color));
                if (flare && h != null) beam(mc, h, color);
            });
            mc.player.displayClientMessage(text, true);
        });
    }

    /** Slup czasteczek od znalezionego bloku az do gory swiata. */
    private static void beam(Minecraft mc, Hit h, int color) {
        DustParticleOptions dust = new DustParticleOptions(color, 2.0f);
        int top = Math.max(320, mc.player.getBlockY() + 40);
        for (int y = h.y() + 1; y < top; y++) {
            mc.level.addParticle(dust, true, true, h.x() + 0.5, y + 0.5, h.z() + 0.5, 0, 0, 0);
        }
    }

    public static String describe(Target t, Hit h) {
        if (h == null) return t.name() + ": brak";
        return t.name() + ": " + h.count() + " (np. " + h.x() + " " + h.y() + " " + h.z() + ")";
    }

    /** Przeszukuje caly slup chunka, na ktorym stoi gracz. */
    public static Map<Target, Hit> scan(Minecraft mc) {
        Map<Target, Hit> result = new LinkedHashMap<>();
        SELECTED.forEach(t -> result.put(t, null));
        ChunkPos pos = mc.player.chunkPosition();
        LevelChunk chunk = mc.level.getChunk(pos.x, pos.z);
        LevelChunkSection[] sections = chunk.getSections();
        for (int i = 0; i < sections.length; i++) {
            if (sections[i].hasOnlyAir()) continue;
            for (int x = 0; x < 16; x++)
            for (int y = 0; y < 16; y++)
            for (int z = 0; z < 16; z++) {
                BlockState state = sections[i].getBlockState(x, y, z);
                for (Target t : SELECTED) {
                    if (!t.blocks().contains(state.getBlock())) continue;
                    Hit old = result.get(t);
                    result.put(t, old == null
                        ? new Hit(1, pos.getMinBlockX() + x, chunk.getMinY() + i * 16 + y, pos.getMinBlockZ() + z)
                        : new Hit(old.count() + 1, old.x(), old.y(), old.z()));
                }
            }
        }
        return result;
    }
}
