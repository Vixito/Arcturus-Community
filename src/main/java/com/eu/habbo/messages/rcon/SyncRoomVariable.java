package com.eu.habbo.messages.rcon;

import com.eu.habbo.Emulator;
import com.eu.habbo.habbohotel.rooms.Room;
import com.eu.habbo.habbohotel.rooms.variables.RoomVariableManager;
import com.eu.habbo.habbohotel.rooms.variables.VariableScope;
import com.google.gson.Gson;

public class SyncRoomVariable extends RCONMessage<SyncRoomVariable.SyncRoomVariableJSON> {

    public SyncRoomVariable() {
        super(SyncRoomVariableJSON.class);
    }

    @Override
    public void handle(Gson gson, SyncRoomVariableJSON json) {
        if (json == null || json.room_id <= 0 || json.action == null) {
            this.status = RCONMessage.STATUS_ERROR;
            this.message = "invalid_payload";
            return;
        }

        Room room = Emulator.getGameEnvironment().getRoomManager().getRoom(json.room_id);
        if (room == null || !room.isLoaded()) {
            this.status = RCONMessage.STATUS_OK;
            this.message = "room_not_loaded";
            return;
        }

        RoomVariableManager vm = room.getVariableManager();
        if (vm == null) {
            this.status = RCONMessage.STATUS_OK;
            this.message = "no_variable_manager";
            return;
        }

        String action = json.action.toLowerCase().trim();
        if ("reload".equals(action)) {
            vm.load();
            this.status = RCONMessage.STATUS_OK;
            this.message = "reloaded";
            return;
        }

        VariableScope scope = VariableScope.ROOM;
        if ("user".equalsIgnoreCase(json.scope)) scope = VariableScope.USER;
        else if ("furni".equalsIgnoreCase(json.scope)) scope = VariableScope.FURNI;

        if ("set".equals(action) && json.var_name != null && !json.var_name.trim().isEmpty()) {
            vm.applyExternalSet(json.var_name, json.entity_id, scope, json.value);
            this.status = RCONMessage.STATUS_OK;
            this.message = "updated";
            return;
        }

        if ("delete".equals(action) && json.var_name != null && !json.var_name.trim().isEmpty()) {
            vm.applyExternalRemove(json.var_name, json.entity_id, scope);
            this.status = RCONMessage.STATUS_OK;
            this.message = "deleted";
            return;
        }

        this.status = RCONMessage.STATUS_ERROR;
        this.message = "unsupported_action";
    }

    public static class SyncRoomVariableJSON {
        public int room_id;
        public String action;
        public String scope;
        public String var_name;
        public int entity_id;
        public int value;
    }
}
