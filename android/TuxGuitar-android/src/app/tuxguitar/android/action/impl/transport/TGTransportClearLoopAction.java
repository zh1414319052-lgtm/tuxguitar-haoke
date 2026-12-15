package app.tuxguitar.android.action.impl.transport;

import app.tuxguitar.action.TGActionContext;
import app.tuxguitar.android.action.TGActionBase;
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
		midiPlayer.updateLoop(true);
	}
}
