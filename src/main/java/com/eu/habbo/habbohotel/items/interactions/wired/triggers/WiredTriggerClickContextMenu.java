package com.eu.habbo.habbohotel.items.interactions.wired.triggers;

import com.eu.habbo.habbohotel.items.Item;
import com.eu.habbo.habbohotel.items.interactions.InteractionWiredTrigger;
import com.eu.habbo.habbohotel.rooms.Room;
import com.eu.habbo.habbohotel.rooms.RoomUnit;
import com.eu.habbo.habbohotel.wired.WiredHandler;
import com.eu.habbo.habbohotel.wired.WiredTriggerType;
import com.eu.habbo.messages.ClientMessage;
import com.eu.habbo.messages.ServerMessage;

import java.sql.ResultSet;
import java.sql.SQLException;

public class WiredTriggerClickContextMenu extends InteractionWiredTrigger {
    private static final WiredTriggerType type = WiredTriggerType.CLICK_CONTEXT_MENU;

    private String buttonId = "";

    public WiredTriggerClickContextMenu(ResultSet set, Item baseItem) throws SQLException {
        super(set, baseItem);
    }

    public WiredTriggerClickContextMenu(int id, int userId, Item item, String extradata, int limitedStack, int limitedSells) {
        super(id, userId, item, extradata, limitedStack, limitedSells);
    }

    @Override
    public boolean execute(RoomUnit roomUnit, Room room, Object[] stuff) {
        if (stuff == null || stuff.length == 0 || !(stuff[0] instanceof String)) return false;
        String clickedId = ((String) stuff[0]).trim();
        String expected = this.buttonId != null ? this.buttonId.trim() : "";
        if (expected.isEmpty() || expected.equals("*")) return !clickedId.isEmpty();
        return clickedId.equalsIgnoreCase(expected);
    }

    @Override
    public String getWiredData() {
        return WiredHandler.getGsonBuilder().create().toJson(new JsonData(this.buttonId));
    }

    @Override
    public void loadWiredData(ResultSet set, Room room) throws SQLException {
        this.buttonId = "";
        String wiredData = set.getString("wired_data");
        if (wiredData != null && wiredData.startsWith("{")) {
            JsonData data = WiredHandler.getGsonBuilder().create().fromJson(wiredData, JsonData.class);
            if (data != null && data.buttonId != null) this.buttonId = data.buttonId;
        }
    }

    @Override
    public void onPickUp() {
        this.buttonId = "";
    }

    @Override
    public WiredTriggerType getType() {
        return type;
    }

    @Override
    public void serializeWiredData(ServerMessage message, Room room) {
        message.appendBoolean(false);
        message.appendInt(0);
        message.appendInt(0);
        message.appendInt(this.getBaseItem().getSpriteId());
        message.appendInt(this.getId());
        message.appendString(this.buttonId != null ? this.buttonId : "");
        message.appendInt(0);
        message.appendInt(0);
        message.appendInt(this.getType().code);
        message.appendInt(0);
        message.appendInt(0);
    }

    @Override
    public boolean saveData(ClientMessage packet) {
        int intCount = packet.readInt();
        for (int i = 0; i < intCount; i++) packet.readInt();
        String id = packet.readString();
        if (id == null) id = "";
        id = id.trim();
        if (id.length() > 48) id = id.substring(0, 48);
        this.buttonId = id;
        return true;
    }

    @Override
    public boolean isTriggeredByRoomUnit() {
        return true;
    }

    static class JsonData {
        String buttonId;

        public JsonData(String buttonId) {
            this.buttonId = buttonId;
        }
    }
}
