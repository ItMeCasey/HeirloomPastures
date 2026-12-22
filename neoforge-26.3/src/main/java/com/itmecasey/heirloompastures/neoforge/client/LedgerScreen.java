package com.itmecasey.heirloompastures.neoforge.client;

import com.itmecasey.barelycore.api.client.Canvas;
import com.itmecasey.barelycore.api.client.screen.CoreScreen;
import com.itmecasey.barelycore.api.theme.Theme;
import com.itmecasey.heirloompastures.neoforge.Ledger;
import java.util.List;
import net.minecraft.network.chat.Component;

/** One animal's page in the lineage ledger. */
public final class LedgerScreen extends CoreScreen {
    private static final int LINE = 10;
    private final List<Component> lines;

    public LedgerScreen(Ledger.Page page) {
        super(page.title(), 200, Math.min(240, 28 + page.lines().size() * LINE));
        this.lines = page.lines();
    }

    @Override
    protected void drawBackground(Canvas canvas, int mouseX, int mouseY, float partialTick) {
        super.drawBackground(canvas, mouseX, mouseY, partialTick);
        int y = panelTop() + 20;
        for (Component line : lines) {
            if (y + LINE > panelTop() + panelHeight()) {
                break;
            }
            canvas.text(line, panelLeft() + 8, y, canvas.color(Theme.Color.TEXT));
            y += LINE;
        }
    }
}
