package com.golemmancy.structure.upgrade;

import com.golemmancy.registry.ModBlocks;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ItemLike;

/**
 * Esquema dos upgrades de estrutura (decidido em 31/12/2026): cada upgrade tem um <b>papel fixo</b> e cada estrutura
 * diz quais aceita e o que cada um faz nela.
 *
 * <ul>
 *   <li><b>Manivela:</b> +50% de velocidade (com um golem girando).</li>
 *   <li><b>Energia:</b> +50% de velocidade gastando RF, ou libera receitas que pedem RF.</li>
 *   <li><b>Líquidos:</b> abastece receitas que pedem líquido e dá bônus de produção.</li>
 *   <li><b>Combustão:</b> só combustível.</li>
 *   <li><b>Nether:</b> troca a produção para recursos do Nether.</li>
 * </ul>
 *
 * <p>É a lista mostrada ao jogador (aba de upgrades nas telas e página das estruturas no JEI). A chave é o nome do
 * menu da estrutura (o mesmo para as variantes de uma estrutura, como os 3 Carregadores e as 3 Mineradoras).
 */
public final class UpgradeSchema {
    /** Os papéis possíveis; o texto vem de {@code golemmancy.upgrade.effect.<nome>}. */
    public enum Effect {
        SPEED, ENERGY_SPEED, ENERGY_RECIPES, ENERGY_FUEL, ENERGY_STORE, ENERGY_SOURCE, ENERGY_CROSS_DIM,
        FLUID_RECIPES, FLUID_BONUS, FLUID_FUEL, FLUID_RESERVE, FLUID_VIGOR, FUEL, NETHER;

        public Component text() {
            return Component.translatable("golemmancy.upgrade.effect." + name().toLowerCase(java.util.Locale.ROOT));
        }
    }

    public enum Kind {
        CRANK, ENERGY, FLUID, COMBUSTION, NETHER;

        public ItemStack icon() {
            ItemLike item = switch (this) {
                case CRANK -> ModBlocks.CRANK_UPGRADE.get();
                case ENERGY -> ModBlocks.ENERGY_UPGRADE.get();
                case FLUID -> ModBlocks.FLUID_UPGRADE.get();
                case COMBUSTION -> ModBlocks.COMBUSTION_UPGRADE.get();
                case NETHER -> ModBlocks.NETHER_UPGRADE.get();
            };
            return new ItemStack(item);
        }
    }

    public record Entry(Kind kind, Effect effect) {}

    private static final Map<String, List<Entry>> BY_MENU = new LinkedHashMap<>();

    private static void put(String menu, Entry... entries) {
        BY_MENU.put(menu, List.of(entries));
    }

    private static Entry e(Kind kind, Effect effect) {
        return new Entry(kind, effect);
    }

    static {
        put("great_furnace", e(Kind.CRANK, Effect.SPEED), e(Kind.COMBUSTION, Effect.FUEL),
                e(Kind.FLUID, Effect.FLUID_FUEL), e(Kind.ENERGY, Effect.ENERGY_FUEL));
        put("power_generator", e(Kind.CRANK, Effect.SPEED), e(Kind.ENERGY, Effect.ENERGY_STORE));
        put("charging_station", e(Kind.CRANK, Effect.SPEED), e(Kind.ENERGY, Effect.ENERGY_SPEED));
        put("advanced_table", e(Kind.CRANK, Effect.SPEED), e(Kind.ENERGY, Effect.ENERGY_RECIPES),
                e(Kind.FLUID, Effect.FLUID_RECIPES));
        put("golem_assembler", e(Kind.CRANK, Effect.SPEED), e(Kind.ENERGY, Effect.ENERGY_SPEED),
                e(Kind.FLUID, Effect.FLUID_VIGOR));
        put("brain_cultivator", e(Kind.CRANK, Effect.SPEED), e(Kind.ENERGY, Effect.ENERGY_RECIPES),
                e(Kind.FLUID, Effect.FLUID_RESERVE));
        put("juicer", e(Kind.CRANK, Effect.SPEED), e(Kind.ENERGY, Effect.ENERGY_SPEED), e(Kind.FLUID, Effect.FLUID_RECIPES));
        put("decanter", e(Kind.CRANK, Effect.SPEED), e(Kind.ENERGY, Effect.ENERGY_SPEED), e(Kind.FLUID, Effect.FLUID_RECIPES));
        put("wood_processor", e(Kind.CRANK, Effect.SPEED), e(Kind.ENERGY, Effect.ENERGY_SPEED));
        put("electrifier", e(Kind.CRANK, Effect.SPEED), e(Kind.ENERGY, Effect.ENERGY_SOURCE));
        put("aquatic_farm", e(Kind.CRANK, Effect.SPEED), e(Kind.FLUID, Effect.FLUID_BONUS));
        put("miner", e(Kind.CRANK, Effect.SPEED), e(Kind.ENERGY, Effect.ENERGY_SPEED), e(Kind.FLUID, Effect.FLUID_BONUS),
                e(Kind.NETHER, Effect.NETHER));
        put("fluid_pump", e(Kind.CRANK, Effect.SPEED));
        put("mob_trap", e(Kind.CRANK, Effect.SPEED), e(Kind.ENERGY, Effect.ENERGY_RECIPES), e(Kind.FLUID, Effect.FLUID_RECIPES));
        put("dimensional_portal", e(Kind.CRANK, Effect.SPEED), e(Kind.ENERGY, Effect.ENERGY_RECIPES),
                e(Kind.FLUID, Effect.FLUID_RECIPES));
        put("distant_transport", e(Kind.CRANK, Effect.SPEED), e(Kind.ENERGY, Effect.ENERGY_CROSS_DIM));
        put("mother_assembler", e(Kind.CRANK, Effect.SPEED), e(Kind.ENERGY, Effect.ENERGY_RECIPES),
                e(Kind.FLUID, Effect.FLUID_RECIPES));
    }

    private UpgradeSchema() {}

    /** Upgrades aceitos pela estrutura deste menu (lista vazia se ela não usa upgrades). */
    public static List<Entry> forMenu(String menuPath) {
        return BY_MENU.getOrDefault(menuPath, List.of());
    }

    /** Nome do menu de cada estrutura pelo nome do bloco controlador (as variantes caem no mesmo menu). */
    public static String menuForController(String blockPath) {
        if (blockPath.startsWith("charging_station")) return "charging_station";
        if (blockPath.endsWith("_miner")) return "miner";
        if (blockPath.endsWith("_pump")) return "fluid_pump";
        return blockPath;
    }
}
