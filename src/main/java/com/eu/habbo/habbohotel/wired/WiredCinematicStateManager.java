package com.eu.habbo.habbohotel.wired;

import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

public final class WiredCinematicStateManager {
    private static final ConcurrentHashMap<Integer, Set<Integer>> CONTROLLED_BY_ROOM = new ConcurrentHashMap<>();

    private WiredCinematicStateManager() {
    }

    public static void setControlled(int roomId, int userId, boolean controlled) {
        if (roomId <= 0 || userId <= 0) {
            return;
        }
        if (controlled) {
            CONTROLLED_BY_ROOM.computeIfAbsent(roomId, k -> ConcurrentHashMap.newKeySet()).add(userId);
        } else {
            Set<Integer> users = CONTROLLED_BY_ROOM.get(roomId);
            if (users != null) {
                users.remove(userId);
                if (users.isEmpty()) {
                    CONTROLLED_BY_ROOM.remove(roomId);
                }
            }
        }
    }

    public static boolean isControlled(int roomId, int userId) {
        Set<Integer> users = CONTROLLED_BY_ROOM.get(roomId);
        return users != null && users.contains(userId);
    }

    public static void clearUser(int roomId, int userId) {
        setControlled(roomId, userId, false);
    }

    public static void clearRoom(int roomId) {
        CONTROLLED_BY_ROOM.remove(roomId);
    }
}
