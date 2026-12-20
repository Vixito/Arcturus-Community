package com.eu.habbo.habbohotel.items.interactions.wired.effects;

import com.eu.habbo.Emulator;
import com.eu.habbo.habbohotel.gameclients.GameClient;
import com.eu.habbo.habbohotel.items.Item;
import com.eu.habbo.habbohotel.items.interactions.InteractionWiredEffect;
import com.eu.habbo.habbohotel.rooms.Room;
import com.eu.habbo.habbohotel.rooms.RoomUnit;
import com.eu.habbo.habbohotel.wired.WiredEffectType;
import com.eu.habbo.habbohotel.wired.WiredHandler;
import com.eu.habbo.messages.ClientMessage;
import com.eu.habbo.messages.ServerMessage;
import com.eu.habbo.messages.incoming.wired.WiredSaveException;

import java.sql.ResultSet;
import java.sql.SQLException;

public class WiredEffectUiDefinition extends InteractionWiredEffect {
    private String configJson = "";

    public WiredEffectUiDefinition(ResultSet set, Item baseItem) throws SQLException {
        super(set, baseItem);
        initDefaultConfig();
    }

    public WiredEffectUiDefinition(int id, int userId, Item item, String extradata, int limitedStack, int limitedSells) {
        super(id, userId, item, extradata, limitedStack, limitedSells);
        initDefaultConfig();
    }

    public String getUiMode() {
        String name = this.getBaseItem() != null && this.getBaseItem().getName() != null
            ? this.getBaseItem().getName().toLowerCase()
            : "";
        if (name.contains("warning")) return "warning";
        if (name.contains("confirmation")) return "confirmation";
        if (name.contains("keyboard")) return "keyboard";
        return "notification";
    }

    private void initDefaultConfig() {
        String mode = getUiMode();
        switch (mode) {
            case "warning":
                this.configJson = "{\"mode\":\"warning\",\"title\":\"Advertencia\",\"message\":\"Atencion: revisa este aviso antes de continuar.\",\"btn1\":\"Entendido\",\"btn2\":\"\",\"keys\":\"\",\"groupId\":\"default\",\"wasdAsArrows\":false,\"repeatOnHold\":false}";
                break;
            case "confirmation":
                this.configJson = "{\"mode\":\"confirmation\",\"title\":\"Confirmacion\",\"message\":\"Deseas continuar con esta accion?\",\"btn1\":\"Aceptar\",\"btn2\":\"Cancelar\",\"keys\":\"\",\"groupId\":\"default\",\"wasdAsArrows\":false,\"repeatOnHold\":false}";
                break;
            case "keyboard":
                this.configJson = "{\"mode\":\"keyboard\",\"title\":\"Controles\",\"message\":\"\",\"btn1\":\"\",\"btn2\":\"\",\"keys\":\"w,a,s,d,up,down,left,right,space\",\"groupId\":\"default\",\"wasdAsArrows\":true,\"repeatOnHold\":true}";
                break;
            default:
                this.configJson = "{\"mode\":\"notification\",\"title\":\"Mensaje de bienvenida\",\"message\":\"Bienvenido a la sala.\",\"btn1\":\"Aceptar\",\"btn2\":\"\",\"keys\":\"\",\"groupId\":\"default\",\"wasdAsArrows\":false,\"repeatOnHold\":false}";
                break;
        }
    }

    public String getConfigJson() {
        if (this.configJson == null || this.configJson.isEmpty()) initDefaultConfig();
        return this.configJson;
    }

    @Override
    public boolean execute(RoomUnit roomUnit, Room room, Object[] stuff) {
        // Definition furni: opened via WiredEffectOpenUi
        return true;
    }

    @Override
    public String getWiredData() {
        return WiredHandler.getGsonBuilder().create().toJson(new JsonData(this.getConfigJson()));
    }

    @Override
    public void loadWiredData(ResultSet set, Room room) throws SQLException {
        initDefaultConfig();
        String wiredData = set.getString("wired_data");
        if (wiredData != null && wiredData.startsWith("{")) {
            JsonData data = WiredHandler.getGsonBuilder().create().fromJson(wiredData, JsonData.class);
            if (data != null && data.configJson != null && !data.configJson.isEmpty()) {
                this.configJson = data.configJson;
            }
        }
    }

    @Override
    public void onPickUp() {
        initDefaultConfig();
    }

    @Override
    public WiredEffectType getType() {
        switch (getUiMode()) {
            case "warning": return WiredEffectType.UI_DEF_WARNING;
            case "confirmation": return WiredEffectType.UI_DEF_CONFIRMATION;
            case "keyboard": return WiredEffectType.UI_DEF_KEYBOARD;
            default: return WiredEffectType.UI_DEF_NOTIFICATION;
        }
    }

    @Override
    public void serializeWiredData(ServerMessage message, Room room) {
        message.appendBoolean(false);
        message.appendInt(0);
        message.appendInt(0);
        message.appendInt(this.getBaseItem().getSpriteId());
        message.appendInt(this.getId());
        message.appendString(this.getConfigJson());
        message.appendInt(0);
        message.appendInt(0);
        message.appendInt(this.getType().code);
        message.appendInt(0);
        message.appendInt(0);
    }

    @Override
    public boolean saveData(ClientMessage packet, GameClient gameClient) throws WiredSaveException {
        int intCount = packet.readInt();
        for (int i = 0; i < intCount; i++) packet.readInt();

        String raw = packet.readString();
        if (raw == null || raw.trim().isEmpty()) {
            initDefaultConfig();
        } else {
            if (raw.length() > 1400) raw = raw.substring(0, 1400);
            this.configJson = raw;
        }

        int itemCount = packet.readInt();
        for (int i = 0; i < itemCount; i++) packet.readInt();

        int delay = packet.readInt();
        if (delay > Emulator.getConfig().getInt("hotel.wired.max_delay", 20)) {
            throw new WiredSaveException("Delay too long");
        }
        this.setDelay(0);
        return true;
    }

    static class JsonData {
        String configJson;

        public JsonData(String configJson) {
            this.configJson = configJson;
        }
    }
}
