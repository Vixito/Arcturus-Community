package com.eu.habbo.messages.rcon;

import com.eu.habbo.Emulator;
import com.eu.habbo.habbohotel.rooms.Room;
import com.eu.habbo.habbohotel.rooms.variables.RoomVariableManager;
import com.eu.habbo.habbohotel.rooms.variables.VariableScope;
import com.google.gson.Gson;

import java.util.regex.Pattern;

public class SyncRoomVariable extends RCONMessage<SyncRoomVariable.SyncRoomVariableJSON> {

    private static final int MAX_VAR_NAME_LEN = 50;
    private static final Pattern SAFE_VAR_NAME = Pattern.compile("^[a-zA-Z0-9_.\\-:]{1,50}$");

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

        String rawScope = json.scope == null ? "" : json.scope.toLowerCase().trim();
        VariableScope scope;
        if ("room".equals(rawScope) || "global".equals(rawScope)) {
            scope = VariableScope.ROOM;
        } else if ("user".equals(rawScope)) {
            scope = VariableScope.USER;
        } else if ("furni".equals(rawScope)) {
            scope = VariableScope.FURNI;
        } else {
            this.status = RCONMessage.STATUS_ERROR;
            this.message = "invalid_scope";
            return;
        }

        if (json.entity_id < 0 || (scope != VariableScope.ROOM && json.entity_id == 0)) {
            this.status = RCONMessage.STATUS_ERROR;
            this.message = "invalid_entity_id";
            return;
        }

        String cleanName = json.var_name == null ? "" : json.var_name.trim().toLowerCase();
        if (cleanName.isEmpty() || cleanName.length() > MAX_VAR_NAME_LEN || !SAFE_VAR_NAME.matcher(cleanName).matches()) {
            this.status = RCONMessage.STATUS_ERROR;
            this.message = "invalid_var_name";
            return;
        }

        if ("set".equals(action)) {
            vm.applyExternalSet(cleanName, json.entity_id, scope, json.value);
            this.status = RCONMessage.STATUS_OK;
            this.message = "updated";
            return;
        }

        if ("delete".equals(action)) {
            vm.applyExternalRemove(cleanName, json.entity_id, scope);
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
