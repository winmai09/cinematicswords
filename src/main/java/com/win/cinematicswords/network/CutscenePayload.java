package com.win.cinematicswords.network;

import com.win.cinematicswords.CinematicSwordsMod;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.Identifier;

public record CutscenePayload(
        byte action,
        byte swordType,
        int totalTicks,
        int currentTick,
        int phase,
        float arg1,
        float arg2,
        int colorArgb
) implements CustomPayload {
    public static final byte ACTION_START = 0;
    public static final byte ACTION_PHASE = 1;
    public static final byte ACTION_SLASH = 2;
    public static final byte ACTION_FLASH = 3;
    public static final byte ACTION_END = 4;

    public static final byte SWORD_CELESTIAL = 1;
    public static final byte SWORD_CRIMSON = 2;
    public static final byte SWORD_AETHER = 3;
    public static final byte SWORD_DIMENSIONAL = 4;

    public static final CustomPayload.Id<CutscenePayload> ID =
            new CustomPayload.Id<>(Identifier.of(CinematicSwordsMod.MOD_ID, "cutscene"));

    public static final PacketCodec<RegistryByteBuf, CutscenePayload> CODEC =
            PacketCodec.of((value, buf) -> value.write(buf), CutscenePayload::new);

    public CutscenePayload(RegistryByteBuf buf) {
        this(
                buf.readByte(),
                buf.readByte(),
                buf.readInt(),
                buf.readInt(),
                buf.readInt(),
                buf.readFloat(),
                buf.readFloat(),
                buf.readInt()
        );
    }

    public void write(RegistryByteBuf buf) {
        buf.writeByte(this.action);
        buf.writeByte(this.swordType);
        buf.writeInt(this.totalTicks);
        buf.writeInt(this.currentTick);
        buf.writeInt(this.phase);
        buf.writeFloat(this.arg1);
        buf.writeFloat(this.arg2);
        buf.writeInt(this.colorArgb);
    }

    @Override
    public Id<? extends CustomPayload> getId() {
        return ID;
    }
}
