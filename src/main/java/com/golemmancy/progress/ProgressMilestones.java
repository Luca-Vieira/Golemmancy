package com.golemmancy.progress;

import com.golemmancy.registry.ModBlocks;
import com.golemmancy.registry.ModItems;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Supplier;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ItemLike;

/**
 * Pontos de progresso da aba "Progresso" do Livro (decidido em 31/12/2026): objetivos agrupados por era, que se
 * marcam sozinhos quando acontecem e mostram o próximo passo. Não dão recompensa; servem para guiar.
 *
 * <p>Cada objetivo tem um <b>gatilho</b>: {@code golem:<entidade>}, {@code structure:<controlador>},
 * {@code part:<item>}, {@code research} (primeira pesquisa) ou {@code mother_defeated}.
 */
public final class ProgressMilestones {
    public record Milestone(String id, int era, int col, List<String> prereqs, Supplier<? extends ItemLike> icon,
                            String trigger) {
        public Component title() {
            return Component.translatable("golemmancy.progress." + id);
        }

        public Component hint() {
            return Component.translatable("golemmancy.progress." + id + ".hint");
        }

        public ItemStack iconStack() {
            return new ItemStack(icon.get());
        }

        public boolean isAvailable(Set<String> done) {
            for (String p : prereqs) if (!done.contains(p)) return false;
            return true;
        }
    }

    /** As eras na ordem (linhas da aba). Nomes em {@code golemmancy.progress.era.<n>}. */
    public static final int ERAS = 7;

    private static List<Milestone> ALL;
    private static Map<String, List<Milestone>> BY_TRIGGER;

    private ProgressMilestones() {}

