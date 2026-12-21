package com.eu.habbo.habbohotel.items.interactions.wired.effects;

import com.eu.habbo.habbohotel.items.Item;
import com.eu.habbo.habbohotel.rooms.Room;
import com.eu.habbo.habbohotel.rooms.RoomUnit;
import com.eu.habbo.habbohotel.wired.WiredEffectType;
import gnu.trove.map.hash.THashMap;

import java.sql.ResultSet;
import java.sql.SQLException;

public class WiredEffectCineCutsceneOptions extends AbstractWiredCineEffect {
    public static final WiredEffectType type = WiredEffectType.CINE_CUTSCENE_OPTIONS;

    public WiredEffectCineCutsceneOptions(ResultSet set, Item baseItem) throws SQLException {
        super(set, baseItem);
    }

    public WiredEffectCineCutsceneOptions(int id, int userId, Item item, String extradata, int limitedStack, int limitedSells) {
        super(id, userId, item, extradata, limitedStack, limitedSells);
    }

    @Override
    protected String getCineAction() {
        return "options";
    }

    @Override
    public WiredEffectType getType() {
        return type;
    }

    @Override
    public boolean execute(RoomUnit roomUnit, Room room, Object[] stuff) {
        if (room == null) return false;
        THashMap<String, String> params = new THashMap<>();
        params.put("letterbox", this.param1 == 0 ? "1" : "0");
        params.put("allowSkip", this.param2 == 1 ? "1" : "0");
        sendCineEvent(room, roomUnit, params);
        return true;
    }
}
