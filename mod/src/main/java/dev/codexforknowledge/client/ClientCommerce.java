package dev.codexforknowledge.client;

import dev.codexforknowledge.network.BoardStatePayload;
import net.minecraft.client.Minecraft;

/** The last board state from the server; opens or refreshes the board screen. */
public final class ClientCommerce {
    private static BoardStatePayload state = new BoardStatePayload(false, 0, "", 0, 0, 0);

    private ClientCommerce() {}

    public static BoardStatePayload state() {
        return state;
    }

    public static void onState(BoardStatePayload payload) {
        state = payload;
        var mc = Minecraft.getInstance();
        if (payload.open()) mc.setScreen(new CommissionBoardScreen());
        else if (mc.screen instanceof CommissionBoardScreen board) board.refresh();
    }
}
