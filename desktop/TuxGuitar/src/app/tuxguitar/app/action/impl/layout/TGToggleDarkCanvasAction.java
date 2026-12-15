package app.tuxguitar.app.action.impl.layout;

import app.tuxguitar.action.TGActionContext;
import app.tuxguitar.action.TGActionManager;
import app.tuxguitar.app.action.impl.settings.TGReloadStylesAction;
import app.tuxguitar.app.system.config.TGConfigKeys;
import app.tuxguitar.app.system.config.TGConfigManager;
import app.tuxguitar.editor.action.TGActionBase;
import app.tuxguitar.util.TGContext;

public class TGToggleDarkCanvasAction extends TGActionBase {

	public static final String NAME = "action.view.toggle-dark-canvas";

	public TGToggleDarkCanvasAction(TGContext context) {
		super(context, NAME);
	}

	protected void processAction(TGActionContext context) {
		TGConfigManager config = TGConfigManager.getInstance(getContext());
		boolean next = !config.getBooleanValue(TGConfigKeys.STYLE_DARK_CANVAS);
		config.setValue(TGConfigKeys.STYLE_DARK_CANVAS, next);
		config.save();
		TGActionManager.getInstance(getContext()).execute(TGReloadStylesAction.NAME, context);
	}
}
