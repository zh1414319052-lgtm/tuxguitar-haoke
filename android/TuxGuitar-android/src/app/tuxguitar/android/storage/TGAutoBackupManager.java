package app.tuxguitar.android.storage;

import android.app.AlertDialog;
import android.content.Context;
import android.content.DialogInterface;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;

import app.tuxguitar.action.TGActionContext;
import app.tuxguitar.action.TGActionManager;
import app.tuxguitar.android.R;
import app.tuxguitar.android.activity.TGActivity;
import app.tuxguitar.document.TGDocumentContextAttributes;
import app.tuxguitar.document.TGDocumentManager;
import app.tuxguitar.editor.TGEditorManager;
import app.tuxguitar.editor.action.file.TGLoadSongAction;
import app.tuxguitar.editor.undo.TGUndoableManager;
import app.tuxguitar.io.base.TGFileFormatManager;
import app.tuxguitar.io.base.TGSongReaderHandle;
import app.tuxguitar.io.base.TGSongStreamContext;
import app.tuxguitar.io.base.TGSongWriterHandle;
import app.tuxguitar.io.tg.TGStream;
import app.tuxguitar.song.managers.TGSongManager;
import app.tuxguitar.song.models.TGSong;
import app.tuxguitar.util.TGContext;

public final class TGAutoBackupManager {

	private static final String DIR_NAME = "haoke-autosave";
	private static final String DRAFT_FILE = "draft.tg";
	private static final String TMP_FILE = "draft.tg.tmp";

	private TGAutoBackupManager() {
	}

	private static File getDraftDir(Context appContext) {
		return new File(appContext.getApplicationContext().getFilesDir(), DIR_NAME);
	}

	private static File getDraftFile(Context appContext) {
		return new File(getDraftDir(appContext), DRAFT_FILE);
	}

	public static boolean hasPendingDraft(Context context) {
		if (context == null) {
			return false;
		}
		File draft = getDraftFile(context);
		return draft.isFile() && draft.length() > 0;
	}

	public static void clearDraft(Context context) {
		if (context == null) {
			return;
		}
		File dir = getDraftDir(context);
		File draft = new File(dir, DRAFT_FILE);
		File tmp = new File(dir, TMP_FILE);
		if (draft.exists()) {
			draft.delete();
		}
		if (tmp.exists()) {
			tmp.delete();
		}
	}

	public static void backupIfModifiedAsync(final TGActivity activity) {
		if (activity == null || activity.isDestroyed()) {
			return;
		}
		final TGContext tgContext = activity.findContext();
		if (!TGUndoableManager.getInstance(tgContext).canUndo()) {
			return;
		}
		final Context appContext = activity.getApplicationContext();
		new Thread(new Runnable() {
			@Override
			public void run() {
				saveDraftSnapshot(appContext, tgContext);
			}
		}, "TG-Android-AutoBackup").start();
	}

	private static void saveDraftSnapshot(Context appContext, TGContext tgContext) {
		TGEditorManager editor = TGEditorManager.getInstance(tgContext);
		if (!editor.tryLock()) {
			return;
		}
		TGSong snapshot = null;
		TGSongManager songManager;
		try {
			songManager = TGDocumentManager.getInstance(tgContext).getSongManager();
			TGSong current = TGDocumentManager.getInstance(tgContext).getSong();
			if (current != null) {
				snapshot = current.clone(songManager.getFactory());
			}
		} finally {
			editor.unlock();
		}
		if (snapshot == null) {
			return;
		}
		try {
			ByteArrayOutputStream buffer = new ByteArrayOutputStream(8192);
			TGSongWriterHandle handle = new TGSongWriterHandle();
			handle.setFactory(songManager.getFactory());
			handle.setSong(snapshot);
			handle.setFormat(TGStream.TG_FORMAT);
			handle.setOutputStream(buffer);
			handle.setContext(new TGSongStreamContext());
			TGFileFormatManager.getInstance(tgContext).write(handle);

			File dir = getDraftDir(appContext);
			if (!dir.exists() && !dir.mkdirs()) {
				return;
			}
			File tmp = new File(dir, TMP_FILE);
			File target = new File(dir, DRAFT_FILE);
			FileOutputStream fos = new FileOutputStream(tmp);
			try {
				fos.write(buffer.toByteArray());
				fos.flush();
				fos.getFD().sync();
			} finally {
				fos.close();
			}
			if (target.exists()) {
				target.delete();
			}
			if (!tmp.renameTo(target)) {
				tmp.delete();
			}
		} catch (Throwable t) {
			t.printStackTrace();
		}
	}

	public static void promptRecoverDraftIfAny(final TGActivity activity) {
		if (activity == null || activity.isFinishing() || !hasPendingDraft(activity)) {
			return;
		}
		activity.runOnUiThread(new Runnable() {
			@Override
			public void run() {
				if (activity.isFinishing() || activity.isDestroyed() || !hasPendingDraft(activity)) {
					return;
				}
				AlertDialog.Builder builder = new AlertDialog.Builder(activity);
				builder.setTitle(R.string.haoke_recovery_title);
				builder.setMessage(R.string.haoke_recovery_message);
				builder.setCancelable(false);
				builder.setPositiveButton(R.string.haoke_recovery_restore, new DialogInterface.OnClickListener() {
					@Override
					public void onClick(DialogInterface dialog, int which) {
						restoreDraftAsync(activity);
					}
				});
				builder.setNegativeButton(R.string.haoke_recovery_discard, new DialogInterface.OnClickListener() {
					@Override
					public void onClick(DialogInterface dialog, int which) {
						clearDraft(activity);
					}
				});
				builder.show();
			}
		});
	}

	private static void restoreDraftAsync(final TGActivity activity) {
		final Context appContext = activity.getApplicationContext();
		final TGContext tgContext = activity.findContext();
		new Thread(new Runnable() {
			@Override
			public void run() {
				File draft = getDraftFile(appContext);
				if (!draft.isFile()) {
					return;
				}
				FileInputStream fis = null;
				try {
					fis = new FileInputStream(draft);
					TGSongManager songManager = TGDocumentManager.getInstance(tgContext).getSongManager();
					TGSongReaderHandle handle = new TGSongReaderHandle();
					handle.setFactory(songManager.getFactory());
					handle.setFormat(TGStream.TG_FORMAT);
					handle.setInputStream(fis);
					handle.setContext(new TGSongStreamContext());
					TGFileFormatManager.getInstance(tgContext).read(handle);
					TGSong song = handle.getSong();
					if (song != null) {
						songManager.updatePreciseStart(song);
						TGActionManager actionManager = TGActionManager.getInstance(tgContext);
						TGActionContext loadCtx = actionManager.createActionContext();
						loadCtx.setAttribute(TGDocumentContextAttributes.ATTRIBUTE_SONG, song);
						actionManager.execute(TGLoadSongAction.NAME, loadCtx);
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
					clearDraft(appContext);
				}
			}
		}, "TG-Android-RestoreDraft").start();
	}
}
