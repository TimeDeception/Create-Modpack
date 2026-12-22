package dev.codexforknowledge.integration.ftbquests;

import dev.architectury.event.EventResult;
import dev.codexforknowledge.CodexForKnowledge;
import dev.codexforknowledge.item.CodexItem;
import dev.codexforknowledge.knowledge.Knowledge;
import dev.codexforknowledge.knowledge.TeachFeedback;
import dev.codexforknowledge.mastery.Mastery;
import dev.codexforknowledge.mastery.QuestTags;
import dev.codexforknowledge.registry.ModItems;
import dev.ftb.mods.ftbquests.events.CustomRewardEvent;
import dev.ftb.mods.ftbquests.events.CustomTaskEvent;
import dev.ftb.mods.ftbquests.quest.ServerQuestFile;
import dev.ftb.mods.ftbquests.quest.task.CustomTask;
import java.util.List;
import java.util.OptionalDouble;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

/**
 * FTB Quests hooks (loaded only when FTB Quests is installed). Everything is driven by tags on quest objects, so pack
 * authors build quests in the normal in-game editor; see {@link QuestTags} and docs/QUESTS.md.
 * <ul>
 *   <li>Custom tasks tagged codex/mastery/&lt;mod&gt;/&lt;pct&gt; track that mod's mastery; codex/knows/... complete once learned.</li>
 *   <li>Custom rewards tagged codex/teach/... teach an entry; codex/book/... give a Codex book.</li>
 *   <li>Quests tagged codex/mod/&lt;mod&gt; feed that mod's mastery (quest share).</li>
 * </ul>
 */
public final class FtbQuestsCompat {
    private FtbQuestsCompat() {}

    public static void init() {
        CustomTaskEvent.EVENT.register(event -> {
            claim(event.getTask());
            return EventResult.pass();
        });
        CustomRewardEvent.EVENT.register(event -> {
            reward(event.getPlayer(), event.getReward().getTags());
            return EventResult.pass();
        });
        Mastery.addQuestSource(FtbQuestsCompat::questShare);
        CodexForKnowledge.LOGGER.info("FTB Quests integration enabled");
    }

    private static void claim(CustomTask task) {
        for (String tag : task.getTags()) {
            var mastery = QuestTags.masteryTask(tag);
            if (mastery.isPresent()) {
                var m = mastery.get();
                task.setMaxProgress(m.percent());
                task.setCheckTimer(20); // once a second per online player
                task.setCheck((data, player) -> {
                    int now = Math.min(m.percent(), Mastery.of(player, m.mod()).percent());
                    if (now > data.getProgress()) data.setProgress(now);
                });
                return;
            }
            var commissions = QuestTags.commissionsTask(tag);
            if (commissions.isPresent()) {
                int n = commissions.get();
                task.setMaxProgress(n);
                task.setCheckTimer(20);
                task.setCheck((data, player) -> {
                    int now = Math.min(n, player.getData(dev.codexforknowledge.registry.ModAttachments.COMMERCE).total());
                    if (now > data.getProgress()) data.setProgress(now);
                });
                return;
            }
            if (QuestTags.companyTask(tag)) {
                task.setMaxProgress(1);
                task.setCheckTimer(20);
                task.setCheck((data, player) -> {
                    if (data.getProgress() < 1 && dev.codexforknowledge.economy.Companies.get(player.server).of(player.getUUID()).isPresent()) data.setProgress(1);
                });
                return;
            }
            var companyLevel = QuestTags.companyLevelTask(tag);
            if (companyLevel.isPresent()) {
                int n = companyLevel.get();
                task.setMaxProgress(n);
                task.setCheckTimer(20);
                task.setCheck((data, player) -> {
                    int now = dev.codexforknowledge.economy.Companies.get(player.server).of(player.getUUID())
                            .map(dev.codexforknowledge.economy.Companies.Company::level).orElse(0);
                    if (Math.min(n, now) > data.getProgress()) data.setProgress(Math.min(n, now));
                });
                return;
            }
            var hint = QuestTags.classHintTask(tag);
            if (hint.isPresent()) {
                String id = hint.get().toString();
                task.setMaxProgress(1);
                task.setCheckTimer(20);
                task.setCheck((data, player) -> {
                    if (data.getProgress() < 1 && dev.codexforknowledge.skills.Skills.of(player).hinted().contains(id)) data.setProgress(1);
                });
                return;
            }
            var level = QuestTags.skillLevelTask(tag);
            if (level.isPresent()) {
                var l = level.get();
                task.setMaxProgress(l.level());
                task.setCheckTimer(20);
                task.setCheck((data, player) -> {
                    int now = Math.min(l.level(), dev.codexforknowledge.skills.Skills.of(player).level(l.skill()));
                    if (now > data.getProgress()) data.setProgress(now);
                });
                return;
            }
            var classTier = QuestTags.classTierTask(tag);
            if (classTier.isPresent()) {
                var ct = classTier.get();
                task.setMaxProgress(1);
                task.setCheckTimer(20);
                task.setCheck((data, player) -> {
                    var d = dev.codexforknowledge.skills.Classes.of(player);
                    if (data.getProgress() < 1 && d.unlocked(ct.classId()) && d.tier(ct.classId()).ordinal() >= ct.tier().ordinal()) data.setProgress(1);
                });
                return;
            }
            var knows = QuestTags.knowsTask(tag);
            if (knows.isPresent()) {
                var id = knows.get();
                task.setMaxProgress(1);
                task.setCheckTimer(20);
                task.setCheck((data, player) -> {
                    if (data.getProgress() < 1 && Knowledge.has(player, id)) data.setProgress(1);
                });
                return;
            }
        }
    }

    private static void reward(ServerPlayer player, java.util.Collection<String> tags) {
        for (String tag : tags) {
            if (QuestTags.starterKitReward(tag)) dev.codexforknowledge.starter.StarterKits.give(player);
            QuestTags.randomBookReward(tag).ifPresent(tier -> dev.codexforknowledge.rewards.CodexRewards.randomBook(player, tier));
            QuestTags.skillPointsReward(tag).ifPresent(n -> dev.codexforknowledge.rewards.CodexRewards.addSkillPoints(player, n));
            QuestTags.classUnlockReward(tag).ifPresent(id -> dev.codexforknowledge.skills.Classes.unlock(player, id));
            QuestTags.teachReward(tag).ifPresent(id ->
                    TeachFeedback.send(player, Component.translatable("codexforknowledge.quest.reward"), Knowledge.teach(player, List.of(id)), false));
            QuestTags.bookReward(tag).ifPresent(id -> {
                var book = CodexItem.withContents(ModItems.CODEX.get(), List.of(id));
                if (!player.getInventory().add(book)) player.drop(book, false);
            });
        }
    }

    /** Completed / total quests tagged codex/mod/&lt;mod&gt;, for this player's team. */
    private static OptionalDouble questShare(ServerPlayer player, String tag) {
        var file = ServerQuestFile.getInstance();
        if (file.isEmpty()) return OptionalDouble.empty();
        var team = file.get().getTeamData(player);
        if (team.isEmpty()) return OptionalDouble.empty();
        int[] counts = {0, 0}; // total, completed
        file.get().forAllQuests(q -> {
            if (q.hasTag(tag)) {
                counts[0]++;
                if (team.get().isCompleted(q)) counts[1]++;
            }
        });
        return counts[0] == 0 ? OptionalDouble.empty() : OptionalDouble.of((double) counts[1] / counts[0]);
    }
}
