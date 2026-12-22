package dev.codexforknowledge.economy;

import dev.codexforknowledge.network.BoardStatePayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.PacketDistributor;

/** Sends the board's live numbers (bank balance, company) to a player; the rest of the screen is synced data. */
public final class Board {
    private Board() {}

    public static void sendState(ServerPlayer player, boolean open) {
        if (player.connection == null || !player.connection.hasChannel(BoardStatePayload.TYPE)) return;
        var company = Companies.get(player.server).of(player.getUUID());
        PacketDistributor.sendToPlayer(player, new BoardStatePayload(open, Bank.balance(player),
                company.map(c -> c.name).orElse(""), company.map(c -> c.balance).orElse(0L),
                company.map(Companies.Company::level).orElse(0), company.map(c -> c.reputation).orElse(0)));
    }
}
