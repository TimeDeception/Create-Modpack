package dev.codexforknowledge.gametest;

import com.mojang.brigadier.exceptions.CommandSyntaxException;
import dev.codexforknowledge.CodexForKnowledge;
import dev.codexforknowledge.registry.ModItems;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * Headless checks: ./gradlew runGameTestServer (runs every test, then exits; non-zero exit on failure).
 * Template "empty" = data/codexforknowledge/structure/empty.nbt (a single air block).
 */
@GameTestHolder(CodexForKnowledge.MODID)
@PrefixGameTestTemplate(false)
public final class CodexGameTests {
    private CodexGameTests() {}

    @GameTest(template = "empty")
    public static void codexItemRegistered(GameTestHelper helper) {
        helper.assertTrue(BuiltInRegistries.ITEM.containsKey(CodexForKnowledge.id("codex")), "codex item missing from registry");
        helper.assertTrue(ModItems.CODEX.get().getDefaultMaxStackSize() == 1, "codex should not stack");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void pingCommandAnswers(GameTestHelper helper) {
        var server = helper.getLevel().getServer();
        var source = server.createCommandSourceStack().withSuppressedOutput().withPermission(4);
        try {
            int result = server.getCommands().getDispatcher().execute("codex ping", source);
            helper.assertTrue(result == 1, "/codex ping returned " + result);
        } catch (CommandSyntaxException e) {
            helper.fail("/codex ping not registered: " + e.getMessage());
        }
        helper.succeed();
    }
}
