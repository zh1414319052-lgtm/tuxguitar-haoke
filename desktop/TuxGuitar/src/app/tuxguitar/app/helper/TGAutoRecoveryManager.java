package app.tuxguitar.app.helper;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.FilenameFilter;
import java.net.URI;
import java.net.URL;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Timer;
import java.util.TimerTask;

import app.tuxguitar.action.TGActionManager;
import app.tuxguitar.app.TuxGuitar;
import app.tuxguitar.app.action.impl.file.TGReadURLAction;
import app.tuxguitar.app.action.impl.view.TGOpenViewAction;
import app.tuxguitar.app.document.TGDocument;
import app.tuxguitar.app.document.TGDocumentListManager;
import app.tuxguitar.app.system.config.TGConfigKeys;
import app.tuxguitar.app.system.config.TGConfigManager;
import app.tuxguitar.app.util.TGFileUtils;
import app.tuxguitar.app.view.dialog.confirm.TGConfirmDialog;
import app.tuxguitar.app.view.dialog.confirm.TGConfirmDialogController;
import app.tuxguitar.document.TGDocumentContextAttributes;
import app.tuxguitar.document.TGDocumentManager;
import app.tuxguitar.editor.TGEditorManager;
import app.tuxguitar.editor.action.TGActionProcessor;
import app.tuxguitar.editor.action.file.TGLoadSongAction;
import app.tuxguitar.io.base.TGFileFormatManager;
import app.tuxguitar.io.base.TGSongReaderHandle;
import app.tuxguitar.io.base.TGSongStreamContext;
import app.tuxguitar.io.base.TGSongWriterHandle;
import app.tuxguitar.io.tg.TGStream;
import app.tuxguitar.player.base.MidiPlayer;
import app.tuxguitar.song.managers.TGSongManager;
import app.tuxguitar.song.models.TGSong;
import app.tuxguitar.util.TGContext;
import app.tuxguitar.util.TGSynchronizer;
import app.tuxguitar.util.singleton.TGSingletonFactory;
import app.tuxguitar.util.singleton.TGSingletonUtil;

public class TGAutoRecoveryManager {

	private static final long AUTOSAVE_INTERVAL_MS = 60_000L;
	private static final String AUTOSAVE_DIR_NAME = "haoke-autosave";
	private static final String DRAFT_PREFIX = "draft-";
	private static final String DRAFT_SUFFIX = ".tg";
	private static final String URI_DELIMITER = "|";

	private final TGContext context;
	private Timer timer;
	private volatile boolean stopped;

	private TGAutoRecoveryManager(TGContext context) {
		this.context = context;
		this.stopped = false;
	}

	public File getAutoSaveDirectory() {
		return new File(TGFileUtils.PATH_USER_CONFIG, AUTOSAVE_DIR_NAME);
	}

	public synchronized void start() {
		if (this.timer != null) {
			return;
		}
		this.stopped = false;
		this.timer = new Timer("TuxGuitar-AutoSave", true);
		this.timer.schedule(new TimerTask() {
			@Override
			public void run() {
				if (!stopped) {
					performAutoSaveSnapshot();
				}
			}
		}, AUTOSAVE_INTERVAL_MS, AUTOSAVE_INTERVAL_MS);
	}

	public synchronized void stop() {
		this.stopped = true;
		if (this.timer != null) {
			this.timer.cancel();
			this.timer = null;
		}
	}

	public void onCleanExit() {
		this.stop();
		this.saveLastOpenedFiles();
		this.clearDrafts();
	}

	public void saveLastOpenedFiles() {
		try {
			TGDocumentListManager docList = TGDocumentListManager.getInstance(this.context);
			StringBuilder sb = new StringBuilder();
			for (TGDocument doc : docList.getDocuments()) {
				URI uri = doc.getUri();
				if (uri != null && "file".equalsIgnoreCase(uri.getScheme())) {
					try {
						File file = new File(uri);
						if (file.isFile()) {
							if (sb.length() > 0) {
								sb.append(URI_DELIMITER);
							}
							sb.append(uri.toString());
						}
					} catch (Throwable ignored) {
					}
				}
			}
			TGConfigManager.getInstance(this.context).setValue(TGConfigKeys.LAST_OPENED_FILES, sb.toString());
		} catch (Throwable t) {
			t.printStackTrace();
		}
	}

