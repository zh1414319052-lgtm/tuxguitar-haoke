package app.tuxguitar.app.action.impl.file;

import app.tuxguitar.action.TGActionContext;
import app.tuxguitar.action.TGActionManager;
import app.tuxguitar.app.action.impl.view.TGOpenViewAction;
import app.tuxguitar.app.view.dialog.backingtrack.TGBackingTrackDialogController;
import app.tuxguitar.editor.action.TGActionBase;
import app.tuxguitar.util.TGContext;

public class TGOpenBackingTrackDialogAction extends TGActionBase {

	public static final String NAME = "action.file.export-backing-track";

	public TGOpenBackingTrackDialogAction(TGContext context) {
		super(context, NAME);
	}

	protected void processAction(TGActionContext context) {
		context.setAttribute(TGOpenViewAction.ATTRIBUTE_CONTROLLER, new TGBackingTrackDialogController());
		TGActionManager.getInstance(getContext()).execute(TGOpenViewAction.NAME, context);
	}
}
