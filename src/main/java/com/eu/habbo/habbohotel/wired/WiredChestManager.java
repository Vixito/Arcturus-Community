package com.eu.habbo.habbohotel.wired;

import com.eu.habbo.habbohotel.users.HabboItem;
import com.google.gson.Gson;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

public final class WiredChestManager {
    private static final Gson GSON = new Gson();
    private static final ConcurrentHashMap<Integer, Object> LOCKS = new ConcurrentHashMap<>();
    private static final Set<String> ACTIVE_TX = ConcurrentHashMap.newKeySet();

    private WiredChestManager() {
    }

    private static Object lockFor(int itemId) {
        return LOCKS.computeIfAbsent(itemId, k -> new Object());
    }

    private static ChestState parse(HabboItem chest) {
        String raw = chest != null ? chest.getExtradata() : null;
        if (raw != null && raw.startsWith("{")) {
            try {
                ChestState st = GSON.fromJson(raw, ChestState.class);
                if (st != null) {
                    if (st.items == null) st.items = new ArrayList<>();
                    return st;
                }
            } catch (Exception ignored) {
            }
        }
        return new ChestState(0, new ArrayList<>());
    }

    private static void save(HabboItem chest, ChestState state) {
        if (chest == null) return;
        chest.setExtradata(GSON.toJson(state));
        chest.needsUpdate(true);
    }

    public static int getCoins(HabboItem chest) {
        if (chest == null) return 0;
        synchronized (lockFor(chest.getId())) {
            return parse(chest).coins;
        }
    }

    public static void addCoins(HabboItem chest, int amount) {
        if (chest == null || amount <= 0) return;
        synchronized (lockFor(chest.getId())) {
            ChestState st = parse(chest);
            st.coins += amount;
            save(chest, st);
        }
    }

    public static boolean takeCoins(HabboItem chest, int amount) {
        if (chest == null || amount <= 0) return false;
        synchronized (lockFor(chest.getId())) {
            ChestState st = parse(chest);
            if (st.coins < amount) return false;
            st.coins -= amount;
            save(chest, st);
            return true;
        }
    }

    public static int getStoredCount(HabboItem chest) {
        if (chest == null) return 0;
        synchronized (lockFor(chest.getId())) {
            return parse(chest).items.size();
        }
    }

    public static boolean hasItemType(HabboItem chest, String itemName) {
        if (chest == null || itemName == null || itemName.trim().isEmpty()) return false;
        String needle = itemName.trim().toLowerCase();
        synchronized (lockFor(chest.getId())) {
            for (String s : parse(chest).items) {
                if (s != null && s.toLowerCase().equals(needle)) return true;
            }
        }
        return false;
    }

    public static void beginTransaction(int roomId, int userId) {
        ACTIVE_TX.add(roomId + ":" + userId);
    }

    public static boolean hasTransaction(int roomId, int userId) {
        return ACTIVE_TX.contains(roomId + ":" + userId);
    }

    public static void endTransaction(int roomId, int userId) {
        ACTIVE_TX.remove(roomId + ":" + userId);
    }

    public static class ChestState {
        int coins;
        List<String> items;

        ChestState(int coins, List<String> items) {
            this.coins = coins;
            this.items = items;
        }
    }
}
