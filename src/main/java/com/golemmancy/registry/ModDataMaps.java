package com.golemmancy.registry;

import java.util.Map;

import com.golemmancy.Golemmancy;
import com.golemmancy.item.GolemPartItem;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.neoforged.neoforge.registries.datamaps.DataMapType;
import net.neoforged.neoforge.registries.datamaps.RegisterDataMapTypesEvent;

/**
 * Números do mod em "mapas de dados" do NeoForge: arquivos em {@code data/golemmancy/data_maps/...}, que um datapack
 * pode mudar sem tocar no código. São mandados ao cliente (telas e dicas mostram os mesmos números).
 */
public final class ModDataMaps {
    private ModDataMaps() {}

    /** Números de cada peça: {@code data_maps/item/part_stats.json}. */
    public static final Codec<GolemPartItem.Stats> PART_STATS_CODEC = RecordCodecBuilder.create(i -> i.group(
            Codec.INT.optionalFieldOf("brain_tier", GolemPartItem.NOT_A_BRAIN).forGetter(GolemPartItem.Stats::brainTier),
            Codec.INT.optionalFieldOf("carry", 0).forGetter(GolemPartItem.Stats::carryBonus),
            Codec.INT.optionalFieldOf("armor", 0).forGetter(GolemPartItem.Stats::armor),
            Codec.INT.optionalFieldOf("wind", 0).forGetter(GolemPartItem.Stats::windBonus),
            Codec.INT.optionalFieldOf("inventory", 0).forGetter(GolemPartItem.Stats::inventory)
    ).apply(i, GolemPartItem.Stats::new));

    public static final DataMapType<Item, GolemPartItem.Stats> PART_STATS = DataMapType
            .builder(Golemmancy.id("part_stats"), Registries.ITEM, PART_STATS_CODEC)
            .synced(PART_STATS_CODEC, false)
            .build();

    /**
     * Quanto mais rápido cada golem opera cada estrutura (multiplicador, 1 = normal), pelo id do controlador:
     * {@code data_maps/entity_type/station_speed.json}. Ex.: golem de cobre no Eletrificador, 1.25.
     */
    public static final Codec<Map<ResourceLocation, Float>> STATION_SPEED_CODEC =
            Codec.unboundedMap(ResourceLocation.CODEC, Codec.FLOAT);

    public static final DataMapType<EntityType<?>, Map<ResourceLocation, Float>> STATION_SPEED = DataMapType
            .builder(Golemmancy.id("station_speed"), Registries.ENTITY_TYPE, STATION_SPEED_CODEC)
            .synced(STATION_SPEED_CODEC, false)
            .build();

    /**
     * Multiplicadores gerais de cada golem: {@code data_maps/entity_type/golem_speed.json}. {@code station}: todas as
     * estruturas; {@code fluid_station}: bombas e estruturas de líquidos; {@code miner}: Mineradoras; {@code combat}:
     * dano em combate. Ausente = 1.
     */
    public record GolemSpeed(float station, float fluidStation, float miner, float combat) {
        public static final GolemSpeed NONE = new GolemSpeed(1F, 1F, 1F, 1F);
    }

    public static final Codec<GolemSpeed> GOLEM_SPEED_CODEC = RecordCodecBuilder.create(i -> i.group(
            Codec.FLOAT.optionalFieldOf("station", 1F).forGetter(GolemSpeed::station),
            Codec.FLOAT.optionalFieldOf("fluid_station", 1F).forGetter(GolemSpeed::fluidStation),
            Codec.FLOAT.optionalFieldOf("miner", 1F).forGetter(GolemSpeed::miner),
            Codec.FLOAT.optionalFieldOf("combat", 1F).forGetter(GolemSpeed::combat)
    ).apply(i, GolemSpeed::new));

    public static final DataMapType<EntityType<?>, GolemSpeed> GOLEM_SPEED = DataMapType
            .builder(Golemmancy.id("golem_speed"), Registries.ENTITY_TYPE, GOLEM_SPEED_CODEC)
            .synced(GOLEM_SPEED_CODEC, false)
            .build();

    public static GolemSpeed golemSpeed(EntityType<?> golem) {
        GolemSpeed s = BuiltInRegistries.ENTITY_TYPE.wrapAsHolder(golem).getData(GOLEM_SPEED);
        return s == null ? GolemSpeed.NONE : s;
    }

    /**
     * Itens que consertam cada golem e quanto de vida cada um devolve:
     * {@code data_maps/entity_type/golem_repair.json}. Ex.: trigo cura 4 no golem de palha.
     */
    public record RepairEntry(net.minecraft.world.item.crafting.Ingredient ingredient, float amount) {}

    public static final Codec<java.util.List<RepairEntry>> GOLEM_REPAIR_CODEC = RecordCodecBuilder.<RepairEntry>create(i -> i.group(
            net.minecraft.world.item.crafting.Ingredient.CODEC_NONEMPTY.fieldOf("ingredient").forGetter(RepairEntry::ingredient),
            Codec.FLOAT.fieldOf("amount").forGetter(RepairEntry::amount)
    ).apply(i, RepairEntry::new)).listOf();

    public static final DataMapType<EntityType<?>, java.util.List<RepairEntry>> GOLEM_REPAIR = DataMapType
            .builder(Golemmancy.id("golem_repair"), Registries.ENTITY_TYPE, GOLEM_REPAIR_CODEC)
            .synced(GOLEM_REPAIR_CODEC, false)
            .build();

    /** Quanto {@code stack} conserta neste golem (0 se não serve). */
    public static float repairAmount(EntityType<?> golem, net.minecraft.world.item.ItemStack stack) {
        if (stack.isEmpty()) return 0F;
        java.util.List<RepairEntry> list = BuiltInRegistries.ENTITY_TYPE.wrapAsHolder(golem).getData(GOLEM_REPAIR);
        if (list == null) return 0F;
        for (RepairEntry e : list) if (e.ingredient().test(stack)) return e.amount();
        return 0F;
    }

    /** Este item conserta algum golem? (Porto do Carregador e telas.) */
    public static boolean repairsAnyGolem(net.minecraft.world.item.ItemStack stack) {
        if (stack.isEmpty()) return false;
        for (java.util.List<RepairEntry> list : BuiltInRegistries.ENTITY_TYPE.getDataMap(GOLEM_REPAIR).values()) {
            for (RepairEntry e : list) if (e.ingredient().test(stack)) return true;
        }
        return false;
    }

    public static void register(RegisterDataMapTypesEvent event) {
        event.register(PART_STATS);
        event.register(STATION_SPEED);
        event.register(GOLEM_SPEED);
        event.register(GOLEM_REPAIR);
    }

    /** Multiplicador de velocidade do golem nesta estrutura (1 se os dados não disserem nada). */
    public static float stationSpeed(EntityType<?> golem, Block controller) {
        Map<ResourceLocation, Float> map = BuiltInRegistries.ENTITY_TYPE.wrapAsHolder(golem).getData(STATION_SPEED);
        if (map == null) return 1.0F;
        Float v = map.get(BuiltInRegistries.BLOCK.getKey(controller));
        return v == null ? 1.0F : v;
    }
}
