package app.tuxguitar.app.action.impl.track;

import app.tuxguitar.action.TGActionContext;
import app.tuxguitar.action.TGActionManager;
import app.tuxguitar.app.action.impl.view.TGOpenViewAction;
import app.tuxguitar.app.view.dialog.capo.TGCapoDialogController;
import app.tuxguitar.editor.action.TGActionBase;
import app.tuxguitar.util.TGContext;

public class TGOpenCapoDialogAction extends TGActionBase {

	public static final String NAME = "action.gui.open-capo-dialog";

	public TGOpenCapoDialogAction(TGContext context) {
		super(context, NAME);
	}

	protected void processAction(TGActionContext context) {
		context.setAttribute(TGOpenViewAction.ATTRIBUTE_CONTROLLER, new TGCapoDialogController());
		TGActionManager.getInstance(getContext()).execute(TGOpenViewAction.NAME, context);
	}
}
