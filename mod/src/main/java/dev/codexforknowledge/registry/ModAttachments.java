package dev.codexforknowledge.registry;

import dev.codexforknowledge.CodexForKnowledge;
import dev.codexforknowledge.knowledge.PlayerKnowledge;
import java.util.function.Supplier;
import net.neoforged.bus.api.IEventBus;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.attachment.IAttachmentHolder;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.network.payload.SyncAttachmentsPayload;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

/** Per-player data. Saved with the player, kept through death, synced only to the player it belongs to. */
public final class ModAttachments {
    public static final DeferredRegister<AttachmentType<?>> ATTACHMENTS =
            DeferredRegister.create(NeoForgeRegistries.ATTACHMENT_TYPES, CodexForKnowledge.MODID);

    public static final Supplier<AttachmentType<PlayerKnowledge>> KNOWLEDGE = ATTACHMENTS.register("knowledge",
            () -> AttachmentType.builder(() -> PlayerKnowledge.EMPTY)
                    .serialize(PlayerKnowledge.CODEC)
                    .copyOnDeath()
                    // Knowledge is private: send it to its owner only, never to other players.
                    .sync(ModAttachments::toOwnerClient, PlayerKnowledge.STREAM_CODEC)
                    .build());

    /** Unspent skill points (quest rewards, "What's that Recipe?" rolls). Spent in the skill tree (Milestone 7). */
    public static final Supplier<AttachmentType<Integer>> SKILL_POINTS = ATTACHMENTS.register("skill_points",
            () -> AttachmentType.builder(() -> 0)
                    .serialize(com.mojang.serialization.Codec.INT)
                    .copyOnDeath()
                    .sync(ModAttachments::toOwnerClient, net.minecraft.network.codec.ByteBufCodecs.VAR_INT)
                    .build());

    /** Skill XP, active skills, purchased nodes, shown class hints (Milestone 7). Synced to the owner for the screen. */
    /** Affinity XP and one-time affinity rewards (Milestone 14d). */
    public static final Supplier<AttachmentType<dev.codexforknowledge.skills.PlayerAffinities>> AFFINITIES = ATTACHMENTS.register("affinities",
            () -> AttachmentType.builder(() -> dev.codexforknowledge.skills.PlayerAffinities.EMPTY)
                    .serialize(dev.codexforknowledge.skills.PlayerAffinities.CODEC)
                    .copyOnDeath()
                    .sync(ModAttachments::toOwnerClient, dev.codexforknowledge.skills.PlayerAffinities.STREAM_CODEC)
                    .build());

    public static final Supplier<AttachmentType<dev.codexforknowledge.skills.PlayerSkills>> SKILLS = ATTACHMENTS.register("skills",
            () -> AttachmentType.builder(() -> dev.codexforknowledge.skills.PlayerSkills.EMPTY)
                    .serialize(dev.codexforknowledge.skills.PlayerSkills.CODEC)
                    .copyOnDeath()
                    .sync(ModAttachments::toOwnerClient, dev.codexforknowledge.skills.PlayerSkills.STREAM_CODEC)
                    .build());

    /** Unlocked classes with their tiers, and the chosen primary/secondary class (Milestone 7c). Synced to the owner. */
    public static final Supplier<AttachmentType<dev.codexforknowledge.skills.ClassData>> CLASSES = ATTACHMENTS.register("classes",
            () -> AttachmentType.builder(() -> dev.codexforknowledge.skills.ClassData.EMPTY)
                    .serialize(dev.codexforknowledge.skills.ClassData.CODEC)
                    .copyOnDeath()
                    .sync(ModAttachments::toOwnerClient, dev.codexforknowledge.skills.ClassData.STREAM_CODEC)
                    .build());

