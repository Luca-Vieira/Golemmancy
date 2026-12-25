package com.golemmancy.logistics;

import java.util.ArrayList;
import java.util.List;

import javax.annotation.Nullable;

import com.golemmancy.entity.BaseGolem;
import com.golemmancy.entity.WoolGolem;
import com.golemmancy.program.GolemProgram;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.LongArrayTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.block.Block;

/**
 * Retrato das ordens de um golem, usado para copiar e colar configurações pela Batuta (modo Copiar)
 * ou guardar num Cartão de Configuração (§4.6 / D94).
 */
public final class GolemConfig {
    private GolemConfig() {}

    /** Resultado ao aplicar uma configuração: avisa se algo precisou ser cortado pelo limite do golem destino. */
    public record ApplyResult(boolean partial, @Nullable Component warning) {}

    /** Salva as ordens atuais do golem num {@link CustomData} pronto para guardar num item. */
    public static CustomData capture(BaseGolem golem) {
        CompoundTag tag = new CompoundTag();
        HolderLookup.Provider registries = golem.registryAccess();

        List<BlockPos> pickups = golem.getPickupPositions();
        if (!pickups.isEmpty()) tag.put("Pickups", packPosList(pickups));

        List<BlockPos> dropoffs = golem.getDropoffPositions();
        if (!dropoffs.isEmpty()) tag.put("Dropoffs", packPosList(dropoffs));

        tag.putString("Distribution", golem.getDistributionMode().name());
        tag.putInt("PercentProfile", golem.getPercentProfile());

        PointFilter pickupFilter = golem.getFilter(false);
        if (!pickupFilter.isDefault()) tag.put("PickupFilter", pickupFilter.save(registries));
        PointFilter dropoffFilter = golem.getFilter(true);
        if (!dropoffFilter.isDefault()) tag.put("DropoffFilter", dropoffFilter.save(registries));

        if (golem.hasArea()) {
            tag.putLong("AreaCenter", golem.getAreaCenter().asLong());
            tag.putInt("AreaRadius", golem.getAreaRadius());
        }
        if (golem.getChargerPos() != null) {
            tag.putLong("ChargerPos", golem.getChargerPos().asLong());
        }
        if (!golem.getPathBlockId().isEmpty()) {
            tag.putString("PathBlock", golem.getPathBlockId());
        }
        List<BlockPos> waypoints = golem.getWaypoints();
        if (!waypoints.isEmpty()) {
            tag.put("Waypoints", packPosList(waypoints));
        }
        if (golem instanceof WoolGolem wool && wool.getNetworkPos() != null) {
            tag.putLong("NetworkPos", wool.getNetworkPos().asLong());
        }
        if (!golem.getProgram().isEmpty()) {
            tag.put("Program", golem.getProgram().save(registries));
        }
        return CustomData.of(tag);
    }

