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

public class WiredEffectPlayTraxSound extends InteractionWiredEffect {
    public static final WiredEffectType type = WiredEffectType.PLAY_TRAX_SOUND;

    private String soundId = "game_coin";
    private int volume = 80;
    private int scope = 1; // 0 = triggering user, 1 = whole room

    public WiredEffectPlayTraxSound(ResultSet set, Item baseItem) throws SQLException {
        super(set, baseItem);
    }

    public WiredEffectPlayTraxSound(int id, int userId, Item item, String extradata, int limitedStack, int limitedSells) {
        super(id, userId, item, extradata, limitedStack, limitedSells);
    }

    @Override
    public boolean execute(RoomUnit roomUnit, Room room, Object[] stuff) {
        if (room == null || this.soundId == null || this.soundId.isEmpty()) return false;

        THashMap<String, String> params = new THashMap<>();
        params.put("roomId", String.valueOf(room.getId()));
        params.put("soundId", this.soundId);
        params.put("volume", String.valueOf(Math.max(5, Math.min(100, this.volume))));

        if (this.scope == 1 || roomUnit == null) {
            for (Habbo target : room.getHabbos()) {
                if (target != null && target.getClient() != null) {
                    target.getClient().sendResponse(new BubbleAlertComposer("wired.trax.play", params));
                }
            }
            return true;
        }

        Habbo habbo = room.getHabbo(roomUnit);
        if (habbo == null || habbo.getClient() == null) return false;
        habbo.getClient().sendResponse(new BubbleAlertComposer("wired.trax.play", params));
        return true;
    }

    @Override
    public String getWiredData() {
        return WiredHandler.getGsonBuilder().create().toJson(new JsonData(this.soundId, this.volume, this.scope, this.getDelay()));
    }

    @Override
    public void loadWiredData(ResultSet set, Room room) throws SQLException {
        this.soundId = "game_coin";
        this.volume = 80;
        this.scope = 1;
        this.setDelay(0);
        String wiredData = set.getString("wired_data");
        if (wiredData != null && wiredData.startsWith("{")) {
            JsonData data = WiredHandler.getGsonBuilder().create().fromJson(wiredData, JsonData.class);
            if (data != null) {
                if (data.soundId != null && !data.soundId.isEmpty()) this.soundId = data.soundId;
                this.volume = data.volume > 0 ? data.volume : 80;
                this.scope = data.scope;
                this.setDelay(data.delay);
            }
        }
    }

    @Override
    public void onPickUp() {
        this.soundId = "game_coin";
        this.volume = 80;
        this.scope = 1;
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
        message.appendString(this.soundId != null ? this.soundId : "game_coin");
        message.appendInt(2);
        message.appendInt(this.volume);
        message.appendInt(this.scope);
        message.appendInt(0);
        message.appendInt(this.getType().code);
        message.appendInt(this.getDelay());
        message.appendInt(0);
    }

    @Override
    public boolean saveData(ClientMessage packet, GameClient gameClient) throws WiredSaveException {
        int intCount = packet.readInt();
        int newVol = 80;
        int newScope = 1;
        for (int i = 0; i < intCount; i++) {
            int val = packet.readInt();
            if (i == 0) newVol = Math.max(5, Math.min(100, val));
            if (i == 1) newScope = (val == 0) ? 0 : 1;
        }

        String sId = packet.readString();
        if (sId == null || sId.trim().isEmpty()) sId = "game_coin";
        sId = sId.trim().replaceAll("[^a-zA-Z0-9_\\-]", "");
        if (sId.length() > 48) sId = sId.substring(0, 48);

        int itemCount = packet.readInt();
        for (int i = 0; i < itemCount; i++) packet.readInt();

        int delay = packet.readInt();
        if (delay > Emulator.getConfig().getInt("hotel.wired.max_delay", 20)) {
            throw new WiredSaveException("Delay too long");
        }

        this.soundId = sId;
        this.volume = newVol;
        this.scope = newScope;
        this.setDelay(delay);
        return true;
    }

    static class JsonData {
        String soundId;
        int volume;
        int scope;
        int delay;

        public JsonData(String soundId, int volume, int scope, int delay) {
            this.soundId = soundId;
            this.volume = volume;
            this.scope = scope;
            this.delay = delay;
        }
    }
}
