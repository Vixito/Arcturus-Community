package com.eu.habbo.habbohotel.items.interactions.wired.effects;

import com.eu.habbo.habbohotel.items.Item;
import com.eu.habbo.habbohotel.rooms.Room;
import com.eu.habbo.habbohotel.rooms.RoomUnit;
import com.eu.habbo.habbohotel.wired.WiredEffectType;
import gnu.trove.map.hash.THashMap;

import java.sql.ResultSet;
import java.sql.SQLException;

public class WiredEffectCineCameraFx extends AbstractWiredCineEffect {
    public static final WiredEffectType type = WiredEffectType.CINE_CAMERA_FX;

    public WiredEffectCineCameraFx(ResultSet set, Item baseItem) throws SQLException {
        super(set, baseItem);
    }

    public WiredEffectCineCameraFx(int id, int userId, Item item, String extradata, int limitedStack, int limitedSells) {
        super(id, userId, item, extradata, limitedStack, limitedSells);
    }

    @Override
    protected String getCineAction() {
        return "fx";
    }

    @Override
    public WiredEffectType getType() {
        return type;
    }

    @Override
    public boolean execute(RoomUnit roomUnit, Room room, Object[] stuff) {
        if (room == null) return false;
        String fx = (this.textData != null && !this.textData.trim().isEmpty()) ? this.textData.trim().toLowerCase() : "none";
        int intensity = Math.max(0, Math.min(100, this.param1 > 0 ? this.param1 : 80));
        int duration = Math.max(0, Math.min(30000, this.param2));
        THashMap<String, String> params = new THashMap<>();
        params.put("fxType", fx);
        params.put("intensity", String.valueOf(intensity));
        params.put("durationMs", String.valueOf(duration));
        sendCineEvent(room, roomUnit, params);
        return true;
    }
}
