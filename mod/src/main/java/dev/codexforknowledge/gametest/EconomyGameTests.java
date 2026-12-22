package dev.codexforknowledge.gametest;

import dev.codexforknowledge.CodexForKnowledge;
import dev.codexforknowledge.economy.Bank;
import dev.codexforknowledge.economy.Commerce;
import dev.codexforknowledge.economy.Companies;
import dev.codexforknowledge.skills.Skill;
import dev.codexforknowledge.skills.Skills;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.function.Consumer;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Milestone 11: commissions, companies and the shop, against an in-memory bank. */
@GameTestHolder(CodexForKnowledge.MODID)
@PrefixGameTestTemplate(false)
public final class EconomyGameTests {
    private static final ResourceLocation DIRT = CodexForKnowledge.id("test_dirt");

    private EconomyGameTests() {}

    /** Runs {@code body} with a fresh in-memory bank, restoring the real one afterwards. */
    private static void withBank(Consumer<Map<UUID, Long>> body) {
        Map<UUID, Long> accounts = new HashMap<>();
        var original = Bank.backend();
        Bank.setBackend(new Bank.Backend() {
            public long balance(ServerPlayer p) { return accounts.getOrDefault(p.getUUID(), 0L); }
            public void deposit(ServerPlayer p, long s) { accounts.merge(p.getUUID(), s, Long::sum); }
            public boolean withdraw(ServerPlayer p, long s) {
                if (balance(p) < s) return false;
                accounts.merge(p.getUUID(), -s, Long::sum);
                return true;
            }
        });
        try {
            body.accept(accounts);
        } finally {
            Bank.setBackend(original);
        }
    }

    @GameTest(template = "empty")
    public static void commissionTakesItemsAndPaysOncePerDay(GameTestHelper helper) {
        withBank(accounts -> {
            var p = TestPlayers.create(helper);
            helper.assertTrue(Commerce.today(p.registryAccess(), Commerce.day(p.level())).contains(DIRT), "test commission not offered");
            helper.assertTrue(Commerce.turnIn(p, DIRT) == Commerce.TurnIn.MISSING_ITEMS, "delivered without items");
            p.getInventory().add(new ItemStack(Items.DIRT, 6));
            helper.assertTrue(Commerce.turnIn(p, DIRT) == Commerce.TurnIn.OK, "deliver");
            helper.assertTrue(p.getInventory().countItem(Items.DIRT) == 2, "items taken");
            helper.assertTrue(Bank.balance(p) == 100, "paid " + Bank.balance(p));
            helper.assertTrue(Skills.of(p).xp(Skill.MINING) >= 10, "skill xp");
            helper.assertTrue(Commerce.turnIn(p, DIRT) == Commerce.TurnIn.DONE_TODAY, "delivered twice in a day");
            helper.assertTrue(Commerce.data(p, Commerce.day(p.level())).total() == 1, "total");
        });
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void companyAccountReputationAndLeaving(GameTestHelper helper) {
        withBank(accounts -> {
            var a = TestPlayers.create(helper);
            var b = TestPlayers.create(helper);
            var companies = Companies.get(helper.getLevel().getServer());
            String name = "Co " + UUID.randomUUID().toString().substring(0, 6);
            helper.assertTrue(companies.create(a, "x") == Companies.Result.BAD_NAME, "bad name accepted");
            helper.assertTrue(companies.create(a, name) == Companies.Result.OK, "create");
            helper.assertTrue(companies.join(b, name) == Companies.Result.NOT_INVITED, "joined uninvited");
            helper.assertTrue(companies.invite(a, b) == Companies.Result.OK && companies.join(b, name) == Companies.Result.OK, "invite + join");
            Bank.deposit(a, 80);
            helper.assertTrue(companies.deposit(a, 50) == Companies.Result.OK && Bank.balance(a) == 30, "deposit");
            b.getInventory().add(new ItemStack(Items.DIRT, 4));
            helper.assertTrue(Commerce.turnIn(b, DIRT) == Commerce.TurnIn.OK, "member delivers");
            var co = companies.of(a.getUUID()).orElseThrow();
            helper.assertTrue(co.balance == 150 && Bank.balance(b) == 0, "pay went to the company: " + co.balance);
            helper.assertTrue(co.reputation == 150 && co.level() == 2 && Math.abs(co.payBonus() - 0.05) < 1e-9, "reputation -> level 2");
            helper.assertTrue(companies.withdraw(b, 10) == Companies.Result.NOT_FOUNDER, "member withdrew");
            helper.assertTrue(companies.withdraw(a, 150) == Companies.Result.OK && Bank.balance(a) == 180, "founder withdraws");
            helper.assertTrue(companies.leave(a) == Companies.Result.OK && companies.of(b.getUUID()).orElseThrow().founder.equals(b.getUUID()),
                    "founder passes on");
            helper.assertTrue(companies.leave(b) == Companies.Result.OK && companies.byName(name).isEmpty(), "last member closes it");
        });
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void shopChargesAndCapsXp(GameTestHelper helper) {
        withBank(accounts -> {
            var p = TestPlayers.create(helper);
            var stick = CodexForKnowledge.id("test_stick");
            var xp = CodexForKnowledge.id("test_xp");
            helper.assertTrue(Commerce.buy(p, stick) == Commerce.Purchase.CANNOT_AFFORD, "bought without money");
            Bank.deposit(p, 100);
            helper.assertTrue(Commerce.buy(p, stick) == Commerce.Purchase.OK && Bank.balance(p) == 90, "charged");
            helper.assertTrue(p.getInventory().countItem(Items.STICK) == 2, "item given");
            helper.assertTrue(Commerce.buy(p, xp) == Commerce.Purchase.OK, "xp 300");
            helper.assertTrue(Commerce.buy(p, xp) == Commerce.Purchase.XP_CAP && Bank.balance(p) == 89, "cap 500/day, not charged");
        });
        helper.succeed();
    }
}
