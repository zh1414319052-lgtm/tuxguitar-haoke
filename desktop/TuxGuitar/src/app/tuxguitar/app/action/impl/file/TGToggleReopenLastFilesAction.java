package app.tuxguitar.app.action.impl.file;

import app.tuxguitar.action.TGActionContext;
import app.tuxguitar.app.system.config.TGConfigKeys;
import app.tuxguitar.app.system.config.TGConfigManager;
import app.tuxguitar.editor.action.TGActionBase;
import app.tuxguitar.util.TGContext;

public class TGToggleReopenLastFilesAction extends TGActionBase {

	public static final String NAME = "action.file.toggle-reopen-last-files";

	public TGToggleReopenLastFilesAction(TGContext context) {
		super(context, NAME);
	}

	protected void processAction(TGActionContext context) {
		TGConfigManager config = TGConfigManager.getInstance(getContext());
		boolean next = !config.getBooleanValue(TGConfigKeys.REOPEN_LAST_FILES);
		config.setValue(TGConfigKeys.REOPEN_LAST_FILES, next);
		config.save();
	}
}