    /**
     * Aplica a configuração salva em outro golem, respeitando o limite do cérebro e o tipo do golem destino (D94).
     */
    public static ApplyResult apply(CustomData data, BaseGolem target) {
        CompoundTag tag = data.copyTag();
        HolderLookup.Provider registries = target.registryAccess();
        boolean partial = false;
        List<String> skipped = new ArrayList<>();

        target.setStationPos(null);

        List<BlockPos> pickups = unpackPosList(tag, "Pickups");
        List<BlockPos> dropoffs = unpackPosList(tag, "Dropoffs");
        int maxPoints = target.getMaxRoutePoints();
        if (pickups.size() > maxPoints || dropoffs.size() > maxPoints) {
            partial = true;
            skipped.add("pontos>" + maxPoints);
        }
        target.setPickupPositions(pickups);
        target.setDropoffPositions(dropoffs);

        target.setDistributionMode(DistributionMode.byName(tag.getString("Distribution")));
        target.setPercentProfile(tag.getInt("PercentProfile"));

        PointFilter pickupFilter = tag.contains("PickupFilter")
                ? PointFilter.load(tag.getCompound("PickupFilter"), registries) : new PointFilter();
        PointFilter dropoffFilter = tag.contains("DropoffFilter")
                ? PointFilter.load(tag.getCompound("DropoffFilter"), registries) : new PointFilter();
        target.setFilter(false, pickupFilter);
        target.setFilter(true, dropoffFilter);

        if (tag.contains("AreaCenter")) {
            if (target instanceof WoolGolem) {
                partial = true;
                skipped.add("área");
            } else {
                BlockPos center = BlockPos.of(tag.getLong("AreaCenter"));
                int radius = tag.getInt("AreaRadius");
                int maxRadius = target.getMaxAreaRadius();
                if (radius > maxRadius) {
                    radius = maxRadius;
                    partial = true;
                    skipped.add("raio>" + maxRadius);
                }
                target.setArea(center, radius);
            }
        } else if (!(target instanceof WoolGolem)) {
            target.setArea(null, 0);
        }

        target.setChargerPos(tag.contains("ChargerPos") ? BlockPos.of(tag.getLong("ChargerPos")) : null);
        target.setPathBlockId(tag.getString("PathBlock"));
        target.setWaypoints(unpackPosList(tag, "Waypoints"));

        if (tag.contains("NetworkPos")) {
            if (target instanceof WoolGolem wool) {
                wool.setNetworkPos(BlockPos.of(tag.getLong("NetworkPos")));
            } else {
                partial = true;
                skipped.add("rede");
            }
        } else if (target instanceof WoolGolem wool) {
            wool.setNetworkPos(null);
        }

        if (tag.contains("Program")) {
            if (target.getBrainTier() >= 2) {
                target.setProgram(GolemProgram.load(tag.getCompound("Program"), registries));
            } else {
                partial = true;
                skipped.add("programa (Cérebro Avançado)");
            }
        } else {
            target.setProgram(new GolemProgram());
        }

        Component warning = partial
                ? Component.translatable("golemmancy.message.config_pasted_partial", target.getDisplayName(),
                        String.join(", ", skipped)).withStyle(ChatFormatting.YELLOW)
                : null;
        return new ApplyResult(partial, warning);
    }

    /** Adiciona linhas de resumo da configuração na tooltip da Batuta ou do Cartão. */
    public static void appendSummaryTooltip(CustomData data, List<Component> tooltip) {
        CompoundTag tag = data.copyTag();
        int pickups = tag.contains("Pickups", Tag.TAG_LONG_ARRAY) ? tag.getLongArray("Pickups").length : 0;
        int dropoffs = tag.contains("Dropoffs", Tag.TAG_LONG_ARRAY) ? tag.getLongArray("Dropoffs").length : 0;
        DistributionMode dist = DistributionMode.byName(tag.getString("Distribution"));
        tooltip.add(Component.translatable("golemmancy.tooltip.config_points", pickups, dropoffs, dist.label())
                .withStyle(ChatFormatting.AQUA));
        if (tag.contains("AreaCenter")) {
            int r = tag.getInt("AreaRadius");
            int side = r * 2 + 1;
            tooltip.add(Component.translatable("golemmancy.tooltip.config_area", side, side)
                    .withStyle(ChatFormatting.GREEN));
        }
        String pathId = tag.getString("PathBlock");
        if (!pathId.isEmpty()) {
            ResourceLocation rl = ResourceLocation.tryParse(pathId);
            Block block = rl == null ? null : BuiltInRegistries.BLOCK.getOptional(rl).orElse(null);
            if (block != null) {
                tooltip.add(Component.translatable("golemmancy.tooltip.config_path", block.getName())
                        .withStyle(ChatFormatting.GRAY));
            }
        }
    }

    private static LongArrayTag packPosList(List<BlockPos> list) {
        long[] arr = new long[list.size()];
        for (int i = 0; i < list.size(); i++) arr[i] = list.get(i).asLong();
        return new LongArrayTag(arr);
    }

    private static List<BlockPos> unpackPosList(CompoundTag tag, String key) {
        if (!tag.contains(key, Tag.TAG_LONG_ARRAY)) return List.of();
        long[] arr = tag.getLongArray(key);
        List<BlockPos> list = new ArrayList<>(arr.length);
        for (long packed : arr) list.add(BlockPos.of(packed));
        return list;
    }
}
