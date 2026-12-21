package com.eu.habbo.habbohotel.items.interactions.wired.effects;

import com.eu.habbo.habbohotel.items.Item;
import com.eu.habbo.habbohotel.rooms.Room;
import com.eu.habbo.habbohotel.rooms.RoomUnit;
import com.eu.habbo.habbohotel.wired.WiredEffectType;
import gnu.trove.map.hash.THashMap;

import java.sql.ResultSet;
import java.sql.SQLException;

public class WiredEffectCineZoomCamera extends AbstractWiredCineEffect {
    public static final WiredEffectType type = WiredEffectType.CINE_ZOOM_CAMERA;

    public WiredEffectCineZoomCamera(ResultSet set, Item baseItem) throws SQLException {
        super(set, baseItem);
    }

    public WiredEffectCineZoomCamera(int id, int userId, Item item, String extradata, int limitedStack, int limitedSells) {
        super(id, userId, item, extradata, limitedStack, limitedSells);
    }

    @Override
    protected String getCineAction() {
        return "zoom";
    }

    @Override
    public WiredEffectType getType() {
        return type;
    }

    @Override
    public boolean execute(RoomUnit roomUnit, Room room, Object[] stuff) {
        if (room == null) return false;
        int zoom = this.param1 > 0 ? Math.max(50, Math.min(300, this.param1)) : 100;
        int duration = this.param2 > 0 ? Math.min(15000, this.param2) : 500;
        THashMap<String, String> params = new THashMap<>();
        params.put("zoom", String.valueOf(zoom));
        params.put("durationMs", String.valueOf(duration));
        sendCineEvent(room, roomUnit, params);
        return true;
    }
}
