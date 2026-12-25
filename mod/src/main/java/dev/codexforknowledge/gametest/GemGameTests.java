package dev.codexforknowledge.gametest;

import dev.codexforknowledge.CodexForKnowledge;
import dev.codexforknowledge.item.Gem;
import dev.codexforknowledge.item.Sockets;
import dev.codexforknowledge.knowledge.Knowledge;
import dev.codexforknowledge.registry.ModItems;
import dev.codexforknowledge.skills.Skill;
import dev.codexforknowledge.skills.Skills;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Milestone 14b: guide sockets and gem perks. */
@GameTestHolder(CodexForKnowledge.MODID)
@PrefixGameTestTemplate(false)
public final class GemGameTests {
    private GemGameTests() {}

    private static ItemStack gem(Gem g) {
        return new ItemStack(ModItems.GEMS.get(g).get());
    }

    @GameTest(template = "empty")
    public static void socketingFollowsGuideTier(GameTestHelper helper) {
        var p = TestPlayers.create(helper, false);
        p.getInventory().clearContent(); // the starter kit's guide
        helper.assertTrue(Sockets.socketFromOffhand(p) == Sockets.SocketResult.NO_GUIDE, "no guide");
        p.getInventory().add(new ItemStack(ModItems.CODEX_GUIDE.get()));
        p.setItemInHand(InteractionHand.OFF_HAND, gem(Gem.SCHOLAR));
        helper.assertTrue(Sockets.socketFromOffhand(p) == Sockets.SocketResult.OK, "socket scholar");
        helper.assertTrue(p.getOffhandItem().isEmpty(), "gem not consumed");
        helper.assertTrue(Sockets.has(p, Gem.SCHOLAR), "scholar not active");
        p.setItemInHand(InteractionHand.OFF_HAND, gem(Gem.FORTUNE));
        helper.assertTrue(Sockets.socketFromOffhand(p) == Sockets.SocketResult.FULL, "Common guide has one socket");
        Knowledge.learn(p, CodexForKnowledge.id("test/locks")); // Uncommon: two sockets
        helper.assertTrue(Sockets.socketFromOffhand(p) == Sockets.SocketResult.OK, "second socket at Uncommon");
        p.setItemInHand(InteractionHand.OFF_HAND, gem(Gem.FORTUNE));
        helper.assertTrue(Sockets.socketFromOffhand(p) != Sockets.SocketResult.OK, "third gem accepted");
        // Forgetting drops the tier: the extra gem sleeps.
        Knowledge.forget(p, CodexForKnowledge.id("test/locks"));
        helper.assertTrue(Sockets.has(p, Gem.SCHOLAR) && !Sockets.has(p, Gem.FORTUNE), "gems beyond the sockets must sleep");
        int before = p.getInventory().countItem(ModItems.GEMS.get(Gem.FORTUNE).get());
        helper.assertTrue(Sockets.unsocket(p, 1), "unsocket");
        helper.assertTrue(p.getInventory().countItem(ModItems.GEMS.get(Gem.FORTUNE).get()) == before + 1, "gem not returned");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void scholarGemAddsXp(GameTestHelper helper) {
        var p = TestPlayers.create(helper, false);
        p.getInventory().clearContent(); // the starter kit's guide
        helper.assertTrue(Skills.addXp(p, Skill.SCHOLARSHIP, 100) == 100, "base XP");
        var guide = new ItemStack(ModItems.CODEX_GUIDE.get());
        Sockets.set(guide, java.util.List.of(Gem.SCHOLAR));
        p.getInventory().add(guide);
        helper.assertTrue(Skills.addXp(p, Skill.SCHOLARSHIP, 100) == 110, "Scholar +10%");
        helper.assertTrue(Skills.addXp(p, Skill.MINING, 100) == 100, "Scholar only affects Scholarship");
        helper.succeed();
    }
}
