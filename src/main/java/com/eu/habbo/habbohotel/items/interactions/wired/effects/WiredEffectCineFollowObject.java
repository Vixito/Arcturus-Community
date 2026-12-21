package com.eu.habbo.habbohotel.items.interactions.wired.effects;

import com.eu.habbo.habbohotel.items.Item;
import com.eu.habbo.habbohotel.rooms.Room;
import com.eu.habbo.habbohotel.rooms.RoomUnit;
import com.eu.habbo.habbohotel.wired.WiredEffectType;
import gnu.trove.map.hash.THashMap;

import java.sql.ResultSet;
import java.sql.SQLException;

public class WiredEffectCineFollowObject extends AbstractWiredCineEffect {
    public static final WiredEffectType type = WiredEffectType.CINE_FOLLOW_OBJECT;

    public WiredEffectCineFollowObject(ResultSet set, Item baseItem) throws SQLException {
        super(set, baseItem);
    }

    public WiredEffectCineFollowObject(int id, int userId, Item item, String extradata, int limitedStack, int limitedSells) {
        super(id, userId, item, extradata, limitedStack, limitedSells);
    }

    @Override
    protected String getCineAction() {
        return "follow";
    }

    @Override
    public WiredEffectType getType() {
        return type;
    }

    @Override
    public boolean execute(RoomUnit roomUnit, Room room, Object[] stuff) {
        if (room == null) return false;
        THashMap<String, String> params = new THashMap<>();
        params.put("targetType", this.param1 == 1 ? "furni" : "user");
        params.put("targetId", String.valueOf(roomUnit != null ? roomUnit.getId() : 0));
        sendCineEvent(room, roomUnit, params);
        return true;
    }
}
