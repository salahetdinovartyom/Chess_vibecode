package com.chess.utils;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Preferences;

public class Profile {
    private static String nickname;

    private static final String DEV_NICKNAME = "CookiEars";

    public static String getNickname() {
        if (nickname == null) {
            Preferences prefs = Gdx.app.getPreferences("ChessPrefs");
            nickname = prefs.getString("nickname", "Player_" + (1000 + (int)(Math.random() * 9000)));
        }
        return nickname;
    }

    public static String getDisplayName() {
        String nick = getNickname();
        if (nick.equalsIgnoreCase(DEV_NICKNAME)) return nick + " [DEV]";
        return nick;
    }

    public static void setNickname(String name) {
        if (name == null || name.trim().isEmpty()) return;
        if (name.length() > 15) name = name.substring(0, 15);
        nickname = name.trim();
        Preferences prefs = Gdx.app.getPreferences("ChessPrefs");
        prefs.putString("nickname", nickname);
        prefs.flush();
    }
}
