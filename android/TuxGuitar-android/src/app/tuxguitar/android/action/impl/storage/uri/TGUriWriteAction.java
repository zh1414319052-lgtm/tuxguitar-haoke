package app.tuxguitar.android.action.impl.storage.uri;

import android.app.Activity;
import android.content.ContentResolver;
import android.net.Uri;

import app.tuxguitar.action.TGActionContext;
import app.tuxguitar.action.TGActionException;
import app.tuxguitar.action.TGActionManager;
import app.tuxguitar.android.action.TGActionBase;
import app.tuxguitar.android.activity.TGActivity;
import app.tuxguitar.android.storage.TGAutoBackupManager;
import app.tuxguitar.editor.action.file.TGWriteSongAction;
import app.tuxguitar.util.TGContext;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.OutputStream;

public class TGUriWriteAction extends TGActionBase {

	public static final String NAME = "action.storage.uri.write-uri";

	public static final String ATTRIBUTE_ACTIVITY = TGActivity.class.getName();
	public static final String ATTRIBUTE_URI = Uri.class.getName();

	public TGUriWriteAction(TGContext context) {
		super(context, NAME);
	}

	protected void processAction(final TGActionContext context) {
		try {
			Uri uri = context.getAttribute(ATTRIBUTE_URI);
			Activity activity = context.getAttribute(ATTRIBUTE_ACTIVITY);
			if (uri == null || activity == null) {
				throw new IOException("Missing target URI or Activity when saving score");
			}

			// Serialize completely into memory first so a serialization failure never truncates the user's file.
			ByteArrayOutputStream buffer = new ByteArrayOutputStream(32768);
			context.setAttribute(TGWriteSongAction.ATTRIBUTE_OUTPUT_STREAM, buffer);
			TGActionManager.getInstance(getContext()).execute(TGWriteSongAction.NAME, context);
			byte[] data = buffer.toByteArray();

			// Use "wt" (write + truncate) on Android 10+ SAF providers to avoid stale trailing bytes
			// corrupting shorter ZIP-based .tg files, with safe fallback to "w".
			ContentResolver resolver = activity.getContentResolver();
			OutputStream outputStream = openTruncatingOutputStream(resolver, uri);
			if (outputStream == null) {
				throw new IOException("ContentResolver returned null OutputStream for URI: " + uri);
			}
			try (OutputStream out = outputStream) {
				out.write(data);
				out.flush();
			}
			TGAutoBackupManager.clearDraft(activity);
		} catch (TGActionException e) {
			throw e;
		} catch (Throwable throwable) {
			throw new TGActionException(throwable);
		}
	}

	private static OutputStream openTruncatingOutputStream(ContentResolver resolver, Uri uri) throws IOException {
		try {
			OutputStream stream = resolver.openOutputStream(uri, "wt");
			if (stream != null) {
				return stream;
			}
		} catch (IllegalArgumentException | UnsupportedOperationException ignored) {
			// Some legacy document providers only accept "w".
		}
		return resolver.openOutputStream(uri, "w");
	}
}
