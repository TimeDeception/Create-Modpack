package dev.codexforknowledge.knowledge;

import java.util.List;
import java.util.Map;
import net.minecraft.resources.ResourceLocation;

/** Outcome of teaching a set of entries to one player. */
public record TeachResult(
        List<ResourceLocation> learned,
        List<ResourceLocation> alreadyKnown,
        Map<ResourceLocation, List<ResourceLocation>> blocked, // entry -> missing prerequisites
        List<ResourceLocation> unknown) {

    public boolean learnedAnything() {
        return !learned.isEmpty();
    }
}
