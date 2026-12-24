package com.itmecasey.heirloompastures.dev;

import com.itmecasey.heirloompastures.CareBlockEntity;
import java.util.List;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;

/** Only loaded when Show Me What This Is is installed. */
final class SmwtiCheck {
    static void run(ServerLevel level, Entity animal, CareBlockEntity trough) {
        var tooltip = new com.itmecasey.smwti.api.Tooltip();
        com.itmecasey.smwti.api.SmwtiApi.serverEntityProviders().forEach(provider -> provider.collect(tooltip, level, animal, false));
        com.itmecasey.smwti.api.SmwtiApi.serverBlockProviders()
                .forEach(provider -> provider.collect(tooltip, level, trough.getBlockPos(), trough, false));
        List<String> lines = tooltip.lines().stream().map(line -> line.text().getString()).toList();
        if (!lines.contains("Breed: Hereford") || !lines.contains("Feed: 5 / 16")) {
            throw new IllegalStateException("SMWTI lines: " + lines);
        }
    }
}
