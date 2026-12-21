package dev.codexforknowledge.chapter;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.List;
import java.util.Optional;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;

/**
 * A release chapter, loaded from data/<ns>/codexforknowledge/chapter/<id>.json (see docs/CHAPTERS.md).
 * {@code mods} lists the mods whose content belongs to this chapter. While the server's current chapter
 * (config {@code currentChapter}) is lower than {@code number}, those mods are locked as a whole for players who
 * don't hold the chapter's stage; items and recipes taught by knowledge entries are exempt (they have their own locks).
 * Mods listed in no chapter (libraries, quality of life) are never locked.
 *
 * <pre>{"number": 2, "title": "Industry", "mods": ["oritech", "tfmg"]}</pre>
 */
public record Chapter(int number, Optional<Component> title, List<String> mods) {
    public static final Codec<Chapter> CODEC = RecordCodecBuilder.create(i -> i.group(
            Codec.INT.fieldOf("number").forGetter(Chapter::number),
            ComponentSerialization.CODEC.optionalFieldOf("title").forGetter(Chapter::title),
            Codec.STRING.listOf().optionalFieldOf("mods", List.of()).forGetter(Chapter::mods)
    ).apply(i, Chapter::new));
}
