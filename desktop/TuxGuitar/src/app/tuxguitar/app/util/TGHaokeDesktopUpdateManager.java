package app.tuxguitar.app.util;

import java.awt.Desktop;
import java.net.URI;
import java.util.Locale;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.prefs.Preferences;

import app.tuxguitar.app.TuxGuitar;
import app.tuxguitar.app.ui.TGApplication;
import app.tuxguitar.app.view.main.TGWindow;
import app.tuxguitar.app.view.util.TGDialogUtil;
import app.tuxguitar.player.base.MidiPlayer;
import app.tuxguitar.ui.UIFactory;
import app.tuxguitar.ui.event.UISelectionEvent;
import app.tuxguitar.ui.event.UISelectionListener;
import app.tuxguitar.ui.layout.UITableLayout;
import app.tuxguitar.ui.widget.UIButton;
import app.tuxguitar.ui.widget.UILabel;
import app.tuxguitar.ui.widget.UIPanel;
import app.tuxguitar.ui.widget.UIReadOnlyTextBox;
import app.tuxguitar.ui.widget.UIWindow;
import app.tuxguitar.util.TGContext;
import app.tuxguitar.util.TGHaokeLocaleResolver;
import app.tuxguitar.util.TGSynchronizer;
import app.tuxguitar.util.update.TGHaokeUpdateClient;

/**
 * Desktop (Windows & macOS) signed update coordinator backed by Haoke Ed25519 v2 envelopes.
 * - Quiet background check after startup (1-minute debounce, max 2 retries, never interrupts playback).
 * - Manual check from Help menu or About dialog.
 * - Never downloads or executes installers directly; opens verified https://haoke.org release page in browser.
 */
public final class TGHaokeDesktopUpdateManager {

	private static final String PREF_LAST_CHECK = "haoke.update.lastCheckMs";
	private static final String PREF_LAST_REVISION = "haoke.update.lastRevision";
	private static final String PREF_SNOOZE_UNTIL = "haoke.update.snoozeUntilMs";
	private static final String PREF_IGNORED_RELEASE = "haoke.update.ignoredReleaseId";

	private static final long MIN_QUIET_INTERVAL_MS = 60L * 1000L;
	private static final long SNOOZE_DURATION_MS = 24L * 60L * 60L * 1000L;
	private static final AtomicBoolean IN_FLIGHT = new AtomicBoolean(false);
	private static volatile boolean dialogOpen = false;

	private TGHaokeDesktopUpdateManager() {
	}

	public static void scheduleQuietStartupCheck(final TGContext context) {
		Thread t = new Thread(new Runnable() {
			@Override
			public void run() {
				try {
					Thread.sleep(4000L);
				} catch (InterruptedException ignored) {
					Thread.currentThread().interrupt();
					return;
				}
				checkQuietly(context);
			}
		}, "HaokeDesktopUpdateDelay");
		t.setDaemon(true);
		t.start();
	}

	public static void checkQuietly(final TGContext context) {
		if (context == null || dialogOpen) {
			return;
		}
		final Preferences prefs = Preferences.userNodeForPackage(TGHaokeDesktopUpdateManager.class);
		long now = System.currentTimeMillis();
		if (now - prefs.getLong(PREF_LAST_CHECK, 0L) < MIN_QUIET_INTERVAL_MS) {
			return;
		}
		if (now < prefs.getLong(PREF_SNOOZE_UNTIL, 0L)) {
			return;
		}
		if (!IN_FLIGHT.compareAndSet(false, true)) {
			return;
		}
		prefs.putLong(PREF_LAST_CHECK, now);

		Thread worker = new Thread(new Runnable() {
			@Override
			public void run() {
				try {
					final TGHaokeUpdateClient.UpdateResult result = executeWithRetry(prefs, 2);
					if (result == null || result.status != TGHaokeUpdateClient.Status.UPDATE_AVAILABLE) {
						return;
					}
					String ignored = prefs.get(PREF_IGNORED_RELEASE, "");
					if (result.releaseId != null && result.releaseId.equals(ignored)) {
						return;
					}
					TGSynchronizer.getInstance(context).executeLater(new Runnable() {
						@Override
						public void run() {
							try {
								if (dialogOpen || MidiPlayer.getInstance(context).isRunning()) {
									return;
								}
								UIWindow parent = TGWindow.getInstance(context).getWindow();
								if (parent != null && !parent.isDisposed()) {
									showUpdateDialog(context, parent, prefs, result);
								}
							} catch (Throwable ignoredErr) {
							}
						}
					});
				} finally {
					IN_FLIGHT.set(false);
				}
			}
		}, "HaokeDesktopUpdateQuiet");
		worker.setDaemon(true);
		worker.start();
	}

