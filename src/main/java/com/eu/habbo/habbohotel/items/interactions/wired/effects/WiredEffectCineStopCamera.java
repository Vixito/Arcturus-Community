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

public class WiredEffectCineStopCamera extends AbstractWiredCineEffect {
    public static final WiredEffectType type = WiredEffectType.CINE_STOP_CAMERA;

    public WiredEffectCineStopCamera(ResultSet set, Item baseItem) throws SQLException {
        super(set, baseItem);
    }

    public WiredEffectCineStopCamera(int id, int userId, Item item, String extradata, int limitedStack, int limitedSells) {
        super(id, userId, item, extradata, limitedStack, limitedSells);
    }

    @Override
    protected String getCineAction() {
        return "stop";
    }

    @Override
    public WiredEffectType getType() {
        return type;
    }

    @Override
    public boolean execute(RoomUnit roomUnit, Room room, Object[] stuff) {
        if (room == null) return false;
        Habbo target = roomUnit != null ? room.getHabbo(roomUnit) : null;
        if (target != null) {
            WiredCinematicStateManager.setControlled(room.getId(), target.getHabboInfo().getId(), false);
        } else {
            WiredCinematicStateManager.clearRoom(room.getId());
        }
        sendCineEvent(room, target, new THashMap<>());
        return true;
    }
}
