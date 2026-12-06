package com.eu.habbo.messages.rcon;

import com.eu.habbo.Emulator;
import com.eu.habbo.habbohotel.rooms.Room;
import com.eu.habbo.messages.outgoing.rooms.RoomFloorThicknessUpdatedComposer;
import com.eu.habbo.messages.outgoing.rooms.RoomPaintComposer;
import com.google.gson.Gson;

public class UpdateRoomPaint extends RCONMessage<UpdateRoomPaint.JSON> {
    public UpdateRoomPaint() {
        super(JSON.class);
    }

    @Override
    public void handle(Gson gson, JSON json) {
        Room room = Emulator.getGameEnvironment().getRoomManager().getRoom(json.room_id);
        if (room == null) {
            room = Emulator.getGameEnvironment().getRoomManager().loadRoom(json.room_id);
        }

        if (room == null) {
            this.status = RCONMessage.ROOM_NOT_FOUND;
            this.message = "room_not_found";
            return;
        }

        boolean changed = false;

        if (json.paper_floor != null && !json.paper_floor.isEmpty()) {
            room.setFloorPaint(json.paper_floor);
            room.sendComposer(new RoomPaintComposer("floor", json.paper_floor).compose());
            changed = true;
        }

        if (json.paper_wall != null && !json.paper_wall.isEmpty()) {
            room.setWallPaint(json.paper_wall);
            room.sendComposer(new RoomPaintComposer("wallpaper", json.paper_wall).compose());
            changed = true;
        }

        if (json.paper_landscape != null && !json.paper_landscape.isEmpty()) {
            room.setBackgroundPaint(json.paper_landscape);
            room.sendComposer(new RoomPaintComposer("landscape", json.paper_landscape).compose());
            changed = true;
        }

        boolean thicknessChanged = false;
        if (json.hide_wall != null) {
            room.setHideWall(json.hide_wall);
            thicknessChanged = true;
            changed = true;
        }
        if (json.thickness_wall != null) {
            int wt = Math.max(-2, Math.min(1, json.thickness_wall));
            room.setWallSize(wt);
            thicknessChanged = true;
            changed = true;
        }
        if (json.thickness_floor != null) {
            int ft = Math.max(-2, Math.min(1, json.thickness_floor));
            room.setFloorSize(ft);
            thicknessChanged = true;
            changed = true;
        }
        if (json.wall_height != null) {
            int wh = Math.max(-1, Math.min(15, json.wall_height));
            room.setWallHeight(wh);
            changed = true;
        }

        if (thicknessChanged) {
            room.sendComposer(new RoomFloorThicknessUpdatedComposer(room).compose());
        }

        if (changed) {
            room.setNeedsUpdate(true);
            room.save();
        }
    }

    static class JSON {
        public int room_id;
        public String paper_floor;
        public String paper_wall;
        public String paper_landscape;
        public Boolean hide_wall;
        public Integer thickness_wall;
        public Integer thickness_floor;
        public Integer wall_height;
    }
}
