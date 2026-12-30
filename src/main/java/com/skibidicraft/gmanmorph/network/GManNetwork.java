package com.skibidicraft.gmanmorph.network;

import com.skibidicraft.gmanmorph.GManMorphMod;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.simple.SimpleChannel;

import java.util.Optional;

public final class GManNetwork {
    private static final String PROTOCOL = "2";
    public static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
            new ResourceLocation(GManMorphMod.MOD_ID, "main"),
            () -> PROTOCOL,
            PROTOCOL::equals,
            PROTOCOL::equals
    );

    private static int nextId = 0;

    private GManNetwork() {}

    public static void register() {
        CHANNEL.registerMessage(nextId++, C2SMorphActionPacket.class,
                C2SMorphActionPacket::encode, C2SMorphActionPacket::decode,
                C2SMorphActionPacket::handle, Optional.of(NetworkDirection.PLAY_TO_SERVER));

        CHANNEL.registerMessage(nextId++, C2SAbilityPacket.class,
                C2SAbilityPacket::encode, C2SAbilityPacket::decode,
                C2SAbilityPacket::handle, Optional.of(NetworkDirection.PLAY_TO_SERVER));

        CHANNEL.registerMessage(nextId++, S2CSyncMorphPacket.class,
                S2CSyncMorphPacket::encode, S2CSyncMorphPacket::decode,
                S2CSyncMorphPacket::handle, Optional.of(NetworkDirection.PLAY_TO_CLIENT));

        CHANNEL.registerMessage(nextId++, S2COpenMenuPacket.class,
                S2COpenMenuPacket::encode, S2COpenMenuPacket::decode,
                S2COpenMenuPacket::handle, Optional.of(NetworkDirection.PLAY_TO_CLIENT));

        CHANNEL.registerMessage(nextId++, S2CSpawnEffectPacket.class,
                S2CSpawnEffectPacket::encode, S2CSpawnEffectPacket::decode,
                S2CSpawnEffectPacket::handle, Optional.of(NetworkDirection.PLAY_TO_CLIENT));

        CHANNEL.registerMessage(nextId++, S2CScreenShakePacket.class,
                S2CScreenShakePacket::encode, S2CScreenShakePacket::decode,
                S2CScreenShakePacket::handle, Optional.of(NetworkDirection.PLAY_TO_CLIENT));

        CHANNEL.registerMessage(nextId++, S2COpenDirectorPacket.class,
                S2COpenDirectorPacket::encode, S2COpenDirectorPacket::decode,
                S2COpenDirectorPacket::handle, Optional.of(NetworkDirection.PLAY_TO_CLIENT));

        CHANNEL.registerMessage(nextId++, C2SDirectorActionPacket.class,
                C2SDirectorActionPacket::encode, C2SDirectorActionPacket::decode,
                C2SDirectorActionPacket::handle, Optional.of(NetworkDirection.PLAY_TO_SERVER));

        CHANNEL.registerMessage(nextId++, S2CSyncLocationsPacket.class,
                S2CSyncLocationsPacket::encode, S2CSyncLocationsPacket::decode,
                S2CSyncLocationsPacket::handle, Optional.of(NetworkDirection.PLAY_TO_CLIENT));

        CHANNEL.registerMessage(nextId++, S2COpenNukeConsolePacket.class,
                S2COpenNukeConsolePacket::encode, S2COpenNukeConsolePacket::decode,
                S2COpenNukeConsolePacket::handle, Optional.of(NetworkDirection.PLAY_TO_CLIENT));

        CHANNEL.registerMessage(nextId++, C2SNukeActionPacket.class,
                C2SNukeActionPacket::encode, C2SNukeActionPacket::decode,
                C2SNukeActionPacket::handle, Optional.of(NetworkDirection.PLAY_TO_SERVER));

        CHANNEL.registerMessage(nextId++, S2CSyncSiegePacket.class,
                S2CSyncSiegePacket::encode, S2CSyncSiegePacket::decode,
                S2CSyncSiegePacket::handle, Optional.of(NetworkDirection.PLAY_TO_CLIENT));

        CHANNEL.registerMessage(nextId++, S2CSetupPacket.class,
                S2CSetupPacket::encode, S2CSetupPacket::decode,
                S2CSetupPacket::handle, Optional.of(NetworkDirection.PLAY_TO_CLIENT));

        CHANNEL.registerMessage(nextId++, S2CPiecePacket.class,
                S2CPiecePacket::encode, S2CPiecePacket::decode,
                S2CPiecePacket::handle, Optional.of(NetworkDirection.PLAY_TO_CLIENT));
    }
}
