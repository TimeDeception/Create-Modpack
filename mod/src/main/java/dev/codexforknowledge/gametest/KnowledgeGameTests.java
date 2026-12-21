package dev.codexforknowledge.gametest;

import com.mojang.brigadier.exceptions.CommandSyntaxException;
import dev.codexforknowledge.CodexForKnowledge;
import dev.codexforknowledge.knowledge.Knowledge;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * Milestone 2: player knowledge storage. Run with ./gradlew runGameTestServer.
 * makeMockServerPlayerInLevel is deprecated upstream (removed after 1.21.1) but is the supported mock on 1.21.1.
 */
@SuppressWarnings("removal")
@GameTestHolder(CodexForKnowledge.MODID)
@PrefixGameTestTemplate(false)
public final class KnowledgeGameTests {
    private static final ResourceLocation A = CodexForKnowledge.id("test/a");
    private static final ResourceLocation B = CodexForKnowledge.id("test/b");

    private KnowledgeGameTests() {}

    @GameTest(template = "empty")
    public static void learnAndForget(GameTestHelper helper) {
        var player = helper.makeMockServerPlayerInLevel();
        helper.assertFalse(Knowledge.has(player, A), "fresh player already knows A");
        helper.assertTrue(Knowledge.learn(player, A), "learn A reported no change");
        helper.assertFalse(Knowledge.learn(player, A), "learning A twice reported a change");
        helper.assertTrue(Knowledge.has(player, A), "A not stored");
        helper.assertTrue(Knowledge.forget(player, A), "forget A reported no change");
        helper.assertFalse(Knowledge.has(player, A), "A still known after forget");
        helper.succeed();
    }

    /** Relog = the player is written to and read back from NBT. */
    @GameTest(template = "empty")
    public static void survivesSaveAndLoad(GameTestHelper helper) {
        var player = helper.makeMockServerPlayerInLevel();
        Knowledge.learn(player, A);
        Knowledge.learn(player, B);
        CompoundTag saved = player.saveWithoutId(new CompoundTag());

        var reloaded = helper.makeMockServerPlayerInLevel();
        reloaded.load(saved);
        helper.assertTrue(Knowledge.has(reloaded, A) && Knowledge.has(reloaded, B), "knowledge lost on save/load: " + Knowledge.of(reloaded));
        helper.succeed();
    }

    /** Death = the server builds a new player entity and copies data over (copyOnDeath). */
    @GameTest(template = "empty")
    public static void survivesDeath(GameTestHelper helper) {
        var oldPlayer = helper.makeMockServerPlayerInLevel();
        Knowledge.learn(oldPlayer, A);

        var respawned = helper.makeMockServerPlayerInLevel();
        respawned.restoreFrom(oldPlayer, false); // false = death, not an End-portal return
        helper.assertTrue(Knowledge.has(respawned, A), "knowledge lost on death: " + Knowledge.of(respawned));
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void learnCommandWorks(GameTestHelper helper) {
        var player = helper.makeMockServerPlayerInLevel();
        var server = helper.getLevel().getServer();
        var source = server.createCommandSourceStack().withSuppressedOutput().withPermission(4);
        try {
            int changed = server.getCommands().getDispatcher().execute(
                    "codex learn " + player.getGameProfile().getName() + " " + A, source);
            helper.assertTrue(changed == 1, "/codex learn changed " + changed + " players");
            helper.assertTrue(Knowledge.has(player, A), "/codex learn did not store A");
            server.getCommands().getDispatcher().execute("codex forget " + player.getGameProfile().getName() + " " + A, source);
            helper.assertFalse(Knowledge.has(player, A), "/codex forget did not remove A");
        } catch (CommandSyntaxException e) {
            helper.fail("command failed: " + e.getMessage());
        }
        helper.succeed();
    }
}
