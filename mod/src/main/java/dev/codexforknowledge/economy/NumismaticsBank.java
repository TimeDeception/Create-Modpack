package dev.codexforknowledge.economy;

import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
import java.util.UUID;
import net.minecraft.server.level.ServerPlayer;

/**
 * Numismatics bank accounts through its public backend, looked up reflectively so the Codex mod has no compile-time
 * dependency on Numismatics (spike S4, 2026-12-22): {@code Numismatics.BANK.getOrCreateAccount(uuid, PLAYER)},
 * {@code getBalance()}, {@code deposit(int)}, {@code deduct(int, boolean)}.
 */
final class NumismaticsBank implements Bank.Backend {
    private final Object bank;
    private final Object playerType;
    private final MethodHandle getOrCreate, getBalance, deposit, deduct;

    NumismaticsBank() throws ReflectiveOperationException {
        var lookup = MethodHandles.publicLookup();
        Class<?> numismatics = Class.forName("dev.ithundxr.createnumismatics.Numismatics");
        Class<?> manager = Class.forName("dev.ithundxr.createnumismatics.content.backend.GlobalBankManager");
        Class<?> account = Class.forName("dev.ithundxr.createnumismatics.content.backend.BankAccount");
        Class<?> type = Class.forName("dev.ithundxr.createnumismatics.content.backend.BankAccount$Type");
        bank = numismatics.getField("BANK").get(null);
        playerType = type.getField("PLAYER").get(null);
        getOrCreate = lookup.findVirtual(manager, "getOrCreateAccount", MethodType.methodType(account, UUID.class, type));
        getBalance = lookup.findVirtual(account, "getBalance", MethodType.methodType(int.class));
        deposit = lookup.findVirtual(account, "deposit", MethodType.methodType(void.class, int.class));
        deduct = lookup.findVirtual(account, "deduct", MethodType.methodType(boolean.class, int.class, boolean.class));
    }

    private Object account(ServerPlayer player) throws Throwable {
        return getOrCreate.invoke(bank, player.getUUID(), playerType);
    }

    @Override
    public long balance(ServerPlayer player) {
        try {
            return (int) getBalance.invoke(account(player));
        } catch (Throwable t) {
            return 0;
        }
    }

    @Override
    public void deposit(ServerPlayer player, long spurs) {
        try {
            deposit.invoke(account(player), (int) Math.min(Integer.MAX_VALUE, spurs));
        } catch (Throwable ignored) {
        }
    }

    @Override
    public boolean withdraw(ServerPlayer player, long spurs) {
        try {
            if (spurs > Integer.MAX_VALUE) return false;
            Object acc = account(player);
            if ((int) getBalance.invoke(acc) < spurs) return false;
            return (boolean) deduct.invoke(acc, (int) spurs, false);
        } catch (Throwable t) {
            return false;
        }
    }
}
