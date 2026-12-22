package dev.codexforknowledge.economy;

import dev.codexforknowledge.CodexForKnowledge;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.fml.ModList;

/**
 * Player money, in spurs (Numismatics' smallest coin; spur 1, bevel 8, sprocket 16, cog 64, crown 512, sun 4096).
 * Backed by the player's Numismatics bank account when Numismatics is installed (spike S4: direct API calls via
 * {@link NumismaticsBank}); otherwise there is no money and every charge fails.
 */
@net.neoforged.fml.common.EventBusSubscriber(modid = CodexForKnowledge.MODID)
public final class Bank {
    public interface Backend {
        long balance(ServerPlayer player);

        void deposit(ServerPlayer player, long spurs);

        boolean withdraw(ServerPlayer player, long spurs);
    }

    private static volatile Backend backend = new Backend() {
        public long balance(ServerPlayer p) { return 0; }
        public void deposit(ServerPlayer p, long s) {}
        public boolean withdraw(ServerPlayer p, long s) { return s <= 0; }
    };

    private Bank() {}

    @net.neoforged.bus.api.SubscribeEvent
    static void onServerStarting(net.neoforged.neoforge.event.server.ServerAboutToStartEvent event) {
        init();
    }

    /** Picks the backend once the game is fully loaded (not during mod construction). */
    public static void init() {
        if (ModList.get().isLoaded("numismatics")) {
            try {
                backend = new NumismaticsBank();
                CodexForKnowledge.LOGGER.info("Economy: using Numismatics bank accounts");
            } catch (ReflectiveOperationException | RuntimeException e) {
                CodexForKnowledge.LOGGER.error("Economy: Numismatics API not usable, money disabled", e);
            }
        } else {
            CodexForKnowledge.LOGGER.info("Economy: Numismatics not installed, money disabled");
        }
    }

    /** For game tests. */
    public static Backend backend() {
        return backend;
    }

    public static void setBackend(Backend b) {
        backend = b;
    }

    public static long balance(ServerPlayer player) {
        return backend.balance(player);
    }

    public static void deposit(ServerPlayer player, long spurs) {
        if (spurs > 0) backend.deposit(player, spurs);
    }

    public static boolean withdraw(ServerPlayer player, long spurs) {
        return spurs <= 0 || backend.withdraw(player, spurs);
    }

    private static final long[] VALUES = {4096, 512, 64, 16, 8, 1};
    private static final String[] NAMES = {"sun", "crown", "cog", "sprocket", "bevel", "spur"};

    /** 600 -> "1 crown, 1 cog, 24 spurs". */
    public static String format(long spurs) {
        if (spurs <= 0) return "0 spurs";
        List<String> parts = new ArrayList<>();
        long left = spurs;
        for (int i = 0; i < VALUES.length; i++) {
            long n = left / VALUES[i];
            if (n > 0) {
                parts.add(n + " " + NAMES[i] + (n == 1 ? "" : "s"));
                left -= n * VALUES[i];
            }
        }
        return String.join(", ", parts);
    }
}
