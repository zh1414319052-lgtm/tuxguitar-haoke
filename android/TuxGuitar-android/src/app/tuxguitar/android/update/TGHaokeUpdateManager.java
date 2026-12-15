package app.tuxguitar.android.update;

import android.app.AlertDialog;
import android.content.Context;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageInfo;
import android.net.Uri;
import android.os.Build;
import android.widget.Toast;

import java.util.Locale;
import java.util.concurrent.atomic.AtomicBoolean;

import app.tuxguitar.android.R;
import app.tuxguitar.android.activity.TGActivity;
import app.tuxguitar.android.util.TGHaokeLocaleHelper;
import app.tuxguitar.player.base.MidiPlayer;
import app.tuxguitar.util.update.TGHaokeUpdateClient;

/**
 * Android client update coordinator backed by Haoke Ed25519 signed update metadata.
 * - Quiet check on foreground with 1-minute debounce and bounded retry (max 2 attempts).
 * - Manual check from Settings -> About -> Check for Haoke updates.
 * - Never interrupts active playback and never downloads or installs APKs directly.
 */
public final class TGHaokeUpdateManager {

	private static final String PREFS_NAME = "haoke_signed_update_state";
	private static final String KEY_LAST_CHECK_MS = "last_check_ms";
	private static final String KEY_LAST_REVISION = "last_revision";
	private static final String KEY_SNOOZE_UNTIL_MS = "snooze_until_ms";
	private static final String KEY_IGNORED_RELEASE = "ignored_release_id";

	private static final long MIN_QUIET_INTERVAL_MS = 60L * 1000L;
	private static final long SNOOZE_DURATION_MS = 24L * 60L * 60L * 1000L;
	private static final AtomicBoolean IN_FLIGHT = new AtomicBoolean(false);
	private static volatile boolean dialogVisible = false;

	private TGHaokeUpdateManager() {
	}

	public static void checkQuietly(final TGActivity activity) {
		if (activity == null || activity.isFinishing() || activity.isDestroyed() || dialogVisible) {
			return;
		}
		final Context appCtx = activity.getApplicationContext();
		final SharedPreferences prefs = appCtx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
		long now = System.currentTimeMillis();
		long lastCheck = prefs.getLong(KEY_LAST_CHECK_MS, 0L);
		if (now - lastCheck < MIN_QUIET_INTERVAL_MS) {
			return;
		}
		long snoozeUntil = prefs.getLong(KEY_SNOOZE_UNTIL_MS, 0L);
		if (now < snoozeUntil) {
			return;
		}
		if (!IN_FLIGHT.compareAndSet(false, true)) {
			return;
		}
		prefs.edit().putLong(KEY_LAST_CHECK_MS, now).apply();

		Thread worker = new Thread(new Runnable() {
			@Override
			public void run() {
				try {
					TGHaokeUpdateClient.UpdateResult result = executeWithRetry(appCtx, prefs, 2);
					if (result == null || result.status != TGHaokeUpdateClient.Status.UPDATE_AVAILABLE) {
						return;
					}
					String ignored = prefs.getString(KEY_IGNORED_RELEASE, "");
					if (result.releaseId != null && result.releaseId.equals(ignored)) {
						return;
					}
					presentUpdateIfSafe(activity, appCtx, prefs, result, false);
				} finally {
					IN_FLIGHT.set(false);
				}
			}
		}, "HaokeUpdateQuiet");
		worker.setDaemon(true);
		worker.start();
	}

	public static void checkManually(final TGActivity activity) {
		if (activity == null || activity.isFinishing() || activity.isDestroyed()) {
			return;
		}
		final Context appCtx = activity.getApplicationContext();
		final SharedPreferences prefs = appCtx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
		if (!IN_FLIGHT.compareAndSet(false, true)) {
			Toast.makeText(activity, R.string.haoke_update_checking, Toast.LENGTH_SHORT).show();
			return;
		}
		Toast.makeText(activity, R.string.haoke_update_checking, Toast.LENGTH_SHORT).show();

		Thread worker = new Thread(new Runnable() {
			@Override
			public void run() {
				try {
					final TGHaokeUpdateClient.UpdateResult result = executeWithRetry(appCtx, prefs, 1);
					activity.runOnUiThread(new Runnable() {
						@Override
						public void run() {
							if (activity.isFinishing() || activity.isDestroyed()) {
								return;
							}
							if (result != null && result.status == TGHaokeUpdateClient.Status.UPDATE_AVAILABLE) {
								showUpdateDialog(activity, prefs, result);
							} else if (result != null && result.status == TGHaokeUpdateClient.Status.UP_TO_DATE) {
								Toast.makeText(activity,
										activity.getString(R.string.haoke_update_up_to_date, resolveLocalVersionName(appCtx)),
										Toast.LENGTH_LONG).show();
							} else {
								Toast.makeText(activity, R.string.haoke_update_unavailable, Toast.LENGTH_LONG).show();
							}
						}
					});
				} finally {
					IN_FLIGHT.set(false);
				}
			}
		}, "HaokeUpdateManual");
		worker.setDaemon(true);
		worker.start();
	}

