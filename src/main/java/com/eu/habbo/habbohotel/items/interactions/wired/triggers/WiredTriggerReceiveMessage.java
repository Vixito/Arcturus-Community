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

public class WiredTriggerReceiveMessage extends InteractionWiredTrigger {
    public static final WiredTriggerType type = WiredTriggerType.RECEIVE_MESSAGE;
    protected String channel = "";

    public WiredTriggerReceiveMessage(ResultSet set, Item baseItem) throws SQLException {
        super(set, baseItem);
    }

    public WiredTriggerReceiveMessage(int id, int userId, Item item, String extradata, int limitedStack, int limitedSells) {
        super(id, userId, item, extradata, limitedStack, limitedSells);
    }

    @Override
    public boolean execute(RoomUnit roomUnit, Room room, Object[] stuff) {
        if (stuff == null || stuff.length == 0 || !(stuff[0] instanceof String)) {
            return false;
        }
        if (this.channel == null || this.channel.trim().isEmpty()) {
            return true;
        }
        return this.channel.trim().equalsIgnoreCase(((String) stuff[0]).trim());
    }

    @Override
    public String getWiredData() {
        return WiredHandler.getGsonBuilder().create().toJson(new JsonData(this.channel));
    }

    @Override
    public void loadWiredData(ResultSet set, Room room) throws SQLException {
        this.channel = "";
        String wiredData = set.getString("wired_data");
        if (wiredData != null && wiredData.startsWith("{")) {
            JsonData data = WiredHandler.getGsonBuilder().create().fromJson(wiredData, JsonData.class);
            if (data != null && data.channel != null) {
                this.channel = data.channel;
            }
        }
    }

    @Override
    public void onPickUp() {
        this.channel = "";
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
        message.appendString(this.channel != null ? this.channel : "");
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
        String txt = packet.readString();
        this.channel = txt != null ? txt.trim() : "";
        int itemCount = packet.readInt();
        for (int i = 0; i < itemCount; i++) packet.readInt();
        return true;
    }

    static class JsonData {
        String channel;
        JsonData(String channel) { this.channel = channel; }
    }
}
