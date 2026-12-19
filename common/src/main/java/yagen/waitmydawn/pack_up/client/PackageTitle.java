package yagen.waitmydawn.pack_up.client;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.network.chat.Component;
import yagen.waitmydawn.pack_up.Platform;
import yagen.waitmydawn.pack_up.menu.LootMenu;
import yagen.waitmydawn.pack_up.network.ClientAction;

final class PackageTitle extends EditBox {
    private final Font font;

    PackageTitle(Font font, int x, int y, int width) {
        super(font, x, y, width, font.lineHeight + 2, ScreenActions.label("rename_package"));
        this.font = font;
        setMaxLength(ClientAction.MAX_NAME_LENGTH);
        setVisible(false);
    }

    boolean pointsAt(LootMenu menu, Component title, double x, double y) {
        return !menu.canPack() && x >= getX() + 4 && x < getX() + 4 + font.width(caption(menu, title))
                && y >= getY() && y < getY() + getHeight();
    }

    String caption(LootMenu menu, Component fallback) {
        return font.plainSubstrByWidth(menu.packageTitle(fallback).getString(), getWidth() - 8);
    }

    void begin(LootMenu menu, Component title) {
        setValue(menu.packageTitle(title).getString());
        setVisible(true);
        setHighlightPos(0);
    }

    void finish(LootMenu menu, boolean submit) {
        if (submit) Platform.send(ClientAction.rename(menu.containerId, getValue()));
        setVisible(false);
        setFocused(false);
    }
}