	public List<URL> getLastOpenedFileUrls() {
		List<URL> urls = new ArrayList<URL>();
		TGConfigManager config = TGConfigManager.getInstance(this.context);
		if (!config.getBooleanValue(TGConfigKeys.REOPEN_LAST_FILES)) {
			return urls;
		}
		String raw = config.getStringValue(TGConfigKeys.LAST_OPENED_FILES);
		if (raw == null || raw.trim().isEmpty()) {
			return urls;
		}
		String[] parts = raw.split("\\|");
		for (String part : parts) {
			if (part == null || part.trim().isEmpty()) {
				continue;
			}
			try {
				URI uri = new URI(part.trim());
				if ("file".equalsIgnoreCase(uri.getScheme())) {
					File file = new File(uri);
					if (file.isFile() && file.canRead()) {
						urls.add(uri.toURL());
					}
				}
			} catch (Throwable ignored) {
			}
		}
		return urls;
	}

	public boolean restoreLastOpenedFiles() {
		List<URL> urls = this.getLastOpenedFileUrls();
		if (urls.isEmpty()) {
			return false;
		}
		for (URL fileUrl : urls) {
			TGActionProcessor processor = new TGActionProcessor(this.context, TGReadURLAction.NAME);
			processor.setAttribute(TGReadURLAction.ATTRIBUTE_URL, fileUrl);
			processor.process();
		}
		return true;
	}

	public List<File> findPendingDrafts() {
		List<File> drafts = new ArrayList<File>();
		File dir = this.getAutoSaveDirectory();
		if (!dir.isDirectory()) {
			return drafts;
		}
		File[] files = dir.listFiles(new FilenameFilter() {
			@Override
			public boolean accept(File d, String name) {
				return name.startsWith(DRAFT_PREFIX) && name.endsWith(DRAFT_SUFFIX);
			}
		});
		if (files != null && files.length > 0) {
			Arrays.sort(files);
			for (File f : files) {
				if (f.isFile() && f.length() > 0) {
					drafts.add(f);
				}
			}
		}
		return drafts;
	}

	public void clearDrafts() {
		File dir = this.getAutoSaveDirectory();
		if (!dir.isDirectory()) {
			return;
		}
		File[] files = dir.listFiles();
		if (files != null) {
			for (File f : files) {
				if (f.isFile() && (f.getName().startsWith(DRAFT_PREFIX) || f.getName().endsWith(".tmp"))) {
					f.delete();
				}
			}
		}
	}

	public void promptRecoverPendingDraftsIfAny() {
		final List<File> drafts = this.findPendingDrafts();
		if (drafts.isEmpty()) {
			return;
		}
		TGSynchronizer.getInstance(this.context).executeLater(new Runnable() {
			@Override
			public void run() {
				if (TuxGuitar.getInstance().isDisposed()) {
					return;
				}
				String message = TuxGuitar.getProperty("haoke.recovery.prompt", new String[] { String.valueOf(drafts.size()) });
				TGActionProcessor confirm = new TGActionProcessor(context, TGOpenViewAction.NAME);
				confirm.setAttribute(TGOpenViewAction.ATTRIBUTE_CONTROLLER, new TGConfirmDialogController());
				confirm.setAttribute(TGConfirmDialog.ATTRIBUTE_MESSAGE, message);
				confirm.setAttribute(TGConfirmDialog.ATTRIBUTE_STYLE, Integer.valueOf(TGConfirmDialog.BUTTON_YES | TGConfirmDialog.BUTTON_NO));
				confirm.setAttribute(TGConfirmDialog.ATTRIBUTE_DEFAULT_BUTTON, Integer.valueOf(TGConfirmDialog.BUTTON_YES));
				confirm.setAttribute(TGConfirmDialog.ATTRIBUTE_RUNNABLE_YES, new Runnable() {
					@Override
					public void run() {
						recoverDraftFiles(drafts);
						clearDrafts();
					}
				});
				confirm.setAttribute(TGConfirmDialog.ATTRIBUTE_RUNNABLE_NO, new Runnable() {
					@Override
					public void run() {
						clearDrafts();
					}
				});
				confirm.process();
			}
		});
	}

