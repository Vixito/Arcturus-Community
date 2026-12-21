package com.eu.habbo.habbohotel.items.interactions.wired.effects;

import com.eu.habbo.habbohotel.items.Item;
import com.eu.habbo.habbohotel.rooms.Room;
import com.eu.habbo.habbohotel.rooms.RoomUnit;
import com.eu.habbo.habbohotel.rooms.variables.RoomVariable;
import com.eu.habbo.habbohotel.rooms.variables.VariableScope;
import com.eu.habbo.habbohotel.users.Habbo;
import com.eu.habbo.habbohotel.wired.WiredEffectType;
import com.eu.habbo.habbohotel.wired.WiredLinkBus;

import java.sql.ResultSet;
import java.sql.SQLException;

public class WiredEffectSendDataframe extends AbstractWiredCineEffect {
    public static final WiredEffectType type = WiredEffectType.SEND_DATAFRAME;

    public WiredEffectSendDataframe(ResultSet set, Item baseItem) throws SQLException {
        super(set, baseItem);
    }

    public WiredEffectSendDataframe(int id, int userId, Item item, String extradata, int limitedStack, int limitedSells) {
        super(id, userId, item, extradata, limitedStack, limitedSells);
    }

    @Override
    protected String getCineAction() {
        return "send_dataframe";
    }

    @Override
    public WiredEffectType getType() {
        return type;
    }

    @Override
    public boolean execute(RoomUnit roomUnit, Room room, Object[] stuff) {
        if (room == null) return false;
        String raw = this.textData != null ? this.textData.trim() : "";
        if (raw.isEmpty()) return false;
        String channel = "default";
        String varList = "";
        int sep = raw.indexOf('|');
        if (sep > 0) {
            channel = raw.substring(0, sep).trim();
            varList = raw.substring(sep + 1).trim();
        } else {
            channel = raw;
        }
        Habbo target = roomUnit != null ? room.getHabbo(roomUnit) : null;
        StringBuilder frame = new StringBuilder();
        if (!varList.isEmpty() && room.getVariableManager() != null) {
            for (String name : varList.split(",")) {
                String vn = name.trim();
                if (vn.isEmpty()) continue;
                RoomVariable v = target != null ? room.getVariableManager().getRoomVariable(vn, target.getHabboInfo().getId(), VariableScope.USER) : null;
                if (v == null) v = room.getVariableManager().getRoomVariable(vn, room.getId(), VariableScope.ROOM);
                if (frame.length() > 0) frame.append(";");
                frame.append(vn).append("=").append(v != null && v.hasValue() ? v.getValue() : 0);
            }
        }
        WiredLinkBus.publish(room.getOwnerId(), channel, frame.toString(), true, room, roomUnit);
        return true;
    }
}
