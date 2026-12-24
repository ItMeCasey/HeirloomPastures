package com.itmecasey.heirloompastures.client;

import com.itmecasey.barelycore.api.client.Canvas;
import com.itmecasey.barelycore.api.client.screen.CoreScreen;
import com.itmecasey.barelycore.api.client.widget.ScrollArea;
import com.itmecasey.barelycore.api.theme.Theme;
import com.itmecasey.heirloompastures.Ledger;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;

/** One animal's page in the lineage ledger. */
public final class LedgerScreen extends CoreScreen {
    private static final int LINE = 10;
    private final List<Component> lines;

    public LedgerScreen(Ledger.Page page) {
        super(page.title(), width(page.lines()), Math.min(240, 32 + page.lines().size() * LINE));
        this.lines = page.lines();
    }

    /** Wide enough for the longest line, within the smallest screen. */
    private static int width(List<Component> lines) {
        var font = Minecraft.getInstance().font;
        return com.itmecasey.heirloompastures.Clamp.of(lines.stream().mapToInt(font::width).max().orElse(0) + 32, 200, 300);
    }

    @Override
    public void initWidgets() {
        ScrollArea.Content content = new ScrollArea.Content() {
            @Override
            public int height() {
                return lines.size() * LINE;
            }

            @Override
            public void draw(Canvas canvas, int x, int y, int width, int mouseX, int mouseY) {
                for (int i = 0; i < lines.size(); i++) {
                    canvas.text(lines.get(i), x + 2, y + 1 + i * LINE, canvas.color(Theme.Color.TEXT));
                }
            }
        };
        addRenderableWidget(new ScrollArea(panelLeft() + 6, panelTop() + 18, panelWidth() - 12, panelHeight() - 24, content, getTitle()));
    }
}
