package app.tuxguitar.app.action.impl.help;

import app.tuxguitar.action.TGActionContext;
import app.tuxguitar.app.util.TGHaokeDesktopUpdateManager;
import app.tuxguitar.app.view.main.TGWindow;
import app.tuxguitar.editor.action.TGActionBase;
import app.tuxguitar.util.TGContext;

public class TGCheckHaokeUpdatesAction extends TGActionBase {

	public static final String NAME = "action.help.check-haoke-updates";

	public TGCheckHaokeUpdatesAction(TGContext context) {
		super(context, NAME);
	}

	@Override
	protected void processAction(TGActionContext context) {
		TGHaokeDesktopUpdateManager.checkManually(getContext(), TGWindow.getInstance(getContext()).getWindow());
	}
}
