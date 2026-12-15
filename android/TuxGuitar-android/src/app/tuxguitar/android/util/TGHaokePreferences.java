package app.tuxguitar.android.util;

import android.content.Context;
import android.content.SharedPreferences;

import app.tuxguitar.player.base.MidiPlayer;

public final class TGHaokePreferences {

	private static final String PREFS_NAME = "haoke_tuxguitar_prefs";
	private static final String KEY_DARK_CANVAS = "style.dark_canvas";
	private static final String KEY_METRONOME_VOLUME = "player.metronome_volume";

	private TGHaokePreferences() {
	}

	private static SharedPreferences getPrefs(Context context) {
		return context.getApplicationContext().getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
	}

	public static boolean isDarkCanvas(Context context) {
		if (context == null) {
			return false;
		}
		return getPrefs(context).getBoolean(KEY_DARK_CANVAS, false);
	}

	public static void setDarkCanvas(Context context, boolean darkCanvas) {
		if (context == null) {
			return;
		}
		getPrefs(context).edit().putBoolean(KEY_DARK_CANVAS, darkCanvas).apply();
	}

	public static int getMetronomeVolume(Context context) {
		if (context == null) {
			return MidiPlayer.DEFAULT_METRONOME_VOLUME;
		}
		int value = getPrefs(context).getInt(KEY_METRONOME_VOLUME, MidiPlayer.DEFAULT_METRONOME_VOLUME);
		return Math.max(0, Math.min(MidiPlayer.MAX_METRONOME_VOLUME, value));
	}

	public static void setMetronomeVolume(Context context, int volume) {
		if (context == null) {
			return;
		}
		int clamped = Math.max(0, Math.min(MidiPlayer.MAX_METRONOME_VOLUME, volume));
		getPrefs(context).edit().putInt(KEY_METRONOME_VOLUME, clamped).apply();
	}
}
