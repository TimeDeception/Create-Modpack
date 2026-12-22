package dev.codexforknowledge.economy;

import dev.codexforknowledge.Config;
import dev.codexforknowledge.registry.ModAttachments;
import dev.codexforknowledge.registry.ModRegistries;
import dev.codexforknowledge.skills.Skills;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/** Commissions and the shop (Milestone 11). Offers are the same for everyone on a given day. */
public final class Commerce {
    private Commerce() {}

    public static long day(Level level) {
        return Math.floorDiv(level.getDayTime(), 24000L);
    }

    public static CommerceData data(Player player, long today) {
        return player.getData(ModAttachments.COMMERCE).on(today);
    }

    /** Today's commissions: a weighted pick without repeats, seeded by the day (client and server agree). */
    public static List<ResourceLocation> today(RegistryAccess access, long day) {
        var registry = access.registry(ModRegistries.COMMISSION);
        if (registry.isEmpty()) return List.of();
        List<Map.Entry<ResourceLocation, Commission>> pool = new ArrayList<>();
        registry.get().entrySet().forEach(e -> pool.add(Map.entry(e.getKey().location(), e.getValue())));
        pool.sort(Map.Entry.comparingByKey(Comparator.comparing(ResourceLocation::toString)));
        Random random = new Random(day * 0x9E3779B97F4A7C15L + 7);
        List<ResourceLocation> out = new ArrayList<>();
        int n = Math.min(Config.COMMISSIONS_PER_DAY.get(), pool.size());
        while (out.size() < n && !pool.isEmpty()) {
            int total = pool.stream().mapToInt(e -> e.getValue().weight()).sum();
            int roll = random.nextInt(total);
            for (int i = 0; i < pool.size(); i++) {
                roll -= pool.get(i).getValue().weight();
                if (roll < 0) {
                    out.add(pool.remove(i).getKey());
                    break;
                }
            }
        }
        return out;
    }

    public enum TurnIn { OK, UNKNOWN, NOT_OFFERED, DONE_TODAY, MISSING_ITEMS }

    /** Delivers a commission: takes the items, pays (company account if in one), gives skill XP and reputation. */
    public static TurnIn turnIn(ServerPlayer player, ResourceLocation id) {
        var commission = player.registryAccess().registry(ModRegistries.COMMISSION).map(r -> r.get(id)).orElse(null);
        if (commission == null) return TurnIn.UNKNOWN;
        long today = day(player.level());
        if (!today(player.registryAccess(), today).contains(id)) return TurnIn.NOT_OFFERED;
        CommerceData data = data(player, today);
        if (data.doneToday().contains(id)) return TurnIn.DONE_TODAY;
        Item item = BuiltInRegistries.ITEM.get(commission.item());
        var inv = player.getInventory();
        if (inv.countItem(item) < commission.count()) return TurnIn.MISSING_ITEMS;
        int left = commission.count();
        for (int i = 0; i < inv.getContainerSize() && left > 0; i++) {
            ItemStack s = inv.getItem(i);
            if (s.is(item)) {
                int take = Math.min(left, s.getCount());
                s.shrink(take);
                left -= take;
            }
        }
        Companies companies = Companies.get(player.server);
        var company = companies.of(player.getUUID());
        long pay = Math.round(commission.pay() * (1 + company.map(Companies.Company::payBonus).orElse(0.0)));
        if (company.isPresent()) companies.earn(company.get(), pay, commission.reputation());
        else Bank.deposit(player, pay);
        commission.xp().ifPresent(xp -> Skills.addXp(player, xp.skill(), xp.amount()));
        Set<ResourceLocation> done = new HashSet<>(data.doneToday());
        done.add(id);
        player.setData(ModAttachments.COMMERCE, new CommerceData(today, done, data.total() + 1, data.xpBoughtToday()));
        return TurnIn.OK;
    }

    public enum Purchase { OK, UNKNOWN, CANNOT_AFFORD, XP_CAP, NOTHING_LEFT }

    /** Buys a shop offer with the player's bank money. */
    public static Purchase buy(ServerPlayer player, ResourceLocation id) {
        var offer = player.registryAccess().registry(ModRegistries.SHOP_OFFER).map(r -> r.get(id)).orElse(null);
        if (offer == null) return Purchase.UNKNOWN;
        long today = day(player.level());
        CommerceData data = data(player, today);
        if (offer.skillXp().isPresent() && data.xpBoughtToday() + offer.skillXp().get().amount() > Config.SHOP_XP_PER_DAY.get()) {
            return Purchase.XP_CAP;
        }
        if (Bank.balance(player) < offer.price()) return Purchase.CANNOT_AFFORD;
        if (offer.codex().isPresent()) {
            // Charge only if a Codex the player doesn't know can be given.
            if (!dev.codexforknowledge.rewards.CodexRewards.hasUnknown(player, offer.codex().get())) return Purchase.NOTHING_LEFT;
        }
        if (!Bank.withdraw(player, offer.price())) return Purchase.CANNOT_AFFORD;
        offer.item().ifPresent(itemId -> {
            ItemStack stack = new ItemStack(BuiltInRegistries.ITEM.get(itemId), offer.count());
            if (!player.getInventory().add(stack)) player.drop(stack, false);
        });
        offer.codex().ifPresent(tier -> dev.codexforknowledge.rewards.CodexRewards.randomBook(player, tier));
        int xpBought = data.xpBoughtToday();
        if (offer.skillXp().isPresent()) {
            var xp = offer.skillXp().get();
            Skills.addXp(player, xp.skill(), xp.amount());
            xpBought += xp.amount();
        }
        player.setData(ModAttachments.COMMERCE, new CommerceData(today, data.doneToday(), data.total(), xpBought));
        return Purchase.OK;
    }
}
