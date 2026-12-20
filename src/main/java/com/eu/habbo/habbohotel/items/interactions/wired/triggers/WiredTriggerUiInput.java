package com.eu.habbo.habbohotel.items.interactions.wired.triggers;

import com.eu.habbo.Emulator;
import com.eu.habbo.habbohotel.items.Item;
import com.eu.habbo.habbohotel.items.interactions.InteractionWiredTrigger;
import com.eu.habbo.habbohotel.rooms.Room;
import com.eu.habbo.habbohotel.rooms.RoomUnit;
import com.eu.habbo.habbohotel.users.HabboItem;
import com.eu.habbo.habbohotel.wired.WiredHandler;
import com.eu.habbo.habbohotel.wired.WiredTriggerType;
import com.eu.habbo.messages.ClientMessage;
import com.eu.habbo.messages.ServerMessage;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

public class WiredTriggerUiInput extends InteractionWiredTrigger {
    private static final WiredTriggerType type = WiredTriggerType.UI_INPUT;

    private final List<HabboItem> items = new ArrayList<>();
    // Supports newline-separated multiple inputs e.g. "confirmation > primary\nkeyboard > space"
    private String inputsList = "";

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
        int sourceUiItemId = (stuff.length >= 2 && stuff[1] instanceof Integer) ? (Integer) stuff[1] : 0;

        this.items.removeIf(i -> i == null || i.getRoomId() != this.getRoomId() || (room != null && room.getHabboItem(i.getId()) == null));
        if (!this.items.isEmpty() && sourceUiItemId > 0) {
            boolean matchesUi = false;
            for (HabboItem it : this.items) {
                if (it.getId() == sourceUiItemId) {
                    matchesUi = true;
                    break;
                }
            }
            if (!matchesUi) return false;
        }

        String raw = this.inputsList != null ? this.inputsList.trim() : "";
        if (raw.isEmpty() || raw.equals("*")) {
            return !received.isEmpty();
        }
        String[] entries = raw.split("\\r?\\n");
        for (String entry : entries) {
            String trimmed = entry.trim();
            if (trimmed.isEmpty()) continue;
            if (trimmed.equals("*") || trimmed.equalsIgnoreCase(received)) return true;
        }
        return false;
    }

    @Override
    public String getWiredData() {
        List<Integer> ids = new ArrayList<>();
        for (HabboItem it : this.items) {
            if (it != null && it.getRoomId() != 0) ids.add(it.getId());
        }
        return WiredHandler.getGsonBuilder().create().toJson(new JsonData(ids, this.inputsList));
    }

    @Override
    public void loadWiredData(ResultSet set, Room room) throws SQLException {
        this.items.clear();
        this.inputsList = "";
        String wiredData = set.getString("wired_data");
        if (wiredData != null && wiredData.startsWith("{")) {
            JsonData data = WiredHandler.getGsonBuilder().create().fromJson(wiredData, JsonData.class);
            if (data != null) {
                if (data.inputsList != null) this.inputsList = data.inputsList;
                else if (data.inputId != null) this.inputsList = data.inputId;
                if (data.itemIds != null && room != null) {
                    for (Integer id : data.itemIds) {
                        HabboItem it = room.getHabboItem(id);
                        if (it != null) this.items.add(it);
                    }
                }
            }
        }
    }

    @Override
    public void onPickUp() {
        this.items.clear();
        this.inputsList = "";
    }

    @Override
    public WiredTriggerType getType() {
        return type;
    }

    @Override
    public void serializeWiredData(ServerMessage message, Room room) {
        this.items.removeIf(i -> i == null || i.getRoomId() != this.getRoomId() || room.getHabboItem(i.getId()) == null);
        message.appendBoolean(false);
        message.appendInt(WiredHandler.MAXIMUM_FURNI_SELECTION);
        message.appendInt(this.items.size());
        for (HabboItem it : this.items) message.appendInt(it.getId());
        message.appendInt(this.getBaseItem().getSpriteId());
        message.appendInt(this.getId());
        message.appendString(this.inputsList != null ? this.inputsList : "");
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
        if (newInput.length() > 400) newInput = newInput.substring(0, 400);

        int itemCount = packet.readInt();
        Room room = Emulator.getGameEnvironment().getRoomManager().getRoom(this.getRoomId());
        this.items.clear();
        if (room != null) {
            for (int i = 0; i < itemCount; i++) {
                HabboItem it = room.getHabboItem(packet.readInt());
                if (it != null) this.items.add(it);
            }
        }

        this.inputsList = newInput.trim();
        return true;
    }

    @Override
    public boolean isTriggeredByRoomUnit() {
        return true;
    }

    static class JsonData {
        List<Integer> itemIds;
        String inputsList;
        String inputId;

        public JsonData(List<Integer> itemIds, String inputsList) {
            this.itemIds = itemIds;
            this.inputsList = inputsList;
        }
    }
}
