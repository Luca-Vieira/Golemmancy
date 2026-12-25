package com.golemmancy.network;

import com.golemmancy.Golemmancy;
import com.golemmancy.entity.BaseGolem;
import com.golemmancy.menu.GolemPartsMenu;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;

/**
 * Cliente → servidor: altera configurações rápidas na tela de peças do golem
 * (ação 0 = alternar modo de distribuição; ação 1 = definir/limpar bloco de caminho;
 * ação 2 = definir/limpar nome customizado).
 */
public record GolemSettingsPayload(int containerId, int action, String value) implements CustomPacketPayload {
    public static final int ACTION_CYCLE_DISTRIBUTION = 0;
    public static final int ACTION_SET_PATH_BLOCK = 1;
    public static final int ACTION_SET_NAME = 2;
    public static final int ACTION_OPEN_PROGRAM = 3;
    public static final int ACTION_CYCLE_PERCENT_PROFILE = 4;
    public static final int ACTION_SET_DISTRIBUTION = 5;

    public static final Type<GolemSettingsPayload> TYPE = new Type<>(Golemmancy.id("golem_settings"));

    public static final StreamCodec<ByteBuf, GolemSettingsPayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, GolemSettingsPayload::containerId,
            ByteBufCodecs.VAR_INT, GolemSettingsPayload::action,
            ByteBufCodecs.STRING_UTF8, GolemSettingsPayload::value,
            GolemSettingsPayload::new);

    @Override
    public Type<GolemSettingsPayload> type() {
        return TYPE;
    }

    public static void handle(GolemSettingsPayload payload, ServerPlayer player) {
        if (!(player.containerMenu instanceof GolemPartsMenu menu) || menu.containerId != payload.containerId()
                || !menu.stillValid(player)) {
            return;
        }
        BaseGolem golem = menu.getGolem();
        if (golem == null) return;
        if (payload.action() == ACTION_CYCLE_DISTRIBUTION) {
            golem.cycleDistributionMode();
        } else if (payload.action() == ACTION_SET_PATH_BLOCK) {
            golem.setPathBlockId(payload.value());
        } else if (payload.action() == ACTION_SET_NAME) {
            golem.applyCustomName(payload.value());
        } else if (payload.action() == ACTION_OPEN_PROGRAM) {
            golem.openProgramMenu(player);
        } else if (payload.action() == ACTION_CYCLE_PERCENT_PROFILE) {
            golem.cyclePercentProfile();
        } else if (payload.action() == ACTION_SET_DISTRIBUTION) {
            String[] parts = payload.value().split(":", 2);
            try {
                int modeId = Integer.parseInt(parts[0]);
                golem.setDistributionMode(com.golemmancy.logistics.DistributionMode.byId(modeId));
                if (parts.length > 1) {
                    golem.setPercentProfile(Integer.parseInt(parts[1]));
                }
            } catch (NumberFormatException ignored) {
            }
        }
    }
}
