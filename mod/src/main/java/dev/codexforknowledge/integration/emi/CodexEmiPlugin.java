package dev.codexforknowledge.integration.emi;

import dev.codexforknowledge.CodexForKnowledge;
import dev.codexforknowledge.client.ClientLocks;
import dev.codexforknowledge.knowledge.KnowledgeEntries;
import dev.emi.emi.api.EmiEntrypoint;
import dev.emi.emi.api.EmiPlugin;
import dev.emi.emi.api.EmiRegistry;
import dev.emi.emi.api.recipe.EmiInfoRecipe;
import dev.emi.emi.api.stack.EmiIngredient;
import dev.emi.emi.api.stack.EmiStack;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;

/**
 * EMI integration (client only; EMI only scans for this class when EMI is installed).
 * <ul>
 *   <li>Locked recipes are masked by a decorator that checks {@link ClientLocks} every frame, so learning a Codex
 *       updates open EMI screens immediately (no EMI reload, which takes about 40 s with this pack).
 *       Needs {@code show-recipe-decorators: true} in config/emi.css (EMI's default is false; the pack ships it on).</li>
 *   <li>Each knowledge entry with machines gets an info page: "what it unlocks, and where to learn it".</li>
 * </ul>
 */
@EmiEntrypoint
public class CodexEmiPlugin implements EmiPlugin {
    @Override
    public void register(EmiRegistry registry) {
        registry.addRecipeDecorator((recipe, widgets) -> {
            var id = recipe.getId();
            if (id == null) return; // EMI-generated recipes without an id are never locked
            widgets.add(new LockedRecipeWidget(() -> ClientLocks.recipe(id), widgets.getWidth(), widgets.getHeight()));
        });
        addInfoPages(registry);
    }

    private static void addInfoPages(EmiRegistry registry) {
        var level = Minecraft.getInstance().level;
        if (level == null) return;
        KnowledgeEntries.all(level.registryAccess()).forEach((id, entry) -> {
            if (entry.tier().knownByDefault() || entry.machines().isEmpty()) return;
            List<EmiIngredient> stacks = new ArrayList<>();
            entry.machines().forEach(m -> BuiltInRegistries.ITEM.getOptional(m).ifPresent(item -> stacks.add(EmiStack.of(item))));
            if (stacks.isEmpty()) return;
            List<Component> lines = new ArrayList<>();
            lines.add(entry.displayName(id).copy().withStyle(ChatFormatting.BOLD));
            lines.add(Component.translatable("codexforknowledge.emi.info.tier", entry.tier().displayName()));
            if (entry.taughtBy().isEmpty()) {
                lines.add(Component.translatable("codexforknowledge.emi.info.codex"));
            } else {
                entry.taughtBy().forEach(t -> BuiltInRegistries.ITEM.getOptional(t.item()).ifPresent(item ->
                        lines.add(Component.translatable("codexforknowledge.emi.info.guide", item.getDescription()))));
            }
            if (!entry.requires().isEmpty()) {
                lines.add(Component.translatable("codexforknowledge.emi.info.requires", entry.requires().size()));
            }
            registry.addRecipe(new EmiInfoRecipe(stacks, lines,
                    CodexForKnowledge.id("/info/" + id.getNamespace() + "/" + id.getPath())));
        });
    }
}
