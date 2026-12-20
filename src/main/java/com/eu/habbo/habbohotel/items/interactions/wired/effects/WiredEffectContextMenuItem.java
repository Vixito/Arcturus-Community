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

public class WiredEffectContextMenuItem extends InteractionWiredEffect {
    public static final WiredEffectType type = WiredEffectType.CONTEXT_MENU_ITEM;

    // Stored as "buttonId|buttonText"
    private String configText = "accion_1|Accion personalizada";
    // bitmask: 1=usuarios, 2=bots, 4=mascotas, 8=remover boton
    private int targetMask = 1;

    public WiredEffectContextMenuItem(ResultSet set, Item baseItem) throws SQLException {
        super(set, baseItem);
    }

    public WiredEffectContextMenuItem(int id, int userId, Item item, String extradata, int limitedStack, int limitedSells) {
        super(id, userId, item, extradata, limitedStack, limitedSells);
    }

    @Override
    public boolean execute(RoomUnit roomUnit, Room room, Object[] stuff) {
        if (room == null) return false;
        String raw = this.configText != null ? this.configText : "";
        String[] parts = raw.split("\\|", 2);
        String buttonId = parts.length > 0 ? parts[0].trim() : "";
        String buttonText = parts.length > 1 ? parts[1].trim() : buttonId;
        if (buttonId.isEmpty()) return false;

        THashMap<String, String> params = new THashMap<>();
        params.put("roomId", String.valueOf(room.getId()));
        params.put("buttonId", buttonId);
        params.put("buttonText", buttonText);
        params.put("targetMask", String.valueOf(this.targetMask));
        params.put("action", ((this.targetMask & 8) != 0) ? "remove" : "upsert");

        if (roomUnit != null) {
            Habbo habbo = room.getHabbo(roomUnit);
            if (habbo != null && habbo.getClient() != null) {
                habbo.getClient().sendResponse(new BubbleAlertComposer("wired.ctx.sync", params));
                return true;
            }
        }

        for (Habbo target : room.getHabbos()) {
            if (target != null && target.getClient() != null) {
                target.getClient().sendResponse(new BubbleAlertComposer("wired.ctx.sync", params));
            }
        }
        return true;
    }

    @Override
    public String getWiredData() {
        return WiredHandler.getGsonBuilder().create().toJson(new JsonData(this.configText, this.targetMask, this.getDelay()));
    }

    @Override
    public void loadWiredData(ResultSet set, Room room) throws SQLException {
        this.configText = "accion_1|Accion personalizada";
        this.targetMask = 1;
        this.setDelay(0);
        String wiredData = set.getString("wired_data");
        if (wiredData != null && wiredData.startsWith("{")) {
            JsonData data = WiredHandler.getGsonBuilder().create().fromJson(wiredData, JsonData.class);
            if (data != null) {
                if (data.configText != null && !data.configText.isEmpty()) this.configText = data.configText;
                this.targetMask = data.targetMask > 0 ? data.targetMask : 1;
                this.setDelay(data.delay);
            }
        }
    }

    @Override
    public void onPickUp() {
        this.configText = "accion_1|Accion personalizada";
        this.targetMask = 1;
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
        message.appendString(this.configText != null ? this.configText : "");
        message.appendInt(1);
        message.appendInt(this.targetMask);
        message.appendInt(0);
        message.appendInt(this.getType().code);
        message.appendInt(this.getDelay());
        message.appendInt(0);
    }

    @Override
    public boolean saveData(ClientMessage packet, GameClient gameClient) throws WiredSaveException {
        int intCount = packet.readInt();
        int mask = 1;
        for (int i = 0; i < intCount; i++) {
            int val = packet.readInt();
            if (i == 0) mask = val > 0 ? val : 1;
        }

        String raw = packet.readString();
        if (raw == null) raw = "";
        if (raw.length() > 140) raw = raw.substring(0, 140);

        int itemCount = packet.readInt();
        for (int i = 0; i < itemCount; i++) packet.readInt();

        int delay = packet.readInt();
        if (delay > Emulator.getConfig().getInt("hotel.wired.max_delay", 20)) {
            throw new WiredSaveException("Delay too long");
        }

        this.targetMask = mask;
        this.configText = raw;
        this.setDelay(delay);
        return true;
    }

    static class JsonData {
        String configText;
        int targetMask;
        int delay;

        public JsonData(String configText, int targetMask, int delay) {
            this.configText = configText;
            this.targetMask = targetMask;
            this.delay = delay;
        }
    }
}
