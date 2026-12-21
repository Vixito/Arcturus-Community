package com.eu.habbo.habbohotel.items.interactions.wired.triggers;

import com.eu.habbo.habbohotel.items.Item;
import com.eu.habbo.habbohotel.rooms.Room;
import com.eu.habbo.habbohotel.rooms.RoomUnit;
import com.eu.habbo.habbohotel.rooms.variables.VariableScope;
import com.eu.habbo.habbohotel.wired.WiredTriggerType;

import java.sql.ResultSet;
import java.sql.SQLException;

public class WiredTriggerReceiveDataframe extends WiredTriggerReceiveMessage {
    public static final WiredTriggerType type = WiredTriggerType.RECEIVE_DATAFRAME;

    public WiredTriggerReceiveDataframe(ResultSet set, Item baseItem) throws SQLException {
        super(set, baseItem);
    }

    public WiredTriggerReceiveDataframe(int id, int userId, Item item, String extradata, int limitedStack, int limitedSells) {
        super(id, userId, item, extradata, limitedStack, limitedSells);
    }

    @Override
    public boolean execute(RoomUnit roomUnit, Room room, Object[] stuff) {
        if (!super.execute(roomUnit, room, stuff)) {
            return false;
        }
        if (room != null && room.getVariableManager() != null && stuff.length >= 2 && stuff[1] instanceof String) {
            String frame = (String) stuff[1];
            for (String pair : frame.split(";")) {
                int eq = pair.indexOf('=');
                if (eq > 0) {
                    String k = pair.substring(0, eq).trim();
                    try {
                        int val = Integer.parseInt(pair.substring(eq + 1).trim());
                        room.getVariableManager().modifyVariable(k, room.getId(), VariableScope.ROOM, 0, val, roomUnit, null, null);
                    } catch (NumberFormatException ignored) {
                    }
                }
            }
        }
        return true;
    }

    @Override
    public WiredTriggerType getType() {
        return type;
    }
}
