package com.sevensins.cosmetics.net;

import com.sevensins.cosmetics.SevenSinsCosmetics;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.Identifier;
import net.minecraft.util.Uuids;

import java.util.UUID;

/** All network payloads for 7Sins Cosmetics. */
public final class Payloads {
    private Payloads() {}

    private static <T extends CustomPayload> CustomPayload.Id<T> id(String path) {
        return new CustomPayload.Id<>(Identifier.of(SevenSinsCosmetics.MOD_ID, path));
    }

    /** Client -> Server: "this is what I have equipped". Empty string = nothing. */
    public record EquipC2S(String hat, String anim) implements CustomPayload {
        public static final Id<EquipC2S> ID = id("equip");
        public static final PacketCodec<RegistryByteBuf, EquipC2S> CODEC = PacketCodec.tuple(
                PacketCodecs.STRING, EquipC2S::hat,
                PacketCodecs.STRING, EquipC2S::anim,
                EquipC2S::new);

        @Override
        public Id<? extends CustomPayload> getId() {
            return ID;
        }
    }

    /** Server -> Client: loadout of one player (broadcast to everyone). */
    public record LoadoutS2C(UUID player, String hat, String anim) implements CustomPayload {
        public static final Id<LoadoutS2C> ID = id("loadout");
        public static final PacketCodec<RegistryByteBuf, LoadoutS2C> CODEC = PacketCodec.tuple(
                Uuids.PACKET_CODEC, LoadoutS2C::player,
                PacketCodecs.STRING, LoadoutS2C::hat,
                PacketCodecs.STRING, LoadoutS2C::anim,
                LoadoutS2C::new);

        @Override
        public Id<? extends CustomPayload> getId() {
            return ID;
        }
    }

    /** Server -> Client: play a kill/death animation at a position. */
    public record DeathFxS2C(UUID victim, String anim, double x, double y, double z, float yaw)
            implements CustomPayload {
        public static final Id<DeathFxS2C> ID = id("death_fx");
        public static final PacketCodec<RegistryByteBuf, DeathFxS2C> CODEC = PacketCodec.tuple(
                Uuids.PACKET_CODEC, DeathFxS2C::victim,
                PacketCodecs.STRING, DeathFxS2C::anim,
                PacketCodecs.DOUBLE, DeathFxS2C::x,
                PacketCodecs.DOUBLE, DeathFxS2C::y,
                PacketCodecs.DOUBLE, DeathFxS2C::z,
                PacketCodecs.FLOAT, DeathFxS2C::yaw,
                DeathFxS2C::new);

        @Override
        public Id<? extends CustomPayload> getId() {
            return ID;
        }
    }
}
