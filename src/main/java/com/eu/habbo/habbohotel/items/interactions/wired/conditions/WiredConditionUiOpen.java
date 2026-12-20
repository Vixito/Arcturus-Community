package com.eu.habbo.habbohotel.items.interactions.wired.conditions;

import com.eu.habbo.Emulator;
import com.eu.habbo.habbohotel.items.Item;
import com.eu.habbo.habbohotel.items.interactions.InteractionWiredCondition;
import com.eu.habbo.habbohotel.rooms.Room;
import com.eu.habbo.habbohotel.rooms.RoomUnit;
import com.eu.habbo.habbohotel.users.Habbo;
import com.eu.habbo.habbohotel.users.HabboItem;
import com.eu.habbo.habbohotel.wired.WiredConditionType;
import com.eu.habbo.habbohotel.wired.WiredHandler;
import com.eu.habbo.habbohotel.wired.WiredUiStateManager;
import com.eu.habbo.messages.ClientMessage;
import com.eu.habbo.messages.ServerMessage;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

public class WiredConditionUiOpen extends InteractionWiredCondition {
    public static final WiredConditionType type = WiredConditionType.UI_IS_OPEN;

    protected final List<HabboItem> items = new ArrayList<>();
    protected String windowGroup = "";
    protected int matchMode = 0; // 0 = all selected match, 1 = any selected matches

    public WiredConditionUiOpen(ResultSet set, Item baseItem) throws SQLException {
        super(set, baseItem);
    }

    public WiredConditionUiOpen(int id, int userId, Item item, String extradata, int limitedStack, int limitedSells) {
        super(id, userId, item, extradata, limitedStack, limitedSells);
    }

    protected boolean isNegated() {
        return false;
    }

    @Override
    public void onPickUp() {
        this.items.clear();
        this.windowGroup = "";
        this.matchMode = 0;
    }

    @Override
    public boolean execute(RoomUnit roomUnit, Room room, Object[] stuff) {
        if (room == null || roomUnit == null) return false;
        Habbo habbo = room.getHabbo(roomUnit);
        if (habbo == null) return false;

        int roomId = room.getId();
        int userId = habbo.getHabboInfo().getId();
        this.items.removeIf(i -> i == null || i.getRoomId() != this.getRoomId() || room.getHabboItem(i.getId()) == null);

        if (this.items.isEmpty()) {
            boolean open = WiredUiStateManager.isGroupOpen(roomId, userId, this.windowGroup);
            return isNegated() ? !open : open;
        }

        if (!isNegated()) {
            if (this.matchMode == 1) {
                for (HabboItem it : this.items) {
                    if (WiredUiStateManager.isOpen(roomId, userId, it.getId())) return true;
                }
                return false;
            }
            for (HabboItem it : this.items) {
                if (!WiredUiStateManager.isOpen(roomId, userId, it.getId())) return false;
            }
            return true;
        } else {
            // Negative condition: mode 0 = Any of the furni is NOT open, mode 1 = None of the furni are open
            if (this.matchMode == 1) {
                for (HabboItem it : this.items) {
                    if (WiredUiStateManager.isOpen(roomId, userId, it.getId())) return false;
                }
                return true;
            }
            for (HabboItem it : this.items) {
                if (!WiredUiStateManager.isOpen(roomId, userId, it.getId())) return true;
            }
            return false;
        }
    }

    @Override
    public String getWiredData() {
        List<Integer> ids = new ArrayList<>();
        for (HabboItem it : this.items) {
            if (it != null && it.getRoomId() != 0) ids.add(it.getId());
        }
        return WiredHandler.getGsonBuilder().create().toJson(new JsonData(ids, this.windowGroup, this.matchMode));
    }

    @Override
    public void loadWiredData(ResultSet set, Room room) throws SQLException {
        this.items.clear();
        this.windowGroup = "";
        this.matchMode = 0;
        String wiredData = set.getString("wired_data");
        if (wiredData != null && wiredData.startsWith("{")) {
            JsonData data = WiredHandler.getGsonBuilder().create().fromJson(wiredData, JsonData.class);
            if (data != null) {
                this.windowGroup = data.windowGroup != null ? data.windowGroup : "";
                this.matchMode = data.matchMode;
                if (data.itemIds != null && room != null) {
                    for (Integer id : data.itemIds) {
                        HabboItem item = room.getHabboItem(id);
                        if (item != null) this.items.add(item);
                    }
                }
            }
        }
    }

    @Override
    public WiredConditionType getType() {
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
        message.appendString(this.windowGroup != null ? this.windowGroup : "");
        message.appendInt(1);
        message.appendInt(this.matchMode);
        message.appendInt(0);
        message.appendInt(this.getType().code);
        message.appendInt(0);
        message.appendInt(0);
    }

    @Override
    public boolean saveData(ClientMessage packet) {
        int intCount = packet.readInt();
        int newMode = 0;
        for (int i = 0; i < intCount; i++) {
            int val = packet.readInt();
            if (i == 0) newMode = val == 1 ? 1 : 0;
        }
        String grp = packet.readString();
        if (grp == null) grp = "";
        if (grp.length() > 48) grp = grp.substring(0, 48);

        int count = packet.readInt();
        Room room = Emulator.getGameEnvironment().getRoomManager().getRoom(this.getRoomId());
        this.items.clear();
        if (room != null) {
            for (int i = 0; i < count; i++) {
                HabboItem item = room.getHabboItem(packet.readInt());
                if (item != null) this.items.add(item);
            }
        }
        this.windowGroup = grp.trim();
        this.matchMode = newMode;
        return true;
    }

    static class JsonData {
        List<Integer> itemIds;
        String windowGroup;
        int matchMode;

        public JsonData(List<Integer> itemIds, String windowGroup, int matchMode) {
            this.itemIds = itemIds;
            this.windowGroup = windowGroup;
            this.matchMode = matchMode;
        }
    }
}