	private static TGHaokeUpdateClient.UpdateResult executeWithRetry(
			Context appCtx, SharedPreferences prefs, int maxAttempts) {
		int localCode = resolveLocalVersionCode(appCtx);
		String localName = resolveLocalVersionName(appCtx);
		long lastRev = prefs.getLong(KEY_LAST_REVISION, 0L);

		TGHaokeUpdateClient.UpdateResult result = null;
		for (int attempt = 0; attempt < maxAttempts; attempt++) {
			result = TGHaokeUpdateClient.checkForUpdate(
					TGHaokeUpdateClient.PLATFORM_ANDROID,
					appCtx.getPackageName(),
					localCode,
					localName,
					lastRev,
					Build.VERSION.SDK_INT);
			if (result.status != TGHaokeUpdateClient.Status.UNAVAILABLE) {
				if (result.revision > lastRev) {
					prefs.edit().putLong(KEY_LAST_REVISION, result.revision).apply();
				}
				return result;
			}
			if (attempt + 1 < maxAttempts) {
				try {
					Thread.sleep(1500L);
				} catch (InterruptedException ignored) {
					Thread.currentThread().interrupt();
					break;
				}
			}
		}
		return result;
	}

	private static void presentUpdateIfSafe(
			final TGActivity activity,
			final Context appCtx,
			final SharedPreferences prefs,
			final TGHaokeUpdateClient.UpdateResult result,
			final boolean isManual) {
		activity.runOnUiThread(new Runnable() {
			@Override
			public void run() {
				if (activity.isFinishing() || activity.isDestroyed() || dialogVisible) {
					return;
				}
				if (!isManual) {
					try {
						if (MidiPlayer.getInstance(activity.findContext()).isRunning()) {
							return;
						}
					} catch (Throwable ignored) {
					}
				}
				showUpdateDialog(activity, prefs, result);
			}
		});
	}

	private static void showUpdateDialog(
			final TGActivity activity,
			final SharedPreferences prefs,
			final TGHaokeUpdateClient.UpdateResult result) {
		dialogVisible = true;
		boolean isZh = isChineseUi();
		String notes = result.resolveLocalizedNotes(isZh);
		String title = activity.getString(R.string.haoke_update_dialog_title,
				result.versionName != null ? result.versionName : "");

		AlertDialog.Builder builder = new AlertDialog.Builder(activity);
		builder.setTitle(title);
		if (notes != null && !notes.isEmpty()) {
			builder.setMessage(notes);
		}
		builder.setPositiveButton(R.string.haoke_update_open_page, new DialogInterface.OnClickListener() {
			@Override
			public void onClick(DialogInterface dialog, int which) {
				openVerifiedUrl(activity, result.pageUrl);
			}
		});
		builder.setNegativeButton(R.string.haoke_update_later, new DialogInterface.OnClickListener() {
			@Override
			public void onClick(DialogInterface dialog, int which) {
				prefs.edit().putLong(KEY_SNOOZE_UNTIL_MS, System.currentTimeMillis() + SNOOZE_DURATION_MS).apply();
			}
		});
		builder.setNeutralButton(R.string.haoke_update_ignore, new DialogInterface.OnClickListener() {
			@Override
			public void onClick(DialogInterface dialog, int which) {
				if (result.releaseId != null && !result.releaseId.isEmpty()) {
					prefs.edit().putString(KEY_IGNORED_RELEASE, result.releaseId).apply();
				}
			}
		});
		builder.setOnDismissListener(new DialogInterface.OnDismissListener() {
			@Override
			public void onDismiss(DialogInterface dialog) {
				dialogVisible = false;
			}
		});
		builder.show();
	}

	private static void openVerifiedUrl(TGActivity activity, String url) {
		if (!TGHaokeUpdateClient.isAllowedHaokeHttpsUrl(url)) {
			return;
		}
		try {
			Intent intent = new Intent(Intent.ACTION_VIEW, Uri.parse(url));
			intent.addCategory(Intent.CATEGORY_BROWSABLE);
			activity.startActivity(intent);
		} catch (Throwable ignored) {
			Toast.makeText(activity, activity.getString(R.string.preferences_about_browser_error, url), Toast.LENGTH_LONG).show();
		}
	}

	private static boolean isChineseUi() {
		Locale loc = TGHaokeLocaleHelper.resolveDisplayLocale();
		return loc != null && "zh".equalsIgnoreCase(loc.getLanguage());
	}

	private static int resolveLocalVersionCode(Context ctx) {
		try {
			PackageInfo info = ctx.getPackageManager().getPackageInfo(ctx.getPackageName(), 0);
			if (info != null) {
				if (Build.VERSION.SDK_INT >= 28) {
					return (int) info.getLongVersionCode();
				}
				return info.versionCode;
			}
		} catch (Throwable ignored) {
		}
		return TGHaokeUpdateClient.CURRENT_RELEASE_CODE;
	}

	private static String resolveLocalVersionName(Context ctx) {
		try {
			PackageInfo info = ctx.getPackageManager().getPackageInfo(ctx.getPackageName(), 0);
			if (info != null && info.versionName != null && !info.versionName.isEmpty()) {
				return info.versionName;
			}
		} catch (Throwable ignored) {
		}
		return TGHaokeUpdateClient.CURRENT_RELEASE_VERSION;
	}
}
