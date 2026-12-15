package app.tuxguitar.app.action.impl.file;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;

import app.tuxguitar.action.TGActionContext;
import app.tuxguitar.action.TGActionException;
import app.tuxguitar.action.TGActionManager;
import app.tuxguitar.editor.action.TGActionBase;
import app.tuxguitar.editor.action.file.TGWriteSongAction;
import app.tuxguitar.io.base.TGFileFormat;
import app.tuxguitar.io.base.TGFileFormatManager;
import app.tuxguitar.io.base.TGFileFormatUtils;
import app.tuxguitar.util.TGContext;

public class TGWriteFileAction extends TGActionBase {

	public static final String NAME = "action.file.write";

	public static final String ATTRIBUTE_FILE_NAME = "fileName";
	public static final String ATTRIBUTE_NATIVE_FILE_FORMAT = "nativeFileFormat";

	public TGWriteFileAction(TGContext context) {
		super(context, NAME);
	}

	protected void processAction(TGActionContext context){
		Path tempPath = null;
		try {
			String fileName = context.getAttribute(ATTRIBUTE_FILE_NAME);
			File targetFile = new File(fileName).getAbsoluteFile();
			File parentDir = targetFile.getParentFile();
			if (parentDir != null && !parentDir.exists()) {
				parentDir.mkdirs();
			}

			String formatCode = TGFileFormatUtils.getFileFormatCode(fileName);
			context.setAttribute(TGWriteSongAction.ATTRIBUTE_FORMAT_CODE, formatCode);
			boolean isNativeFormat;
			TGFileFormat fileFormat = context.getAttribute(TGWriteSongAction.ATTRIBUTE_FORMAT);
			if (fileFormat != null) {
				isNativeFormat = TGFileFormatManager.getInstance(getContext()).isNativeFileFormat(fileFormat);
			} else {
				isNativeFormat = TGFileFormatManager.getInstance(getContext()).isNativeFileFormat(formatCode);
			}
			context.setAttribute(ATTRIBUTE_NATIVE_FILE_FORMAT, isNativeFormat);

			// Write to a sibling temporary file first, fsync, then atomically replace targetFile.
			// Prevents truncating or corrupting existing scores if serialization fails or the app is killed mid-write.
			Path targetPath = targetFile.toPath();
			Path dirPath = parentDir != null ? parentDir.toPath() : targetPath.getParent();
			tempPath = Files.createTempFile(dirPath, ".tuxguitar-save-", ".tmp");

			try (FileOutputStream fos = new FileOutputStream(tempPath.toFile())) {
				context.setAttribute(TGWriteSongAction.ATTRIBUTE_OUTPUT_STREAM, fos);
				TGActionManager tgActionManager = TGActionManager.getInstance(getContext());
				tgActionManager.execute(TGWriteSongAction.NAME, context);
				fos.flush();
				try {
					fos.getFD().sync();
				} catch (IOException ignored) {
					// Some virtual/network filesystems do not support sync; stream is still flushed and closed.
				}
			}

			try {
				Files.move(tempPath, targetPath, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
			} catch (AtomicMoveNotSupportedException e) {
				Files.move(tempPath, targetPath, StandardCopyOption.REPLACE_EXISTING);
			}
			tempPath = null;
		} catch (TGActionException e) {
			throw e;
		} catch (Throwable e) {
			throw new TGActionException(e);
		} finally {
			if (tempPath != null) {
				try {
					Files.deleteIfExists(tempPath);
				} catch (IOException ignored) {
					// Best-effort cleanup of failed temp file.
				}
			}
		}
	}
}
