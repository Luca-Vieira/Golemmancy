package com.golemmancy.network;

import com.golemmancy.Golemmancy;
import com.golemmancy.entity.BaseGolem;
import com.golemmancy.program.GolemProgram;
import com.golemmancy.program.GolemProgramMenu;

import io.netty.buffer.ByteBuf;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;

/** Cliente → servidor: atualiza o programa avançado do golem aberto em {@link GolemProgramMenu}. */
public record ProgramEditPayload(int containerId, CompoundTag programTag) implements CustomPacketPayload {
    public static final Type<ProgramEditPayload> TYPE = new Type<>(Golemmancy.id("program_edit"));

    public static final StreamCodec<ByteBuf, ProgramEditPayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, ProgramEditPayload::containerId,
            ByteBufCodecs.COMPOUND_TAG, ProgramEditPayload::programTag,
            ProgramEditPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(ProgramEditPayload payload, ServerPlayer player) {
        if (!(player.containerMenu instanceof GolemProgramMenu menu)
                || menu.containerId != payload.containerId()
                || !menu.stillValid(player)) {
            return;
        }
        BaseGolem golem = menu.getGolem();
        if (golem == null || golem.getBrainTier() < 2) return;
        GolemProgram updated = GolemProgram.load(payload.programTag(), player.registryAccess());
        // Preserva o Armário de Peças salvo no servidor caso não tenha vindo alterado.
        if (updated.wardrobePos() == null && golem.getWardrobePos() != null) {
            updated.setWardrobePos(golem.getWardrobePos());
        }
        golem.setProgram(updated);
    }
}