    private static void ensureInit() {
        if (ALL != null) return;
        List<Milestone> l = new ArrayList<>();
        // Era 1 — Despertar (palha)
        add(l, "straw_golem", 0, 0, List.of(), ModItems.ASSEMBLED_STRAW_GOLEM, "golem:straw_golem");
        add(l, "basket", 0, 1, List.of("straw_golem"), ModItems.BASKET, "part:basket");
        add(l, "planter", 0, 2, List.of("basket"), ModItems.PLANTER, "part:planter");
        add(l, "first_research", 0, 3, List.of("planter"), ModBlocks.RESEARCH_BENCH, "research");
        // Era 2 — Colheita (madeira e lã)
        add(l, "wood_golem", 1, 0, List.of("planter"), ModItems.ASSEMBLED_WOOD_GOLEM, "golem:wood_golem");
        add(l, "golem_axe", 1, 1, List.of("wood_golem"), ModItems.GOLEM_AXE, "part:golem_axe");
        add(l, "wood_processor", 1, 2, List.of("golem_axe"), ModBlocks.WOOD_PROCESSOR, "structure:wood_processor");
        add(l, "wool_golem", 1, 3, List.of("wood_golem"), ModItems.ASSEMBLED_WOOL_GOLEM, "golem:wool_golem");
        add(l, "shelf", 1, 4, List.of("wool_golem"), ModBlocks.SHELF, "structure:shelf");
        // Era 3 — Oficina (argila)
        add(l, "clay_golem", 2, 0, List.of("wood_golem"), ModItems.ASSEMBLED_CLAY_GOLEM, "golem:clay_golem");
        add(l, "great_furnace", 2, 1, List.of("clay_golem"), ModBlocks.GREAT_FURNACE, "structure:great_furnace");
        add(l, "advanced_table", 2, 2, List.of("great_furnace"), ModBlocks.ADVANCED_TABLE, "structure:advanced_table");
        add(l, "power_generator", 2, 3, List.of("clay_golem"), ModBlocks.POWER_GENERATOR, "structure:power_generator");
        add(l, "charging_station", 2, 4, List.of("power_generator"), ModBlocks.CHARGING_STATION, "structure:charging_station");
        add(l, "golem_assembler", 2, 5, List.of("advanced_table"), ModBlocks.GOLEM_ASSEMBLER, "structure:golem_assembler");
        add(l, "brain_cultivator", 2, 6, List.of("advanced_table"), ModBlocks.BRAIN_CULTIVATOR, "structure:brain_cultivator");
        // Era 4 — Corrente (cobre)
        add(l, "copper_golem", 3, 0, List.of("golem_assembler"), ModItems.ASSEMBLED_COPPER_GOLEM, "golem:copper_golem");
        add(l, "juicer", 3, 1, List.of("copper_golem"), ModBlocks.JUICER, "structure:juicer");
        add(l, "fluid_pump", 3, 2, List.of("copper_golem"), ModBlocks.WATER_PUMP, "structure:fluid_pump");
        add(l, "decanter", 3, 3, List.of("juicer"), ModBlocks.DECANTER, "structure:decanter");
        add(l, "electrifier", 3, 4, List.of("copper_golem"), ModBlocks.ELECTRIFIER, "structure:electrifier");
        // Era 5 — Profundezas (pedra)
        add(l, "stone_golem", 4, 0, List.of("copper_golem"), ModItems.ASSEMBLED_STONE_GOLEM, "golem:stone_golem");
        add(l, "basic_miner", 4, 1, List.of("stone_golem"), ModBlocks.BASIC_MINER, "structure:basic_miner");
        add(l, "medium_miner", 4, 2, List.of("basic_miner"), ModBlocks.MEDIUM_MINER, "structure:medium_miner");
        add(l, "aquatic_farm", 4, 3, List.of("stone_golem"), ModBlocks.AQUATIC_FARM, "structure:aquatic_farm");
        add(l, "distant_transport", 4, 4, List.of("stone_golem"), ModBlocks.DISTANT_TRANSPORT, "structure:distant_transport");
        // Era 6 — Indústria (ferro)
        add(l, "iron_golem", 5, 0, List.of("stone_golem"), ModItems.ASSEMBLED_IRON_GOLEM, "golem:iron_golem");
        add(l, "advanced_brain", 5, 1, List.of("iron_golem"), ModItems.ADVANCED_BRAIN, "part:advanced_brain");
        add(l, "advanced_miner", 5, 2, List.of("iron_golem"), ModBlocks.ADVANCED_MINER, "structure:advanced_miner");
        add(l, "mob_trap", 5, 3, List.of("iron_golem"), ModBlocks.MOB_TRAP, "structure:mob_trap");
        add(l, "dimensional_portal", 5, 4, List.of("iron_golem"), ModBlocks.DIMENSIONAL_PORTAL, "structure:dimensional_portal");
        // Fim — a Golem Mãe
        add(l, "mother_assembler", 6, 0, List.of("dimensional_portal", "advanced_brain"), ModBlocks.MOTHER_ASSEMBLER,
                "structure:mother_assembler");
        add(l, "mother_defeated", 6, 1, List.of("mother_assembler"), ModItems.LOVE_FOR_CHILDREN, "mother_defeated");
        ALL = List.copyOf(l);
        Map<String, List<Milestone>> byTrigger = new LinkedHashMap<>();
        for (Milestone m : ALL) byTrigger.computeIfAbsent(m.trigger(), k -> new ArrayList<>()).add(m);
        BY_TRIGGER = byTrigger;
    }

    private static void add(List<Milestone> l, String id, int era, int col, List<String> prereqs,
                            Supplier<? extends ItemLike> icon, String trigger) {
        l.add(new Milestone(id, era, col, prereqs, icon, trigger));
    }

    public static List<Milestone> all() {
        ensureInit();
        return ALL;
    }

    public static List<Milestone> byTrigger(String trigger) {
        ensureInit();
        return BY_TRIGGER.getOrDefault(trigger, List.of());
    }

    public static Milestone byId(String id) {
        for (Milestone m : all()) if (m.id().equals(id)) return m;
        return null;
    }

    /** Variantes da mesma estrutura contam como uma só (os 3 Carregadores, as 3 Bombas). */
    public static String structureTrigger(String controllerPath) {
        if (controllerPath.startsWith("charging_station")) return "structure:charging_station";
        if (controllerPath.endsWith("_pump")) return "structure:fluid_pump";
        return "structure:" + controllerPath;
    }
}
