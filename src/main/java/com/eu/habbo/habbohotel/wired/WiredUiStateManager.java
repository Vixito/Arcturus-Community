package com.eu.habbo.habbohotel.wired;

import java.util.Collections;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

public final class WiredUiStateManager {
    private static final ConcurrentHashMap<String, Set<Integer>> OPEN_BY_ROOM_USER = new ConcurrentHashMap<>();
    private static final ConcurrentHashMap<String, ConcurrentHashMap<Integer, String>> GROUP_BY_ROOM_USER = new ConcurrentHashMap<>();

    private WiredUiStateManager() {}

    private static String key(int roomId, int userId) {
        return roomId + ":" + userId;
    }

    public static void markOpen(int roomId, int userId, int uiItemId, String groupId, boolean closeExisting) {
        String k = key(roomId, userId);
        Set<Integer> open = OPEN_BY_ROOM_USER.computeIfAbsent(k, x -> ConcurrentHashMap.newKeySet());
        ConcurrentHashMap<Integer, String> groups = GROUP_BY_ROOM_USER.computeIfAbsent(k, x -> new ConcurrentHashMap<>());
        String normGroup = groupId == null ? "" : groupId.trim().toLowerCase();
        if (closeExisting && !normGroup.isEmpty()) {
            groups.entrySet().removeIf(e -> {
                if (e.getValue().equals(normGroup)) {
                    open.remove(e.getKey());
                    return true;
                }
                return false;
            });
        }
        open.add(uiItemId);
        groups.put(uiItemId, normGroup);
    }

    public static void markClosed(int roomId, int userId, int uiItemId) {
        String k = key(roomId, userId);
        Set<Integer> open = OPEN_BY_ROOM_USER.get(k);
        if (open != null) open.remove(uiItemId);
        ConcurrentHashMap<Integer, String> groups = GROUP_BY_ROOM_USER.get(k);
        if (groups != null) groups.remove(uiItemId);
    }

    public static void markClosedGroup(int roomId, int userId, String groupId) {
        String k = key(roomId, userId);
        String normGroup = groupId == null ? "" : groupId.trim().toLowerCase();
        if (normGroup.isEmpty()) {
            OPEN_BY_ROOM_USER.remove(k);
            GROUP_BY_ROOM_USER.remove(k);
            return;
        }
        Set<Integer> open = OPEN_BY_ROOM_USER.get(k);
        ConcurrentHashMap<Integer, String> groups = GROUP_BY_ROOM_USER.get(k);
        if (groups != null && open != null) {
            groups.entrySet().removeIf(e -> {
                if (e.getValue().equals(normGroup)) {
                    open.remove(e.getKey());
                    return true;
                }
                return false;
            });
        }
    }

    public static boolean isOpen(int roomId, int userId, int uiItemId) {
        Set<Integer> open = OPEN_BY_ROOM_USER.get(key(roomId, userId));
        return open != null && open.contains(uiItemId);
    }

    public static boolean isGroupOpen(int roomId, int userId, String groupId) {
        String k = key(roomId, userId);
        Set<Integer> open = OPEN_BY_ROOM_USER.get(k);
        if (open == null || open.isEmpty()) return false;
        String norm = groupId == null ? "" : groupId.trim().toLowerCase();
        if (norm.isEmpty()) return !open.isEmpty();
        ConcurrentHashMap<Integer, String> groups = GROUP_BY_ROOM_USER.get(k);
        if (groups == null) return false;
        for (Integer id : open) {
            if (norm.equals(groups.get(id))) return true;
        }
        return false;
    }

    public static Set<Integer> getOpenIds(int roomId, int userId) {
        Set<Integer> open = OPEN_BY_ROOM_USER.get(key(roomId, userId));
        return open != null ? open : Collections.emptySet();
    }
}
