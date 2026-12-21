package com.eu.habbo.habbohotel.items.interactions.wired.effects;

import com.eu.habbo.habbohotel.items.Item;
import com.eu.habbo.habbohotel.rooms.Room;
import com.eu.habbo.habbohotel.rooms.RoomUnit;
import com.eu.habbo.habbohotel.wired.WiredEffectType;
import gnu.trove.map.hash.THashMap;

import java.sql.ResultSet;
import java.sql.SQLException;

public class WiredEffectCineDarkness extends AbstractWiredCineEffect {
    public static final WiredEffectType type = WiredEffectType.CINE_DARKNESS;

    public WiredEffectCineDarkness(ResultSet set, Item baseItem) throws SQLException {
        super(set, baseItem);
    }

    public WiredEffectCineDarkness(int id, int userId, Item item, String extradata, int limitedStack, int limitedSells) {
        super(id, userId, item, extradata, limitedStack, limitedSells);
    }

    @Override
    protected String getCineAction() {
        return "darkness";
    }

    @Override
    public WiredEffectType getType() {
        return type;
    }

    @Override
    public boolean execute(RoomUnit roomUnit, Room room, Object[] stuff) {
        if (room == null) return false;
        int opacity = Math.max(0, Math.min(100, this.param1));
        int radius = Math.max(0, Math.min(100, this.param2 > 0 ? this.param2 : 35));
        THashMap<String, String> params = new THashMap<>();
        params.put("opacity", String.valueOf(opacity));
        params.put("radius", String.valueOf(radius));
        sendCineEvent(room, roomUnit, params);
        return true;
    }
}
