package com.eu.habbo.habbohotel.navigation;

import com.eu.habbo.habbohotel.rooms.Room;
import com.eu.habbo.habbohotel.rooms.RoleplaySeparation;
import com.eu.habbo.habbohotel.rooms.RoomState;
import com.eu.habbo.habbohotel.users.Habbo;
import com.eu.habbo.messages.ISerialize;
import com.eu.habbo.messages.ServerMessage;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class SearchResultList implements ISerialize, Comparable<SearchResultList> {
    public final int order;
    public final String code;
    public final String query;
    public final SearchAction action;
    public final ListMode mode;
    public final DisplayMode hidden;
    public final List<Room> rooms;
    public final boolean filter;
    public final boolean showInvisible;
    public final DisplayOrder displayOrder;
    public final int categoryOrder;

    public SearchResultList(int order, String code, String query, SearchAction action, ListMode mode, DisplayMode hidden, List<Room> rooms, boolean filter, boolean showInvisible, DisplayOrder displayOrder, int categoryOrder) {
        this.order = order;
        this.code = code;
        this.query = query;
        this.action = action;
        this.mode = mode;
        this.rooms = rooms;
        this.hidden = hidden;
        this.filter = filter;
        this.showInvisible = showInvisible;
        this.displayOrder = displayOrder;
        this.categoryOrder = categoryOrder;
    }

    /**
     * true si la lista tenía salas pero ninguna es visible para el cliente de `viewer`
     * (hotel clásico <-> Habbten RP). Estas listas se omiten por completo del resultado.
     */
    public boolean isEmptiedByRoleplayFilter(Habbo viewer) {
        if (viewer == null) return false;

        synchronized (this.rooms) {
            if (this.rooms.isEmpty()) return false;

            for (Room room : this.rooms) {
                if (RoleplaySeparation.canAccess(viewer, room)) return false;
            }

            return true;
        }
    }

    @Override
    public void serialize(ServerMessage message) {
        this.serialize(message, null);
    }

    public void serialize(ServerMessage message, Habbo viewer) {
        message.appendString(this.code); //Search Code
        message.appendString(this.query); //Text
        message.appendInt(this.action.type); //Action Allowed (0 (Nothing), 1 (More Results), 2 (Go Back))
        message.appendBoolean(this.hidden.equals(DisplayMode.COLLAPSED)); //Closed
        message.appendInt(this.mode.type); //Display Mode (0 (List), 1 (Thumbnails), 2 (Thumbnail no choice))

        synchronized (this.rooms) {
            // Copia local: el filtro por cliente (clásico/RP) nunca debe alterar listas compartidas
            List<Room> visible = new ArrayList<>(this.rooms);

            List<Room> toRemove = new ArrayList<>();
            for (Room room : visible) {
                if (!this.showInvisible && room.getState() == RoomState.INVISIBLE) {
                    toRemove.add(room);
                } else if (viewer != null && !RoleplaySeparation.canAccess(viewer, room)) {
                    toRemove.add(room);
                }
            }
            visible.removeAll(toRemove);

            message.appendInt(visible.size());

            Collections.sort(visible);
            for (Room room : visible) {
                room.serialize(message);
            }
        }
    }

    @Override
    public int compareTo(SearchResultList o) {
        if (this.displayOrder == DisplayOrder.ACTIVITY) {
            if (this.code.equalsIgnoreCase("popular")) {
                return -1;
            }

            return this.rooms.size() - o.rooms.size();
        }
        return this.categoryOrder - o.categoryOrder;
    }
}
