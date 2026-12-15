package app.tuxguitar.android.action.impl.layout;

import app.tuxguitar.action.TGActionContext;
import app.tuxguitar.android.action.TGActionBase;
import app.tuxguitar.android.activity.TGActivity;
import app.tuxguitar.android.activity.TGActivityController;
import app.tuxguitar.android.util.TGHaokePreferences;
import app.tuxguitar.android.view.tablature.TGSongViewController;
import app.tuxguitar.util.TGContext;

public class TGToggleDarkCanvasAction extends TGActionBase {

	public static final String NAME = "action.view.toggle-dark-canvas";

	public TGToggleDarkCanvasAction(TGContext context) {
		super(context, NAME);
	}

	protected void processAction(TGActionContext context) {
		TGSongViewController controller = TGSongViewController.getInstance(getContext());
		boolean next = !controller.isDarkCanvas();
		TGActivity activity = TGActivityController.getInstance(getContext()).getActivity();
		if (activity != null) {
			TGHaokePreferences.setDarkCanvas(activity, next);
		}
		controller.applyDarkCanvas(next, true);
	}
}
