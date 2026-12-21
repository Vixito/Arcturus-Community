package com.eu.habbo.habbohotel.items.interactions.wired.extra;

import com.eu.habbo.habbohotel.items.Item;
import com.eu.habbo.habbohotel.items.interactions.InteractionWiredExtra;
import com.eu.habbo.habbohotel.rooms.Room;
import com.eu.habbo.habbohotel.rooms.RoomUnit;
import com.eu.habbo.habbohotel.rooms.variables.RoomVariable;
import com.eu.habbo.habbohotel.rooms.variables.VariableScope;
import com.eu.habbo.habbohotel.users.Habbo;
import com.eu.habbo.messages.ServerMessage;
import com.eu.habbo.messages.outgoing.generic.alerts.BubbleAlertComposer;
import gnu.trove.map.hash.THashMap;

import java.sql.ResultSet;
import java.sql.SQLException;

public abstract class WiredExtraVarFx extends InteractionWiredExtra {
    public WiredExtraVarFx(ResultSet set, Item baseItem) throws SQLException {
        super(set, baseItem);
    }

    public WiredExtraVarFx(int id, int userId, Item item, String extradata, int limitedStack, int limitedSells) {
        super(id, userId, item, extradata, limitedStack, limitedSells);
    }

    public abstract String getFxMode();

    public void emitUpdate(Room room, Habbo target, String varName, int value, int maxValue) {
        if (room == null) return;
        String label = (this.getExtradata() != null && !this.getExtradata().trim().isEmpty())
                ? this.getExtradata().trim()
                : (varName != null && !varName.isEmpty() ? varName : getFxMode().toUpperCase());

        THashMap<String, String> params = new THashMap<>();
        params.put("roomId", String.valueOf(room.getId()));
        params.put("itemId", String.valueOf(this.getId()));
        params.put("mode", getFxMode());
        params.put("label", label.length() > 40 ? label.substring(0, 40) : label);
        params.put("value", String.valueOf(value));
        params.put("maxValue", String.valueOf(Math.max(1, maxValue)));

        if (target != null && target.getClient() != null) {
            target.getClient().sendResponse(new BubbleAlertComposer("wired.varfx.update", params));
        } else {
            for (Habbo h : room.getHabbos()) {
                if (h != null && h.getClient() != null) {
                    h.getClient().sendResponse(new BubbleAlertComposer("wired.varfx.update", params));
                }
            }
        }
    }

    public static void broadcastForVariable(Room room, Habbo habbo, String varName) {
        if (room == null || room.getRoomSpecialTypes() == null || room.getVariableManager() == null) return;
        for (InteractionWiredExtra extra : room.getRoomSpecialTypes().getExtras()) {
            if (extra instanceof WiredExtraVarFx) {
                WiredExtraVarFx fx = (WiredExtraVarFx) extra;
                String configured = fx.getExtradata() != null ? fx.getExtradata().trim() : "";
                if (!configured.isEmpty() && !configured.equalsIgnoreCase(varName) && !configured.equals("0")) {
                    continue;
                }
                RoomVariable v = null;
                if (habbo != null) {
                    v = room.getVariableManager().getRoomVariable(varName, habbo.getHabboInfo().getId(), VariableScope.USER);
                }
                if (v == null) {
                    v = room.getVariableManager().getRoomVariable(varName, room.getId(), VariableScope.ROOM);
                }
                if (v != null && v.hasValue()) {
                    fx.emitUpdate(room, habbo, varName, v.getValue(), 100);
                }
            }
        }
    }

    @Override
    public boolean execute(RoomUnit roomUnit, Room room, Object[] stuff) {
        if (room == null) return false;
        Habbo target = roomUnit != null ? room.getHabbo(roomUnit) : null;
        String varName = this.getExtradata() != null ? this.getExtradata().trim() : getFxMode();
        int val = 0;
        if (room.getVariableManager() != null && !varName.isEmpty()) {
            RoomVariable v = target != null ? room.getVariableManager().getRoomVariable(varName, target.getHabboInfo().getId(), VariableScope.USER) : null;
            if (v == null) v = room.getVariableManager().getRoomVariable(varName, room.getId(), VariableScope.ROOM);
            if (v != null && v.hasValue()) val = v.getValue();
        }
        emitUpdate(room, target, varName, val, 100);
        return true;
    }

    @Override
    public String getWiredData() {
        return this.getExtradata();
    }

    @Override
    public void serializeWiredData(ServerMessage message, Room room) {
    }

    @Override
    public void loadWiredData(ResultSet set, Room room) throws SQLException {
    }

    @Override
    public void onPickUp() {
    }

    @Override
    public void onWalk(RoomUnit roomUnit, Room room, Object[] objects) throws Exception {
    }
}
