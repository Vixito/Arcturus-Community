package com.eu.habbo.habbohotel.items.interactions.wired.effects;

import com.eu.habbo.habbohotel.items.Item;
import com.eu.habbo.habbohotel.rooms.Room;
import com.eu.habbo.habbohotel.rooms.RoomChatMessageBubbles;
import com.eu.habbo.habbohotel.rooms.RoomUnit;
import com.eu.habbo.habbohotel.users.Habbo;
import com.eu.habbo.habbohotel.wired.WiredEffectType;

import java.sql.ResultSet;
import java.sql.SQLException;

public class WiredEffectNegLog extends AbstractWiredCineEffect {
    public static final WiredEffectType type = WiredEffectType.NEG_LOG;

    public WiredEffectNegLog(ResultSet set, Item baseItem) throws SQLException { super(set, baseItem); }
    public WiredEffectNegLog(int id, int userId, Item item, String extradata, int limitedStack, int limitedSells) { super(id, userId, item, extradata, limitedStack, limitedSells); }

    @Override protected String getCineAction() { return "neg_log"; }
    @Override public WiredEffectType getType() { return type; }

    @Override
    public boolean execute(RoomUnit roomUnit, Room room, Object[] stuff) {
        if (room == null) return false;
        Habbo owner = room.getHabbo(room.getOwnerId());
        if (owner == null) return true;
        Habbo actor = roomUnit != null ? room.getHabbo(roomUnit) : null;
        String msg = interpolateText(this.textData != null && !this.textData.isEmpty() ? this.textData : "Fallo de condición", room, actor);
        owner.whisper("[WIRED WARN] " + msg, RoomChatMessageBubbles.ALERT);
        return true;
    }
}