	public static void checkManually(final TGContext context, final UIWindow parentWindow) {
		if (context == null) {
			return;
		}
		final Preferences prefs = Preferences.userNodeForPackage(TGHaokeDesktopUpdateManager.class);
		if (!IN_FLIGHT.compareAndSet(false, true)) {
			return;
		}

		Thread worker = new Thread(new Runnable() {
			@Override
			public void run() {
				try {
					final TGHaokeUpdateClient.UpdateResult result = executeWithRetry(prefs, 1);
					TGSynchronizer.getInstance(context).executeLater(new Runnable() {
						@Override
						public void run() {
							UIWindow host = parentWindow;
							if (host == null || host.isDisposed()) {
								host = TGWindow.getInstance(context).getWindow();
							}
							if (host == null || host.isDisposed()) {
								return;
							}
							if (result != null && result.status == TGHaokeUpdateClient.Status.UPDATE_AVAILABLE) {
								showUpdateDialog(context, host, prefs, result);
							} else if (result != null && result.status == TGHaokeUpdateClient.Status.UP_TO_DATE) {
								String msg = TuxGuitar.getProperty("help.check-updates.up-to-date")
										.replace("{0}", TGHaokeUpdateClient.CURRENT_RELEASE_VERSION);
								TGMessageDialogUtil.infoMessage(context, host, TuxGuitar.getProperty("help.check-updates"), msg);
							} else {
								TGMessageDialogUtil.infoMessage(context, host,
										TuxGuitar.getProperty("help.check-updates"),
										TuxGuitar.getProperty("help.check-updates.unavailable"));
							}
						}
					});
				} finally {
					IN_FLIGHT.set(false);
				}
			}
		}, "HaokeDesktopUpdateManual");
		worker.setDaemon(true);
		worker.start();
	}

