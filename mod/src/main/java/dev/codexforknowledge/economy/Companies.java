package dev.codexforknowledge.economy;

import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.Tag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.saveddata.SavedData;

/**
 * Companies (Milestone 11): a founder, members, a shared balance in spurs, and reputation earned from commissions.
 * Level = 1 + reputation / 100 (max 10); each level above 1 adds +5% to commission pay. Saved with the overworld.
 */
public final class Companies extends SavedData {
    public static final int MAX_LEVEL = 10;
    private static final String NAME = "codexforknowledge_companies";

    public static final class Company {
        public final UUID id;
        public String name;
        public UUID founder;
        public final Set<UUID> members = new LinkedHashSet<>();
        public long balance;
        public int reputation;

        Company(UUID id, String name, UUID founder) {
            this.id = id;
            this.name = name;
            this.founder = founder;
        }

        public int level() {
            return Math.min(MAX_LEVEL, 1 + reputation / 100);
        }

        public double payBonus() {
            return 0.05 * (level() - 1);
        }
    }

    private final Map<UUID, Company> companies = new HashMap<>();
    private final Map<UUID, UUID> invites = new HashMap<>(); // player -> company (not saved)

    public static Companies get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(
                new SavedData.Factory<>(Companies::new, Companies::load, null), NAME);
    }

    public Optional<Company> of(UUID player) {
        return companies.values().stream().filter(c -> c.members.contains(player)).findFirst();
    }

    public Optional<Company> byName(String name) {
        return companies.values().stream().filter(c -> c.name.equalsIgnoreCase(name)).findFirst();
    }

    public java.util.Collection<Company> all() {
        return companies.values();
    }

    public enum Result { OK, ALREADY_IN_COMPANY, NOT_IN_COMPANY, BAD_NAME, NAME_TAKEN, NOT_FOUNDER, NOT_INVITED, CANNOT_AFFORD, NO_FUNDS }

    public Result create(ServerPlayer founder, String name) {
        if (of(founder.getUUID()).isPresent()) return Result.ALREADY_IN_COMPANY;
        if (!name.matches("[A-Za-z0-9 '&.-]{3,24}")) return Result.BAD_NAME;
        if (byName(name).isPresent()) return Result.NAME_TAKEN;
        Company c = new Company(UUID.randomUUID(), name.trim(), founder.getUUID());
        c.members.add(founder.getUUID());
        companies.put(c.id, c);
        setDirty();
        return Result.OK;
    }

    public Result invite(ServerPlayer from, ServerPlayer who) {
        var c = of(from.getUUID());
        if (c.isEmpty()) return Result.NOT_IN_COMPANY;
        if (!c.get().founder.equals(from.getUUID())) return Result.NOT_FOUNDER;
        if (of(who.getUUID()).isPresent()) return Result.ALREADY_IN_COMPANY;
        invites.put(who.getUUID(), c.get().id);
        return Result.OK;
    }

    public Result join(ServerPlayer player, String name) {
        if (of(player.getUUID()).isPresent()) return Result.ALREADY_IN_COMPANY;
        var c = byName(name);
        if (c.isEmpty() || !c.get().id.equals(invites.get(player.getUUID()))) return Result.NOT_INVITED;
        invites.remove(player.getUUID());
        c.get().members.add(player.getUUID());
        setDirty();
        return Result.OK;
    }

    /** Leaving: the founder role passes to the next member; the last member closes the company and takes its balance. */
    public Result leave(ServerPlayer player) {
        var opt = of(player.getUUID());
        if (opt.isEmpty()) return Result.NOT_IN_COMPANY;
        Company c = opt.get();
        c.members.remove(player.getUUID());
        if (c.members.isEmpty()) {
            Bank.deposit(player, c.balance);
            companies.remove(c.id);
        } else if (c.founder.equals(player.getUUID())) {
            c.founder = c.members.iterator().next();
        }
        setDirty();
        return Result.OK;
    }

    public Result deposit(ServerPlayer player, long spurs) {
        var c = of(player.getUUID());
        if (c.isEmpty()) return Result.NOT_IN_COMPANY;
        if (spurs <= 0 || !Bank.withdraw(player, spurs)) return Result.CANNOT_AFFORD;
        c.get().balance += spurs;
        setDirty();
        return Result.OK;
    }

    public Result withdraw(ServerPlayer player, long spurs) {
        var c = of(player.getUUID());
        if (c.isEmpty()) return Result.NOT_IN_COMPANY;
        if (!c.get().founder.equals(player.getUUID())) return Result.NOT_FOUNDER;
        if (spurs <= 0 || c.get().balance < spurs) return Result.NO_FUNDS;
        c.get().balance -= spurs;
        Bank.deposit(player, spurs);
        setDirty();
        return Result.OK;
    }

    void earn(Company c, long spurs, int reputation) {
        c.balance += spurs;
        c.reputation += reputation;
        setDirty();
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        ListTag list = new ListTag();
        for (Company c : companies.values()) {
            CompoundTag t = new CompoundTag();
            t.putUUID("id", c.id);
            t.putString("name", c.name);
            t.putUUID("founder", c.founder);
            ListTag members = new ListTag();
            c.members.forEach(m -> members.add(NbtUtils.createUUID(m)));
            t.put("members", members);
            t.putLong("balance", c.balance);
            t.putInt("reputation", c.reputation);
            list.add(t);
        }
        tag.put("companies", list);
        return tag;
    }

    static Companies load(CompoundTag tag, HolderLookup.Provider registries) {
        Companies data = new Companies();
        for (Tag e : tag.getList("companies", Tag.TAG_COMPOUND)) {
            CompoundTag t = (CompoundTag) e;
            Company c = new Company(t.getUUID("id"), t.getString("name"), t.getUUID("founder"));
            for (Tag m : t.getList("members", Tag.TAG_INT_ARRAY)) c.members.add(NbtUtils.loadUUID(m));
            c.balance = t.getLong("balance");
            c.reputation = t.getInt("reputation");
            data.companies.put(c.id, c);
        }
        return data;
    }
}
