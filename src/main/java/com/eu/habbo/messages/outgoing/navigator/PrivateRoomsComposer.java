package com.eu.habbo.messages.outgoing.navigator;

import com.eu.habbo.habbohotel.rooms.Room;
import com.eu.habbo.habbohotel.rooms.RoleplaySeparation;
import com.eu.habbo.habbohotel.users.Habbo;
import com.eu.habbo.messages.ServerMessage;
import com.eu.habbo.messages.outgoing.MessageComposer;
import com.eu.habbo.messages.outgoing.Outgoing;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.ArrayList;
import java.util.List;

public class PrivateRoomsComposer extends MessageComposer {
    private static final Logger LOGGER = LoggerFactory.getLogger(PrivateRoomsComposer.class);

    private final List<Room> rooms;
    private final Habbo viewer;

    public PrivateRoomsComposer(List<Room> rooms) {
        this(rooms, null);
    }

    public PrivateRoomsComposer(List<Room> rooms, Habbo viewer) {
        this.rooms = rooms;
        this.viewer = viewer;
    }

    @Override
    protected ServerMessage composeInternal() {
        try {
            this.response.init(Outgoing.PrivateRoomsComposer);

            this.response.appendInt(2);
            this.response.appendString("");

            List<Room> visibleRooms = new ArrayList<>();
            for (Room room : this.rooms) {
                if (this.viewer == null || RoleplaySeparation.canAccess(this.viewer, room)) {
                    visibleRooms.add(room);
                }
            }

            this.response.appendInt(visibleRooms.size());

            for (Room room : visibleRooms) {
                room.serialize(this.response);
            }
            this.response.appendBoolean(true);

            this.response.appendInt(0);
            this.response.appendString("A");
            this.response.appendString("B");
            this.response.appendInt(1);
            this.response.appendString("C");
            this.response.appendString("D");
            this.response.appendInt(1);
            this.response.appendInt(1);
            this.response.appendInt(1);
            this.response.appendString("E");
            return this.response;
        } catch (Exception e) {
            LOGGER.error("Caught exception", e);
        }
        return null;
    }
}