	private void recoverDraftFiles(List<File> drafts) {
		TGFileFormatManager formatManager = TGFileFormatManager.getInstance(this.context);
		TGSongManager songManager = TGDocumentManager.getInstance(this.context).getSongManager();
		TGActionManager actionManager = TGActionManager.getInstance(this.context);

		for (File draft : drafts) {
			FileInputStream fis = null;
			try {
				fis = new FileInputStream(draft);
				TGSongReaderHandle handle = new TGSongReaderHandle();
				handle.setFactory(songManager.getFactory());
				handle.setFormat(TGStream.TG_FORMAT);
				handle.setInputStream(fis);
				handle.setContext(new TGSongStreamContext());
				formatManager.read(handle);
				TGSong recovered = handle.getSong();
				if (recovered != null) {
					songManager.updatePreciseStart(recovered);
					app.tuxguitar.action.TGActionContext loadCtx = actionManager.createActionContext();
					loadCtx.setAttribute(TGDocumentContextAttributes.ATTRIBUTE_SONG, recovered);
					actionManager.execute(TGLoadSongAction.NAME, loadCtx);

					TGDocument doc = TGDocumentListManager.getInstance(this.context).findDocument(recovered);
					if (doc != null) {
						doc.setUri(null);
						doc.setUnsaved(true);
						doc.setUnwanted(false);
					}
				}
			} catch (Throwable t) {
				t.printStackTrace();
			} finally {
				if (fis != null) {
					try {
						fis.close();
					} catch (Throwable ignored) {
					}
				}
			}
		}
		TuxGuitar.getInstance().updateCache(true);
	}

	public void performAutoSaveSnapshot() {
		try {
			if (TuxGuitar.getInstance().isDisposed() || !TuxGuitar.getInstance().isInitialized()) {
				return;
			}
			if (MidiPlayer.getInstance(this.context).isRunning()) {
				return;
			}
			TGEditorManager editor = TGEditorManager.getInstance(this.context);
			if (!editor.tryLock()) {
				return;
			}
			List<TGSong> unsavedSnapshots = new ArrayList<TGSong>();
			try {
				TGSongManager songManager = TGDocumentManager.getInstance(this.context).getSongManager();
				List<TGDocument> docs = new ArrayList<TGDocument>(TGDocumentListManager.getInstance(this.context).getDocuments());
				for (TGDocument doc : docs) {
					if (doc != null && doc.isUnsaved() && doc.getSong() != null) {
						unsavedSnapshots.add(doc.getSong().clone(songManager.getFactory()));
					}
				}
			} finally {
				editor.unlock();
			}

			if (unsavedSnapshots.isEmpty()) {
				this.clearDrafts();
				return;
			}

			File dir = this.getAutoSaveDirectory();
			if (!dir.exists() && !dir.mkdirs()) {
				return;
			}

			TGFileFormatManager formatManager = TGFileFormatManager.getInstance(this.context);
			TGSongManager songManager = TGDocumentManager.getInstance(this.context).getSongManager();

			int index = 0;
			for (TGSong snapshot : unsavedSnapshots) {
				ByteArrayOutputStream buffer = new ByteArrayOutputStream(8192);
				TGSongWriterHandle handle = new TGSongWriterHandle();
				handle.setFactory(songManager.getFactory());
				handle.setSong(snapshot);
				handle.setFormat(TGStream.TG_FORMAT);
				handle.setOutputStream(buffer);
				handle.setContext(new TGSongStreamContext());
				formatManager.write(handle);

				File target = new File(dir, DRAFT_PREFIX + index + DRAFT_SUFFIX);
				writeAtomic(target, buffer.toByteArray());
				index++;
			}

			// Remove stale higher-index drafts if unsaved count decreased
			File[] existing = dir.listFiles();
			if (existing != null) {
				for (File f : existing) {
					String name = f.getName();
					if (name.startsWith(DRAFT_PREFIX) && name.endsWith(DRAFT_SUFFIX)) {
						try {
							int num = Integer.parseInt(name.substring(DRAFT_PREFIX.length(), name.length() - DRAFT_SUFFIX.length()));
							if (num >= index) {
								f.delete();
							}
						} catch (NumberFormatException ignored) {
						}
					}
				}
			}
		} catch (Throwable t) {
			// Auto-save must never interrupt user workflow
			t.printStackTrace();
		}
	}

	private static void writeAtomic(File target, byte[] bytes) throws Exception {
		File tmp = File.createTempFile("autosave-", ".tmp", target.getParentFile());
		try {
			FileOutputStream fos = new FileOutputStream(tmp);
			try {
				fos.write(bytes);
				fos.flush();
				fos.getFD().sync();
			} finally {
				fos.close();
			}
			try {
				Files.move(tmp.toPath(), target.toPath(), StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
			} catch (Throwable atomicUnsupported) {
				Files.move(tmp.toPath(), target.toPath(), StandardCopyOption.REPLACE_EXISTING);
			}
		} finally {
			if (tmp.exists()) {
				tmp.delete();
			}
		}
	}

	public static TGAutoRecoveryManager getInstance(TGContext context) {
		return TGSingletonUtil.getInstance(context, TGAutoRecoveryManager.class.getName(),
				new TGSingletonFactory<TGAutoRecoveryManager>() {
					public TGAutoRecoveryManager createInstance(TGContext context) {
						return new TGAutoRecoveryManager(context);
					}
				});
	}
}
