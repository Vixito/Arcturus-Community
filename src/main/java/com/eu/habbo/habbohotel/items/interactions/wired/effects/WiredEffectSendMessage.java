package com.eu.habbo.habbohotel.items.interactions.wired.effects;

import com.eu.habbo.habbohotel.items.Item;
import com.eu.habbo.habbohotel.rooms.Room;
import com.eu.habbo.habbohotel.rooms.RoomUnit;
import com.eu.habbo.habbohotel.users.Habbo;
import com.eu.habbo.habbohotel.wired.WiredEffectType;
import com.eu.habbo.habbohotel.wired.WiredLinkBus;

import java.sql.ResultSet;
import java.sql.SQLException;

public class WiredEffectSendMessage extends AbstractWiredCineEffect {
    public static final WiredEffectType type = WiredEffectType.SEND_MESSAGE;

    public WiredEffectSendMessage(ResultSet set, Item baseItem) throws SQLException {
        super(set, baseItem);
    }

    public WiredEffectSendMessage(int id, int userId, Item item, String extradata, int limitedStack, int limitedSells) {
        super(id, userId, item, extradata, limitedStack, limitedSells);
    }

    @Override
    protected String getCineAction() {
        return "send_message";
    }

    @Override
    public WiredEffectType getType() {
        return type;
    }

    @Override
    public boolean execute(RoomUnit roomUnit, Room room, Object[] stuff) {
        if (room == null) return false;
        String raw = this.textData != null ? this.textData.trim() : "";
        if (raw.isEmpty()) return false;
        String channel = "default";
        String msg = raw;
        int sep = raw.indexOf('|');
        if (sep > 0) {
            channel = raw.substring(0, sep).trim();
            msg = raw.substring(sep + 1).trim();
        }
        Habbo target = roomUnit != null ? room.getHabbo(roomUnit) : null;
        WiredLinkBus.publish(room.getOwnerId(), channel, interpolateText(msg, room, target), false, room, roomUnit);
        return true;
    }
}
