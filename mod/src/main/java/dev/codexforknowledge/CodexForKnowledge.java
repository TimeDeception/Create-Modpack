package dev.codexforknowledge;

import com.mojang.logging.LogUtils;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.CreativeModeTab;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.neoforge.registries.DeferredRegister;
import org.slf4j.Logger;

/**
 * Entry point. Common code only: anything here also runs on a dedicated server,
 * so never reference net.minecraft.client classes from this class.
 */
@Mod(CodexForKnowledge.MODID)
public class CodexForKnowledge {
    public static final String MODID = "codexforknowledge";
    public static final Logger LOGGER = LogUtils.getLogger();

    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(MODID);
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(MODID);
    public static final DeferredRegister<CreativeModeTab> CREATIVE_TABS =
            DeferredRegister.create(Registries.CREATIVE_MODE_TAB, MODID);

    public CodexForKnowledge(IEventBus modBus, ModContainer container) {
        BLOCKS.register(modBus);
        ITEMS.register(modBus);
        CREATIVE_TABS.register(modBus);
        container.registerConfig(ModConfig.Type.SERVER, Config.SPEC);

        // Integrations: only touch another mod's classes after confirming it is loaded.
        if (ModList.get().isLoaded("ftbquests")) {
            dev.codexforknowledge.integration.ftbquests.FtbQuestsCompat.init();
        }
        LOGGER.info("Codex for Knowledge loading");
    }
}
