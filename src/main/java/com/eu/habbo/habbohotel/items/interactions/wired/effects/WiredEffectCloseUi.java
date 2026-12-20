package com.eu.habbo.habbohotel.items.interactions.wired.effects;

import com.eu.habbo.Emulator;
import com.eu.habbo.habbohotel.gameclients.GameClient;
import com.eu.habbo.habbohotel.items.Item;
import com.eu.habbo.habbohotel.items.interactions.InteractionWiredEffect;
import com.eu.habbo.habbohotel.rooms.Room;
import com.eu.habbo.habbohotel.rooms.RoomUnit;
import com.eu.habbo.habbohotel.users.Habbo;
import com.eu.habbo.habbohotel.wired.WiredEffectType;
import com.eu.habbo.habbohotel.wired.WiredHandler;
import com.eu.habbo.messages.ClientMessage;
import com.eu.habbo.messages.ServerMessage;
import com.eu.habbo.messages.incoming.wired.WiredSaveException;
import com.eu.habbo.messages.outgoing.generic.alerts.BubbleAlertComposer;
import gnu.trove.map.hash.THashMap;

import java.sql.ResultSet;
import java.sql.SQLException;

public class WiredEffectCloseUi extends InteractionWiredEffect {
    public static final WiredEffectType type = WiredEffectType.CLOSE_UI;

    private String groupId = "";
    private int scope = 0;

    public WiredEffectCloseUi(ResultSet set, Item baseItem) throws SQLException {
        super(set, baseItem);
    }

    public WiredEffectCloseUi(int id, int userId, Item item, String extradata, int limitedStack, int limitedSells) {
        super(id, userId, item, extradata, limitedStack, limitedSells);
    }

    @Override
    public boolean execute(RoomUnit roomUnit, Room room, Object[] stuff) {
        if (room == null) return false;
        THashMap<String, String> params = new THashMap<>();
        params.put("roomId", String.valueOf(room.getId()));
        params.put("groupId", this.groupId != null ? this.groupId.trim() : "");

        if (this.scope == 1 || roomUnit == null) {
            for (Habbo target : room.getHabbos()) {
                if (target != null && target.getClient() != null) {
                    target.getClient().sendResponse(new BubbleAlertComposer("wired.ui.close", params));
                }
            }
            return true;
        }

        Habbo habbo = room.getHabbo(roomUnit);
        if (habbo == null || habbo.getClient() == null) return false;
        habbo.getClient().sendResponse(new BubbleAlertComposer("wired.ui.close", params));
        return true;
    }

    @Override
    public String getWiredData() {
        return WiredHandler.getGsonBuilder().create().toJson(new JsonData(this.groupId, this.scope, this.getDelay()));
    }

    @Override
    public void loadWiredData(ResultSet set, Room room) throws SQLException {
        this.groupId = "";
        this.scope = 0;
        this.setDelay(0);
        String wiredData = set.getString("wired_data");
        if (wiredData != null && wiredData.startsWith("{")) {
            JsonData data = WiredHandler.getGsonBuilder().create().fromJson(wiredData, JsonData.class);
            if (data != null) {
                this.groupId = data.groupId != null ? data.groupId : "";
                this.scope = data.scope;
                this.setDelay(data.delay);
            }
        }
    }

    @Override
    public void onPickUp() {
        this.groupId = "";
        this.scope = 0;
        this.setDelay(0);
    }

    @Override
    public WiredEffectType getType() {
        return type;
    }

    @Override
    public void serializeWiredData(ServerMessage message, Room room) {
        message.appendBoolean(false);
        message.appendInt(0);
        message.appendInt(0);
        message.appendInt(this.getBaseItem().getSpriteId());
        message.appendInt(this.getId());
        message.appendString(this.groupId != null ? this.groupId : "");
        message.appendInt(1);
        message.appendInt(this.scope);
        message.appendInt(0);
        message.appendInt(this.getType().code);
        message.appendInt(this.getDelay());
        message.appendInt(0);
    }

    @Override
    public boolean saveData(ClientMessage packet, GameClient gameClient) throws WiredSaveException {
        int intCount = packet.readInt();
        int newScope = 0;
        for (int i = 0; i < intCount; i++) {
            int val = packet.readInt();
            if (i == 0) newScope = (val == 1) ? 1 : 0;
        }
        String gId = packet.readString();
        if (gId == null) gId = "";
        if (gId.length() > 64) gId = gId.substring(0, 64);

        int itemCount = packet.readInt();
        for (int i = 0; i < itemCount; i++) packet.readInt();

        int delay = packet.readInt();
        if (delay > Emulator.getConfig().getInt("hotel.wired.max_delay", 20)) {
            throw new WiredSaveException("Delay too long");
        }

        this.scope = newScope;
        this.groupId = gId.trim();
        this.setDelay(delay);
        return true;
    }

    static class JsonData {
        String groupId;
        int scope;
        int delay;

        public JsonData(String groupId, int scope, int delay) {
            this.groupId = groupId;
            this.scope = scope;
            this.delay = delay;
        }
    }
}
