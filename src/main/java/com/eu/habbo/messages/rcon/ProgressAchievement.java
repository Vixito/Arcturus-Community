package com.eu.habbo.messages.rcon;

import com.eu.habbo.Emulator;
import com.eu.habbo.habbohotel.achievements.Achievement;
import com.eu.habbo.habbohotel.achievements.AchievementManager;
import com.eu.habbo.habbohotel.users.Habbo;
import com.google.gson.Gson;

public class ProgressAchievement extends RCONMessage<ProgressAchievement.ProgressAchievementJSON> {

    public ProgressAchievement() {
        super(ProgressAchievementJSON.class);
    }

    @Override
    public void handle(Gson gson, ProgressAchievementJSON json) {
        Habbo habbo = Emulator.getGameEnvironment().getHabboManager().getHabbo(json.user_id);

        if (habbo != null) {
            Achievement achievement = null;
            if (json.achievement_name != null && !json.achievement_name.trim().isEmpty()) {
                achievement = Emulator.getGameEnvironment().getAchievementManager().getAchievement(json.achievement_name.trim());
            }
            if (achievement == null && json.achievement_id > 0) {
                achievement = Emulator.getGameEnvironment().getAchievementManager().getAchievement(json.achievement_id);
            }
            if (achievement != null) {
                AchievementManager.progressAchievement(habbo, achievement, json.progress);
            } else {
                this.status = RCONMessage.STATUS_ERROR;
            }
        } else {
            this.status = RCONMessage.HABBO_NOT_FOUND;
        }
    }

    static class ProgressAchievementJSON {

        public int user_id;


        public int achievement_id;


        public String achievement_name;


        public int progress;
    }
}