package app.tuxguitar.app.view.dialog.capo;

import app.tuxguitar.app.view.controller.TGOpenViewController;
import app.tuxguitar.app.view.controller.TGViewContext;

public class TGCapoDialogController implements TGOpenViewController {

	public void openView(TGViewContext context) {
		new TGCapoDialog().show(context);
	}
}
