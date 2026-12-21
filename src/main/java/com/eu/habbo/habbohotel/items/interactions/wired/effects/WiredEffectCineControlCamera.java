package com.eu.habbo.habbohotel.items.interactions.wired.effects;

import com.eu.habbo.habbohotel.items.Item;
import com.eu.habbo.habbohotel.rooms.Room;
import com.eu.habbo.habbohotel.rooms.RoomUnit;
import com.eu.habbo.habbohotel.users.Habbo;
import com.eu.habbo.habbohotel.wired.WiredCinematicStateManager;
import com.eu.habbo.habbohotel.wired.WiredEffectType;
import gnu.trove.map.hash.THashMap;

import java.sql.ResultSet;
import java.sql.SQLException;

public class WiredEffectCineControlCamera extends AbstractWiredCineEffect {
    public static final WiredEffectType type = WiredEffectType.CINE_CONTROL_CAMERA;

    public WiredEffectCineControlCamera(ResultSet set, Item baseItem) throws SQLException {
        super(set, baseItem);
    }

    public WiredEffectCineControlCamera(int id, int userId, Item item, String extradata, int limitedStack, int limitedSells) {
        super(id, userId, item, extradata, limitedStack, limitedSells);
    }

    @Override
    protected String getCineAction() {
        return "control";
    }

    @Override
    public WiredEffectType getType() {
        return type;
    }

    @Override
    public boolean execute(RoomUnit roomUnit, Room room, Object[] stuff) {
        if (room == null) return false;
        THashMap<String, String> params = new THashMap<>();
        params.put("lockInput", this.param1 == 0 ? "1" : "0");
        params.put("letterbox", this.param2 == 0 ? "1" : "0");
        params.put("allowSkip", this.param3 == 1 ? "1" : "0");

        Habbo target = roomUnit != null ? room.getHabbo(roomUnit) : null;
        if (target != null) {
            WiredCinematicStateManager.setControlled(room.getId(), target.getHabboInfo().getId(), true);
        } else {
            for (Habbo h : room.getHabbos()) {
                if (h != null) WiredCinematicStateManager.setControlled(room.getId(), h.getHabboInfo().getId(), true);
            }
        }
        sendCineEvent(room, target, params);
        return true;
    }
}
