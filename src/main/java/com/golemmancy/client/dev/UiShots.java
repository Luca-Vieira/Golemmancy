package com.golemmancy.client.dev;

import com.golemmancy.Golemmancy;
import com.golemmancy.client.screen.ResearchBookScreen;
import io.netty.buffer.Unpooled;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.MenuType;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.common.extensions.IMenuTypeExtension;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

/**
 * Ferramenta de desenvolvimento: fotografa todas as telas do mod (e as páginas do JEI) sem ninguém jogar.
 *
 * <p>Ligada só com {@code .\gradlew.bat runClient -Puishots}: entra sozinha no mundo de teste, abre cada
 * tela com dados vazios, salva {@code run/screenshots/ui/<nome>.png} e fecha o jogo. Assim o agente vê
 * o visual das telas sem precisar da tela do autor. Fora desse modo nada aqui é registrado.
 */
public final class UiShots {
    private static final int WAIT_TICKS = 6;

    private record Shot(String name, Supplier<Screen> screen) {}

    private static final List<Shot> SHOTS = new ArrayList<>();
    private static int index = -1;
    private static int timer;
    private static boolean worldRequested;
    private static int worldTicks;

    private UiShots() {}

    public static void registerIfEnabled() {
        if (System.getProperty("golemmancy.uishots") != null) {
            NeoForge.EVENT_BUS.addListener(UiShots::onTick);
        }
    }

    private static void onTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null) {
            if (!worldRequested && mc.screen instanceof TitleScreen) {
                worldRequested = true;
                mc.createWorldOpenFlows().openWorld(System.getProperty("golemmancy.uishots.world", "modTest"), () -> {});
            }
            return;
        }
        // Espera o mundo assentar antes da primeira foto.
        if (worldTicks++ < 60) return;
        if (index < 0) {
            mc.getWindow().setWindowed(1440, 900);
            mc.options.guiScale().set(3);
            mc.resizeDisplay();
            buildList(mc);
            new java.io.File(mc.gameDirectory, "screenshots/ui").mkdirs();
            index = 0;
            timer = 0;
            open(mc);
            return;
        }
        if (++timer < WAIT_TICKS) return;
        Shot shot = SHOTS.get(index);
        Screenshot.grab(mc.gameDirectory, "ui/" + shot.name() + ".png", mc.getMainRenderTarget(), msg -> {});
        index++;
        timer = 0;
        if (index >= SHOTS.size()) {
            mc.setScreen(null);
            Golemmancy.LOGGER.info("[uishots] {} telas fotografadas", SHOTS.size());
            mc.stop();
            return;
        }
        open(mc);
    }

    private static void open(Minecraft mc) {
        Shot shot = SHOTS.get(index);
        try {
            mc.setScreen(shot.screen().get());
        } catch (RuntimeException e) {
            Golemmancy.LOGGER.warn("[uishots] {} não abriu: {}", shot.name(), e.toString());
            mc.setScreen(null);
        }
    }

    private static void buildList(Minecraft mc) {
        SHOTS.clear();
        for (MenuType<?> type : BuiltInRegistries.MENU) {
            ResourceLocation id = BuiltInRegistries.MENU.getKey(type);
            if (id == null || !id.getNamespace().equals(Golemmancy.MODID)) continue;
            SHOTS.add(new Shot("screen_" + id.getPath(), () -> menuScreen(mc, type, id)));
        }
        SHOTS.add(new Shot("screen_research_book", ResearchBookScreen::new));
        // Telas do desenvolvedor: uma foto por aba de valores e por aba de receitas (com uma receita aberta).
        java.util.LinkedHashSet<String> cats = new java.util.LinkedHashSet<>();
        for (var e : com.golemmancy.dev.DevValues.entries()) cats.add(e.category());
        for (String cat : cats) {
            SHOTS.add(new Shot("dev_values_" + cat.replace('.', '_'), () -> {
                DevValuesScreen s = new DevValuesScreen(new com.golemmancy.network.DevOpenPayload(
                        com.golemmancy.dev.DevValues.entries(), java.util.Map.of(), ""));
                s.selectCategory(cat);
                return s;
            }));
        }
        for (DevRecipeModel.Tab tab : DevRecipeModel.Tab.values()) {
            SHOTS.add(new Shot("dev_recipes_" + tab.key, () -> DevRecipesScreen.forShot(tab)));
        }
        SHOTS.add(new Shot("dev_recipes_new", () -> DevRecipesScreen.forShot(null)));
        for (com.golemmancy.dev.DevData.Tab tab : com.golemmancy.dev.DevData.Tab.values()) {
            SHOTS.add(new Shot("dev_data_" + tab.key, () -> DevDataScreen.forShot(tab)));
        }
        if (ModList.get().isLoaded("jei")) {
            JeiShots.addTo(SHOTS_ADDER);
        }
        String only = System.getProperty("golemmancy.uishots", "");
        if (!only.isBlank() && !only.equals("true")) {
            SHOTS.removeIf(shot -> !shot.name().startsWith(only));
        }
    }

    /** Usado pelo {@link JeiShots} para acrescentar fotos sem depender do JEI aqui. */
    static final java.util.function.BiConsumer<String, Supplier<Screen>> SHOTS_ADDER =
            (name, screen) -> SHOTS.add(new Shot(name, screen));

    @SuppressWarnings({"unchecked", "rawtypes"})
    private static <T extends AbstractContainerMenu> Screen menuScreen(Minecraft mc, MenuType<T> type, ResourceLocation id) {
        // Dados de abertura todos zerados: posição (0,0,0), números 0, textos vazios.
        RegistryFriendlyByteBuf buf = new RegistryFriendlyByteBuf(Unpooled.wrappedBuffer(new byte[512]), mc.level.registryAccess());
        T menu = type instanceof IMenuTypeExtension<?> ext
                ? ((IMenuTypeExtension<T>) ext).create(1, mc.player.getInventory(), buf)
                : type.create(1, mc.player.getInventory());
        MenuScreens.ScreenConstructor constructor = MenuScreens.getScreenFactory(type)
                .orElseThrow(() -> new IllegalStateException("sem tela para " + id));
        // Título como o jogo mostraria: o nome do bloco/item com o mesmo nome do menu, quando houver.
        var item = BuiltInRegistries.ITEM.get(id);
        Component title = item != net.minecraft.world.item.Items.AIR ? item.getDescription() : Component.literal(id.getPath());
        Screen screen = constructor.create(menu, mc.player.getInventory(), title);
        mc.player.containerMenu = menu;
        return screen;
    }
}
