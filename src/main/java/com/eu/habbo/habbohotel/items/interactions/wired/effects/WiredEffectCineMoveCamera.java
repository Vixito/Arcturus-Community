package com.eu.habbo.habbohotel.items.interactions.wired.effects;

import com.eu.habbo.habbohotel.items.Item;
import com.eu.habbo.habbohotel.rooms.Room;
import com.eu.habbo.habbohotel.rooms.RoomUnit;
import com.eu.habbo.habbohotel.wired.WiredEffectType;
import gnu.trove.map.hash.THashMap;

import java.sql.ResultSet;
import java.sql.SQLException;

public class WiredEffectCineMoveCamera extends AbstractWiredCineEffect {
    public static final WiredEffectType type = WiredEffectType.CINE_MOVE_CAMERA;

    public WiredEffectCineMoveCamera(ResultSet set, Item baseItem) throws SQLException {
        super(set, baseItem);
    }

    public WiredEffectCineMoveCamera(int id, int userId, Item item, String extradata, int limitedStack, int limitedSells) {
        super(id, userId, item, extradata, limitedStack, limitedSells);
    }

    @Override
    protected String getCineAction() {
        return "move";
    }

    @Override
    public WiredEffectType getType() {
        return type;
    }

    @Override
    public boolean execute(RoomUnit roomUnit, Room room, Object[] stuff) {
        if (room == null) return false;
        int duration = this.param3 > 0 ? Math.min(15000, this.param3) : 600;
        THashMap<String, String> params = new THashMap<>();
        params.put("x", String.valueOf(this.param1));
        params.put("y", String.valueOf(this.param2));
        params.put("durationMs", String.valueOf(duration));
        sendCineEvent(room, roomUnit, params);
        return true;
    }
}
