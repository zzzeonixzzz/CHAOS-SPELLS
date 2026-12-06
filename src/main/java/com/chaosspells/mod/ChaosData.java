
package com.chaosspells.mod;

import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.Identifier;

public record ChaosData(int secondsLeft, String lastEvent)
        implements CustomPacketPayload {

    public static final Type<ChaosData> TYPE =
            new Type<>(Identifier.fromNamespaceAndPath(
                    "chaos_spells", "chaos_data"));

    public static final StreamCodec<
            net.minecraft.network.RegistryFriendlyByteBuf,
            ChaosData> CODEC =
            StreamCodec.composite(
                    ByteBufCodecs.VAR_INT,
                    ChaosData::secondsLeft,
                    ByteBufCodecs.STRING_UTF8,
                    ChaosData::lastEvent,
                    ChaosData::new
            );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
