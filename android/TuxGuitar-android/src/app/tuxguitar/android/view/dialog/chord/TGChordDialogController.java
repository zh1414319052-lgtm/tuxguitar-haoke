package app.tuxguitar.android.view.dialog.chord;

import app.tuxguitar.android.view.dialog.fragment.TGModalFragmentController;

public class TGChordDialogController extends TGModalFragmentController<TGChordDialog> {

	@Override
	public TGChordDialog createNewInstance() {
		return new TGChordDialog();
	}
}
