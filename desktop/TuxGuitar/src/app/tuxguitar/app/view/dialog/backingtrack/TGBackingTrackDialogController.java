package app.tuxguitar.app.view.dialog.backingtrack;

import app.tuxguitar.app.view.controller.TGViewContext;
import app.tuxguitar.app.view.controller.TGOpenViewController;

public class TGBackingTrackDialogController implements TGOpenViewController {

	public void openView(TGViewContext context) {
		new TGBackingTrackDialog().show(context);
	}
}
