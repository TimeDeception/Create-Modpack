package dev.codexforknowledge.knowledge;

import net.minecraft.resources.ResourceLocation;

/**
 * AStages stage names used by the Codex. Dots, letters, digits, '_' and '-' only, so they also work in
 * /astages commands. Every Codex stage starts with "codex." so login reconciliation can tell them apart.
 */
public final class Stages {
    public static final String PREFIX = "codex.";
    public static final String CHAPTER_PREFIX = PREFIX + "chapter.";

    private Stages() {}

    /** codexforknowledge:scribing/basics -> codex.codexforknowledge.scribing.basics */
    public static String forEntry(ResourceLocation id) {
        return PREFIX + id.getNamespace() + "." + id.getPath().replace('/', '.');
    }

    public static String forChapter(int number) {
        return CHAPTER_PREFIX + number;
    }
}