    /** Foods this player has tasted (Gourmet, Milestone 7b). Synced to the owner for food tooltips. */
    public static final Supplier<AttachmentType<java.util.Set<net.minecraft.resources.ResourceLocation>>> EATEN_FOODS = ATTACHMENTS.register("eaten_foods",
            () -> AttachmentType.<java.util.Set<net.minecraft.resources.ResourceLocation>>builder(() -> java.util.Set.of())
                    .serialize(net.minecraft.resources.ResourceLocation.CODEC.listOf().xmap(java.util.Set::copyOf, java.util.List::copyOf))
                    .copyOnDeath()
                    .sync(ModAttachments::toOwnerClient, net.minecraft.resources.ResourceLocation.STREAM_CODEC
                            .apply(net.minecraft.network.codec.ByteBufCodecs.list())
                            .map(java.util.Set::copyOf, java.util.List::copyOf))
                    .build());

    /** Commissions done today and in total, skill XP bought today (Milestone 11). Synced for the board screen. */
    public static final Supplier<AttachmentType<dev.codexforknowledge.economy.CommerceData>> COMMERCE = ATTACHMENTS.register("commerce",
            () -> AttachmentType.builder(() -> dev.codexforknowledge.economy.CommerceData.EMPTY)
                    .serialize(dev.codexforknowledge.economy.CommerceData.CODEC)
                    .copyOnDeath()
                    .sync(ModAttachments::toOwnerClient, dev.codexforknowledge.economy.CommerceData.STREAM_CODEC)
                    .build());

    /** Biomes this player has been to (Exploration XP for each new one). Server-only, kept through death. */
    public static final Supplier<AttachmentType<java.util.Set<net.minecraft.resources.ResourceLocation>>> VISITED_BIOMES = ATTACHMENTS.register("visited_biomes",
            () -> AttachmentType.<java.util.Set<net.minecraft.resources.ResourceLocation>>builder(() -> java.util.Set.of())
                    .serialize(net.minecraft.resources.ResourceLocation.CODEC.listOf().xmap(java.util.Set::copyOf, java.util.List::copyOf))
                    .copyOnDeath()
                    .build());

    /** Items studied at a Research Table and items it hinted at. Synced to the owner for locks, tooltips and the table screen. */
    public static final Supplier<AttachmentType<dev.codexforknowledge.research.PlayerResearch>> RESEARCH = ATTACHMENTS.register("research",
            () -> AttachmentType.builder(() -> dev.codexforknowledge.research.PlayerResearch.EMPTY)
                    .serialize(dev.codexforknowledge.research.PlayerResearch.CODEC)
                    .copyOnDeath()
                    .sync(ModAttachments::toOwnerClient, dev.codexforknowledge.research.PlayerResearch.STREAM_CODEC)
                    .build());

    /** Whether this player already received the starter kits. Server-only, kept through death. */
    public static final Supplier<AttachmentType<Boolean>> STARTER_KIT_GIVEN = ATTACHMENTS.register("starter_kit_given",
            () -> AttachmentType.builder(() -> false).serialize(com.mojang.serialization.Codec.BOOL).copyOnDeath().build());

    private ModAttachments() {}

    /**
     * Sync only to the owning player, and only if that player has a real client that negotiated NeoForge's attachment
     * sync channel. Fake players (Create Deployers, other machines) and test mock players have no such client:
     * sending to them throws "Payload neoforge:sync_attachments may not be sent to the client".
     */
    static boolean toOwnerClient(IAttachmentHolder holder, ServerPlayer to) {
        return holder == to
                && !(to instanceof FakePlayer)
                && to.connection != null
                && to.connection.hasChannel(SyncAttachmentsPayload.TYPE);
    }

    /** Chips taken out of the inventory at death, given back on respawn (Milestone 16, {@link dev.codexforknowledge.item.ChipKeeper}). */
    public static final Supplier<AttachmentType<java.util.List<net.minecraft.world.item.ItemStack>>> KEPT_CHIPS = ATTACHMENTS.register("kept_chips",
            () -> AttachmentType.<java.util.List<net.minecraft.world.item.ItemStack>>builder(() -> java.util.List.of())
                    .serialize(net.minecraft.world.item.ItemStack.CODEC.listOf()).copyOnDeath().build());

    public static void register(IEventBus modBus) {
        ATTACHMENTS.register(modBus);
    }
}
