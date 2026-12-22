package dev.codexforknowledge.gametest;

import com.mojang.authlib.GameProfile;
import io.netty.channel.embedded.EmbeddedChannel;
import java.util.UUID;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.CommonListenerCookie;
import net.neoforged.neoforge.network.registration.NetworkRegistry;

/**
 * Mock server players whose connection has negotiated every mod network channel. Vanilla's
 * {@code GameTestHelper.makeMockServerPlayerInLevel} skips that, so any mod that syncs to players on join or on
 * change (AStages, NeoForge attachment sync) throws "Payload ... may not be sent to the client".
 * Same construction as vanilla, plus {@link NetworkRegistry#configureMockConnection} before the player joins.
 */
public final class TestPlayers {
    private TestPlayers() {}

    public static ServerPlayer create(GameTestHelper helper) {
        return create(helper, true);
    }

    /** {@code creative = false} for rules that creative players skip (e.g. paying for a class change). */
    public static ServerPlayer create(GameTestHelper helper, boolean creative) {
        var level = helper.getLevel();
        var server = level.getServer();
        UUID uuid = UUID.randomUUID();
        // Unique name per player: tests run in parallel, and commands resolve players by name.
        String name = "t-" + uuid.toString().replace("-", "").substring(0, 12);
        var cookie = CommonListenerCookie.createInitial(new GameProfile(uuid, name), false);
        var player = new ServerPlayer(server, level, cookie.gameProfile(), cookie.clientInformation()) {
            @Override
            public boolean isSpectator() {
                return false;
            }

            @Override
            public boolean isCreative() {
                return creative;
            }
        };
        var connection = new Connection(PacketFlow.SERVERBOUND);
        new EmbeddedChannel(connection);
        NetworkRegistry.configureMockConnection(connection);
        server.getPlayerList().placeNewPlayer(connection, player, cookie);
        return player;
    }
}
