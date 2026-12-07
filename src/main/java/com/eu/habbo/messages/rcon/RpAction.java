package com.eu.habbo.messages.rcon;

import com.eu.habbo.Emulator;
import com.eu.habbo.habbohotel.rooms.Room;
import com.eu.habbo.habbohotel.rooms.RoomChatMessageBubbles;
import com.eu.habbo.habbohotel.rooms.RoomLayout;
import com.eu.habbo.habbohotel.rooms.RoomTile;
import com.eu.habbo.habbohotel.rooms.RoomTileState;
import com.eu.habbo.habbohotel.rooms.RoomUnit;
import com.eu.habbo.habbohotel.rooms.RoomUnitStatus;
import com.eu.habbo.habbohotel.rooms.RoomUserRotation;
import com.eu.habbo.habbohotel.users.Habbo;
import com.eu.habbo.habbohotel.users.HabboItem;
import com.eu.habbo.messages.outgoing.rooms.users.RoomUserStatusComposer;
import com.eu.habbo.threading.runnables.RoomUnitWalkToLocation;
import com.eu.habbo.util.pathfinding.Rotation;
import com.google.gson.Gson;

import java.util.ArrayList;
import java.util.List;

public class RpAction extends RCONMessage<RpAction.JSON> {
    public RpAction() {
        super(JSON.class);
    }

    @Override
    public void handle(Gson gson, JSON json) {
        Habbo habbo = Emulator.getGameEnvironment().getHabboManager().getHabbo(json.user_id);
        if (habbo == null) {
            this.status = HABBO_NOT_FOUND;
            this.message = "offline";
            return;
        }

        Room room = habbo.getHabboInfo().getCurrentRoom();
        RoomUnit unit = habbo.getRoomUnit();

        // Dispensador RP realista: caminar hasta el furni, girar hacia él, animar apertura, entregar handitem y cerrar
        if (json.dispense_object_id != null && json.dispense_object_id > 0 && room != null && unit != null && room.getLayout() != null) {
            HabboItem item = room.getHabboItem(json.dispense_object_id);
            if (item != null && item.getBaseItem() != null) {
                this.handleDispenserInteraction(habbo, room, unit, item, json);
                return;
            }
        }

        if (room != null && unit != null) {
            if (json.effect != null) {
                int duration = (json.effect_duration != null && json.effect_duration > 0) ? json.effect_duration : -1;
                room.giveEffect(habbo, json.effect, duration);
            }

            if (json.handitem != null) {
                room.giveHandItem(habbo, json.handitem);
            }

            if (json.posture != null && !json.posture.isEmpty()) {
                String p = json.posture.toLowerCase();
                if ("lay".equals(p)) {
                    unit.stopWalking();
                    unit.removeStatus(RoomUnitStatus.SIT);
                    unit.cmdLay = true;
                    unit.setBodyRotation(RoomUserRotation.values()[unit.getBodyRotation().getValue() - unit.getBodyRotation().getValue() % 2]);
                    unit.setStatus(RoomUnitStatus.LAY, "0.5");
                    room.sendComposer(new RoomUserStatusComposer(unit).compose());
                } else if ("sit".equals(p)) {
                    unit.stopWalking();
                    unit.removeStatus(RoomUnitStatus.LAY);
                    unit.cmdLay = false;
                    unit.cmdSit = true;
                    unit.setStatus(RoomUnitStatus.SIT, "0.5");
                    room.sendComposer(new RoomUserStatusComposer(unit).compose());
                } else if ("stand".equals(p)) {
                    unit.cmdLay = false;
                    unit.cmdSit = false;
                    unit.removeStatus(RoomUnitStatus.LAY);
                    unit.removeStatus(RoomUnitStatus.SIT);
                    room.sendComposer(new RoomUserStatusComposer(unit).compose());
                }
            }

            if (json.freeze_ms != null) {
                if (json.freeze_ms <= 0) {
                    unit.setCanWalk(true);
                } else {
                    unit.stopWalking();
                    unit.setCanWalk(false);
                    int delayMs = Math.min(300000, json.freeze_ms);
                    final Habbo targetHabbo = habbo;
                    Emulator.getThreading().run(() -> {
                        if (targetHabbo.getRoomUnit() != null) {
                            targetHabbo.getRoomUnit().setCanWalk(true);
                        }
                    }, delayMs);
                }
            }
        }

        this.sendChatMessage(habbo, json);
    }

