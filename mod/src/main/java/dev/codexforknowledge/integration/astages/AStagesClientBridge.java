package dev.codexforknowledge.integration.astages;

import com.alessandro.astages.api.holder.AClientHolder;
import com.alessandro.astages.api.util.AStagesClientUtils;

/** Client-side stage checks. Only call when AStages is loaded (see ClientLocks). */
public final class AStagesClientBridge {
    private AStagesClientBridge() {}

    public static boolean hasStage(String stage) {
        return AStagesClientUtils.hasStage(AClientHolder.serverAndPlayer(), stage);
    }
}