	private static TGHaokeUpdateClient.UpdateResult executeWithRetry(Preferences prefs, int maxAttempts) {
		String os = System.getProperty("os.name", "").toLowerCase(Locale.ROOT);
		String platform;
		String appId;
		if (os.contains("mac") || os.contains("darwin")) {
			platform = TGHaokeUpdateClient.PLATFORM_MACOS;
			appId = TGHaokeUpdateClient.APP_ID_MACOS;
		} else {
			platform = TGHaokeUpdateClient.PLATFORM_WINDOWS;
			appId = TGHaokeUpdateClient.APP_ID_WINDOWS;
		}
		long lastRev = prefs.getLong(PREF_LAST_REVISION, 0L);

		TGHaokeUpdateClient.UpdateResult result = null;
		for (int attempt = 0; attempt < maxAttempts; attempt++) {
			result = TGHaokeUpdateClient.checkForUpdate(
					platform,
					appId,
					TGHaokeUpdateClient.CURRENT_RELEASE_CODE,
					TGHaokeUpdateClient.CURRENT_RELEASE_VERSION,
					lastRev,
					0);
			if (result.status != TGHaokeUpdateClient.Status.UNAVAILABLE) {
				if (result.revision > lastRev) {
					prefs.putLong(PREF_LAST_REVISION, result.revision);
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

	private static void showUpdateDialog(
			final TGContext context,
			final UIWindow parent,
			final Preferences prefs,
			final TGHaokeUpdateClient.UpdateResult result) {
		dialogOpen = true;
		final UIFactory uiFactory = TGApplication.getInstance(context).getFactory();
		final UITableLayout layout = new UITableLayout();
		final UIWindow dialog = uiFactory.createWindow(parent, true, false);
		dialog.setLayout(layout);

		String ver = result.versionName != null ? result.versionName : "";
		String title = TuxGuitar.getProperty("help.check-updates.available-title").replace("{0}", ver);
		dialog.setText(title);

		UILabel header = uiFactory.createLabel(dialog);
		header.setText(title);
		layout.set(header, 1, 1, UITableLayout.ALIGN_FILL, UITableLayout.ALIGN_CENTER, true, false);

		boolean isZh = TGHaokeLocaleResolver.isChineseLocale(app.tuxguitar.util.TGMessagesManager.getInstance().getLocale());
		String notes = result.resolveLocalizedNotes(isZh);
		UIReadOnlyTextBox box = uiFactory.createReadOnlyTextBox(dialog, true, false);
		box.setText(notes != null && !notes.isEmpty() ? notes : result.pageUrl);
		layout.set(box, 2, 1, UITableLayout.ALIGN_FILL, UITableLayout.ALIGN_FILL, true, true, 1, 1, 460f, 180f, null);

		UITableLayout btnLayout = new UITableLayout();
		UIPanel btnPanel = uiFactory.createPanel(dialog, false);
		btnPanel.setLayout(btnLayout);
		layout.set(btnPanel, 3, 1, UITableLayout.ALIGN_FILL, UITableLayout.ALIGN_FILL, true, false);

		UIButton btnIgnore = uiFactory.createButton(btnPanel);
		btnIgnore.setText(TuxGuitar.getProperty("help.check-updates.ignore"));
		btnIgnore.addSelectionListener(new UISelectionListener() {
			@Override
			public void onSelect(UISelectionEvent event) {
				if (result.releaseId != null && !result.releaseId.isEmpty()) {
					prefs.put(PREF_IGNORED_RELEASE, result.releaseId);
				}
				dialogOpen = false;
				dialog.dispose();
			}
		});
		btnLayout.set(btnIgnore, 1, 1, UITableLayout.ALIGN_LEFT, UITableLayout.ALIGN_FILL, true, false, 1, 1, 100f, 28f, null);

		UIButton btnLater = uiFactory.createButton(btnPanel);
		btnLater.setText(TuxGuitar.getProperty("help.check-updates.later"));
		btnLater.addSelectionListener(new UISelectionListener() {
			@Override
			public void onSelect(UISelectionEvent event) {
				prefs.putLong(PREF_SNOOZE_UNTIL, System.currentTimeMillis() + SNOOZE_DURATION_MS);
				dialogOpen = false;
				dialog.dispose();
			}
		});
		btnLayout.set(btnLater, 1, 2, UITableLayout.ALIGN_RIGHT, UITableLayout.ALIGN_FILL, false, false, 1, 1, 95f, 28f, null);

		UIButton btnOpen = uiFactory.createButton(btnPanel);
		btnOpen.setDefaultButton();
		btnOpen.setText(TuxGuitar.getProperty("help.check-updates.open-page"));
		btnOpen.addSelectionListener(new UISelectionListener() {
			@Override
			public void onSelect(UISelectionEvent event) {
				if (TGHaokeUpdateClient.isAllowedHaokeHttpsUrl(result.pageUrl)) {
					openExternalBrowser(result.pageUrl);
				}
				dialogOpen = false;
				dialog.dispose();
			}
		});
		btnLayout.set(btnOpen, 1, 3, UITableLayout.ALIGN_RIGHT, UITableLayout.ALIGN_FILL, false, false, 1, 1, 110f, 28f, null);

		TGDialogUtil.openDialog(dialog, TGDialogUtil.OPEN_STYLE_CENTER | TGDialogUtil.OPEN_STYLE_PACK);
	}

	private static boolean openExternalBrowser(String url) {
		try {
			if (Desktop.isDesktopSupported()) {
				Desktop desktop = Desktop.getDesktop();
				if (desktop.isSupported(Desktop.Action.BROWSE)) {
					desktop.browse(new URI(url));
					return true;
				}
			}
		} catch (Throwable ignored) {
		}
		try {
			String os = System.getProperty("os.name", "").toLowerCase(Locale.ROOT);
			if (os.contains("win")) {
				new ProcessBuilder("rundll32", "url.dll,FileProtocolHandler", url).start();
				return true;
			}
			if (os.contains("mac") || os.contains("darwin")) {
				new ProcessBuilder("open", url).start();
				return true;
			}
			new ProcessBuilder("xdg-open", url).start();
			return true;
		} catch (Throwable ignored) {
			return false;
		}
	}
}
