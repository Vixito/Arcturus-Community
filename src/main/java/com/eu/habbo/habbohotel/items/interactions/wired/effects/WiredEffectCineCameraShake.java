package com.eu.habbo.habbohotel.items.interactions.wired.effects;

import com.eu.habbo.habbohotel.items.Item;
import com.eu.habbo.habbohotel.rooms.Room;
import com.eu.habbo.habbohotel.rooms.RoomUnit;
import com.eu.habbo.habbohotel.wired.WiredEffectType;
import gnu.trove.map.hash.THashMap;

import java.sql.ResultSet;
import java.sql.SQLException;

public class WiredEffectCineCameraShake extends AbstractWiredCineEffect {
    public static final WiredEffectType type = WiredEffectType.CINE_CAMERA_SHAKE;

    public WiredEffectCineCameraShake(ResultSet set, Item baseItem) throws SQLException {
        super(set, baseItem);
    }

    public WiredEffectCineCameraShake(int id, int userId, Item item, String extradata, int limitedStack, int limitedSells) {
        super(id, userId, item, extradata, limitedStack, limitedSells);
    }

    @Override
    protected String getCineAction() {
        return "shake";
    }

    @Override
    public WiredEffectType getType() {
        return type;
    }

    @Override
    public boolean execute(RoomUnit roomUnit, Room room, Object[] stuff) {
        if (room == null) return false;
        int intensity = this.param1 > 0 ? Math.max(1, Math.min(20, this.param1)) : 6;
        int duration = this.param2 > 0 ? Math.min(10000, this.param2) : 600;
        THashMap<String, String> params = new THashMap<>();
        params.put("intensity", String.valueOf(intensity));
        params.put("durationMs", String.valueOf(duration));
        sendCineEvent(room, roomUnit, params);
        return true;
    }
}