    private void sendChatMessage(Habbo habbo, JSON json) {
        if (habbo == null || json.message == null || json.message.isEmpty()) return;
        RoomChatMessageBubbles bubble = (json.bubble_id != null && json.bubble_id >= 0)
            ? RoomChatMessageBubbles.getBubble(json.bubble_id)
            : habbo.getHabboStats().chatColor;
        String type = json.talk_type != null ? json.talk_type.toLowerCase() : "talk";
        if ("shout".equals(type)) {
            habbo.shout(json.message, bubble);
        } else if ("whisper".equals(type)) {
            habbo.whisper(json.message, bubble);
        } else {
            habbo.talk(json.message, bubble);
        }
    }

    private void handleDispenserInteraction(final Habbo habbo, final Room room, final RoomUnit unit, final HabboItem item, final JSON json) {
        RoomLayout layout = room.getLayout();
        RoomTile currentTile = unit.getCurrentLocation();
        if (layout == null || currentTile == null) return;

        int rawW = Math.max(1, item.getBaseItem().getWidth());
        int rawL = Math.max(1, item.getBaseItem().getLength());
        int w = (item.getRotation() == 2 || item.getRotation() == 6) ? rawL : rawW;
        int l = (item.getRotation() == 2 || item.getRotation() == 6) ? rawW : rawL;
        int minX = item.getX();
        int minY = item.getY();
        int maxX = minX + w - 1;
        int maxY = minY + l - 1;

        RoomTile frontTile = HabboItem.getSquareInFront(layout, item);
        boolean frontUsable = frontTile != null
            && (frontTile.state == RoomTileState.OPEN || frontTile.state == RoomTileState.SIT || currentTile.is(frontTile.x, frontTile.y));

        // Reunir casillas adyacentes válidas alrededor de la huella del furni
        List<RoomTile> adjacentTiles = new ArrayList<>();
        for (int tx = minX - 1; tx <= maxX + 1; tx++) {
            for (int ty = minY - 1; ty <= maxY + 1; ty++) {
                if (tx >= minX && tx <= maxX && ty >= minY && ty <= maxY) continue;
                RoomTile t = layout.getTile((short) tx, (short) ty);
                if (t == null) continue;
                if (t.state == RoomTileState.OPEN || t.state == RoomTileState.SIT || currentTile.is(t.x, t.y)) {
                    adjacentTiles.add(t);
                }
            }
        }

        // Si el furni es caminable, también permitir su propia casilla
        RoomTile itemTile = layout.getTile(item.getX(), item.getY());
        if (itemTile != null && (itemTile.state == RoomTileState.OPEN || itemTile.state == RoomTileState.SIT || currentTile.is(itemTile.x, itemTile.y))) {
            adjacentTiles.add(itemTile);
        }

        final Runnable performDispense = () -> {
            if (habbo.getHabboInfo().getCurrentRoom() != room || habbo.getRoomUnit() != unit) return;

            // Girar hacia el furni dispensador
            if (!unit.isWalking() && !unit.hasStatus(RoomUnitStatus.SIT) && !unit.hasStatus(RoomUnitStatus.LAY)) {
                RoomUserRotation targetRot = RoomUserRotation.values()[Rotation.Calculate(unit.getX(), unit.getY(), item.getX(), item.getY())];
                if (unit.getBodyRotation() != targetRot) {
                    unit.setRotation(targetRot);
                    unit.statusUpdate(true);
                    room.sendComposer(new RoomUserStatusComposer(unit).compose());
                }
            }

            // Animar apertura / dispensado del furni
            final String prevExtra = (item.getExtradata() != null && !item.getExtradata().isEmpty()) ? item.getExtradata() : "0";
            final boolean canAnimate = prevExtra.equals("0") || prevExtra.equals("1") || prevExtra.isEmpty();
            if (canAnimate) {
                item.setExtradata("1");
                room.updateItem(item);
            }

            // Esperar la animación del furni antes de entregar el handitem y mostrar la acción
            Emulator.getThreading().run(() -> {
                if (habbo.getHabboInfo().getCurrentRoom() == room && habbo.getRoomUnit() == unit) {
                    if (json.handitem != null) {
                        room.giveHandItem(habbo, json.handitem);
                    }
                    this.sendChatMessage(habbo, json);
                }

                if (canAnimate) {
                    Emulator.getThreading().run(() -> {
                        if (room.isLoaded() && "1".equals(item.getExtradata())) {
                            item.setExtradata("0");
                            room.updateItem(item);
                        }
                    }, 500);
                }
            }, 1200);
        };

        // Si el avatar ya está en la casilla frontal (o adyacente si la frontal no está libre), dispensar de inmediato
        boolean alreadyAtFront = frontTile != null && currentTile.is(frontTile.x, frontTile.y);
        boolean alreadyAdjacent = false;
        for (RoomTile t : adjacentTiles) {
            if (currentTile.is(t.x, t.y)) {
                alreadyAdjacent = true;
                break;
            }
        }

        if (alreadyAtFront || (!frontUsable && alreadyAdjacent)) {
            performDispense.run();
            return;
        }

        // Elegir destino: priorizar casilla frontal si tiene camino alcanzable; si no, la adyacente alcanzable más cercana
        RoomTile targetTile = null;
        if (frontUsable && !frontTile.hasUnits()) {
            java.util.Deque<RoomTile> frontPath = layout.findPath(currentTile, frontTile, frontTile, unit);
            if (frontPath != null && !frontPath.isEmpty()) {
                targetTile = frontTile;
            }
        }
        if (targetTile == null) {
            double bestDist = Double.MAX_VALUE;
            for (RoomTile t : adjacentTiles) {
                if (t.hasUnits() && !currentTile.is(t.x, t.y)) continue;
                double d = t.distance(currentTile);
                if (d < bestDist) {
                    java.util.Deque<RoomTile> path = layout.findPath(currentTile, t, t, unit);
                    if (path != null && !path.isEmpty()) {
                        bestDist = d;
                        targetTile = t;
                    }
                }
            }
            if (targetTile == null && frontUsable) {
                targetTile = frontTile;
            } else if (targetTile == null && !adjacentTiles.isEmpty()) {
                targetTile = adjacentTiles.get(0);
            }
        }

        if (targetTile == null) {
            // Furni completamente rodeado/inaccesible: si al menos está adyacente dispensar, si no cancelar
            if (alreadyAdjacent) {
                performDispense.run();
            }
            return;
        }

        List<Runnable> onSuccess = new ArrayList<>();
        List<Runnable> onFail = new ArrayList<>();
        onSuccess.add(performDispense);
        onFail.add(() -> {
            if (habbo.getHabboInfo().getCurrentRoom() != room || unit.getCurrentLocation() == null) return;
            int dx = Math.max(0, Math.max(minX - unit.getX(), unit.getX() - maxX));
            int dy = Math.max(0, Math.max(minY - unit.getY(), unit.getY() - maxY));
            if (dx <= 1 && dy <= 1) {
                performDispense.run();
            }
        });

        unit.setGoalLocation(targetTile);
        Emulator.getThreading().run(new RoomUnitWalkToLocation(unit, targetTile, room, onSuccess, onFail));
    }

    static class JSON {
        public int user_id;
        public Integer effect;
        public Integer effect_duration;
        public Integer handitem;
        public Integer dispense_object_id;
        public String posture;
        public Integer freeze_ms;
        public String message;
        public String talk_type;
        public Integer bubble_id;
    }
}
