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

public class WiredTriggerUiInput extends InteractionWiredTrigger {
    private static final WiredTriggerType type = WiredTriggerType.UI_INPUT;

    private String inputId = "";

    public WiredTriggerUiInput(ResultSet set, Item baseItem) throws SQLException {
        super(set, baseItem);
    }

    public WiredTriggerUiInput(int id, int userId, Item item, String extradata, int limitedStack, int limitedSells) {
        super(id, userId, item, extradata, limitedStack, limitedSells);
    }

    @Override
    public boolean execute(RoomUnit roomUnit, Room room, Object[] stuff) {
        if (stuff == null || stuff.length == 0 || !(stuff[0] instanceof String)) {
            return false;
        }
        String received = ((String) stuff[0]).trim();
        String expected = this.inputId != null ? this.inputId.trim() : "";
        if (expected.isEmpty() || expected.equals("*")) {
            return !received.isEmpty();
        }
        return received.equalsIgnoreCase(expected);
    }

    @Override
    public String getWiredData() {
        return WiredHandler.getGsonBuilder().create().toJson(new JsonData(this.inputId));
    }

    @Override
    public void loadWiredData(ResultSet set, Room room) throws SQLException {
        this.inputId = "";
        String wiredData = set.getString("wired_data");
        if (wiredData != null && wiredData.startsWith("{")) {
            JsonData data = WiredHandler.getGsonBuilder().create().fromJson(wiredData, JsonData.class);
            if (data != null && data.inputId != null) {
                this.inputId = data.inputId;
            }
        }
    }

    @Override
    public void onPickUp() {
        this.inputId = "";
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
        message.appendString(this.inputId != null ? this.inputId : "");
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

        String newInput = packet.readString();
        if (newInput == null) newInput = "";
        newInput = newInput.trim();
        if (newInput.length() > 64) newInput = newInput.substring(0, 64);

        this.inputId = newInput;
        return true;
    }

    @Override
    public boolean isTriggeredByRoomUnit() {
        return true;
    }

    static class JsonData {
        String inputId;

        public JsonData(String inputId) {
            this.inputId = inputId;
        }
    }
}
