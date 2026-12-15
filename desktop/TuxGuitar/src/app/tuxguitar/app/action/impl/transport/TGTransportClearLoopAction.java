package app.tuxguitar.app.action.impl.transport;

import app.tuxguitar.action.TGActionContext;
import app.tuxguitar.app.document.TGDocument;
import app.tuxguitar.app.document.TGDocumentListManager;
import app.tuxguitar.editor.action.TGActionBase;
import app.tuxguitar.player.base.MidiPlayer;
import app.tuxguitar.player.base.MidiPlayerMode;
import app.tuxguitar.util.TGContext;

public class TGTransportClearLoopAction extends TGActionBase {

	public static final String NAME = "action.transport.clear-loop";

	public TGTransportClearLoopAction(TGContext context) {
		super(context, NAME);
	}

	protected void processAction(TGActionContext context) {
		MidiPlayer midiPlayer = MidiPlayer.getInstance(getContext());
		MidiPlayerMode pm = midiPlayer.getMode();
		pm.setLoopSHeader(-1);
		pm.setLoopEHeader(-1);
		pm.setLoop(false);

		TGDocument document = TGDocumentListManager.getInstance(getContext()).findCurrentDocument();
		if (document != null && document.getMidiPlayerMode() != null) {
			document.getMidiPlayerMode().setLoopSHeader(-1);
			document.getMidiPlayerMode().setLoopEHeader(-1);
			document.getMidiPlayerMode().setLoop(false);
		}
		midiPlayer.updateLoop(true);
	}
}
