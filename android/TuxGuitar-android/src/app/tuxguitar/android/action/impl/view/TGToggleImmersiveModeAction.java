package app.tuxguitar.android.action.impl.view;

import app.tuxguitar.action.TGActionContext;
import app.tuxguitar.android.action.TGActionBase;
import app.tuxguitar.android.view.tablature.TGImmersiveModeController;
import app.tuxguitar.util.TGContext;

public class TGToggleImmersiveModeAction extends TGActionBase {

	public static final String NAME = "action.view.toggle-immersive-mode";

	public TGToggleImmersiveModeAction(TGContext context) {
		super(context, NAME);
	}

	protected void processAction(TGActionContext context) {
		TGImmersiveModeController.getInstance(getContext()).toggle();
	}
}
