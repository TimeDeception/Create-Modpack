package dev.codexforknowledge;

import com.mojang.logging.LogUtils;
import dev.codexforknowledge.registry.ModAttachments;
import dev.codexforknowledge.registry.ModBlocks;
import dev.codexforknowledge.registry.ModConditions;
import dev.codexforknowledge.registry.ModDataComponents;
import dev.codexforknowledge.registry.ModCreativeTabs;
import dev.codexforknowledge.registry.ModItems;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import org.slf4j.Logger;

/**
 * Entry point. Common code only: anything here also runs on a dedicated server,
 * so never reference net.minecraft.client classes from this class.
 */
@Mod(CodexForKnowledge.MODID)
public class CodexForKnowledge {
    public static final String MODID = "codexforknowledge";
    public static final Logger LOGGER = LogUtils.getLogger();

    public CodexForKnowledge(IEventBus modBus, ModContainer container) {
        ModBlocks.register(modBus);
        dev.codexforknowledge.registry.ModBlockEntities.register(modBus);
        ModItems.register(modBus);
        ModCreativeTabs.register(modBus);
        ModAttachments.register(modBus);
        ModDataComponents.register(modBus);
        ModConditions.register(modBus);
        dev.codexforknowledge.loot.ModLoot.register(modBus);
        container.registerConfig(ModConfig.Type.SERVER, Config.SPEC);

        // Integrations: only touch another mod's classes after confirming it is loaded.
        if (ModList.get().isLoaded("ftbquests")) {
            dev.codexforknowledge.integration.ftbquests.FtbQuestsCompat.init();
        }
        if (ModList.get().isLoaded("apotheosis")) {
            dev.codexforknowledge.integration.apotheosis.ApotheosisCompat.init();
        }
        if (ModList.get().isLoaded("astages")) {
            dev.codexforknowledge.integration.astages.AStagesCompat.init();
        }
        dev.codexforknowledge.skills.SkillXpSources.init();
        dev.codexforknowledge.research.Research.init();
        LOGGER.info("Codex for Knowledge {} loading", version());
    }

    public static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(MODID, path);
    }

    public static String version() {
        return ModList.get().getModContainerById(MODID)
                .map(c -> c.getModInfo().getVersion().toString()).orElse("dev");
    }
}
