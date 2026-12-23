package com.itmecasey.heirloompastures.neoforge.compat;

import com.itmecasey.heirloompastures.neoforge.CareBlockEntity;
import com.itmecasey.smwti.api.CommonRegistration;
import com.itmecasey.smwti.api.ISmwtiPlugin;
import com.itmecasey.smwti.api.SmwtiPlugin;
import com.itmecasey.smwti.api.Tooltip;
import java.util.List;

/** Show Me What This Is finds this by its annotation, so nothing here loads without it. */
@SmwtiPlugin
public class HeirloomSmwtiPlugin implements ISmwtiPlugin {
    @Override
    public void register(CommonRegistration registration) {
        registration.serverEntity((tooltip, level, entity, detailed) -> add(tooltip, LookAt.animal(entity)));
        registration.serverBlock((tooltip, level, pos, entity, detailed) -> {
            if (entity instanceof CareBlockEntity care) {
                add(tooltip, LookAt.block(care, detailed));
            }
        });
    }

    private static void add(Tooltip tooltip, List<LookAt.Row> rows) {
        for (LookAt.Row row : rows) {
            if (row.bar()) {
                tooltip.bar(row.text(), row.fraction(), row.color());
            } else {
                tooltip.add(row.text());
            }
        }
    }
}
