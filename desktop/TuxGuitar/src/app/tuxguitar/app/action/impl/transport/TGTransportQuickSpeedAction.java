package app.tuxguitar.app.action.impl.transport;

import app.tuxguitar.action.TGActionContext;
import app.tuxguitar.app.document.TGDocument;
import app.tuxguitar.app.document.TGDocumentListManager;
import app.tuxguitar.editor.action.TGActionBase;
import app.tuxguitar.player.base.MidiPlayer;
import app.tuxguitar.player.base.MidiPlayerException;
import app.tuxguitar.player.base.MidiPlayerMode;
import app.tuxguitar.util.TGContext;

public class TGTransportQuickSpeedAction extends TGActionBase {

	public static final String NAME = "action.transport.quick-speed";
	public static final String ATTRIBUTE_PERCENT = "speedPercent";

	public TGTransportQuickSpeedAction(TGContext context) {
		super(context, NAME);
	}

	protected void processAction(TGActionContext context) {
		Integer percentObj = context.getAttribute(ATTRIBUTE_PERCENT);
		if (percentObj == null) {
			return;
		}
		int percent = Math.max(25, Math.min(200, percentObj.intValue()));
		MidiPlayer midiPlayer = MidiPlayer.getInstance(getContext());
		boolean wasRunning = midiPlayer.isRunning();
		long currentTick = midiPlayer.getTickPosition();

		MidiPlayerMode pm = midiPlayer.getMode();
		pm.setType(MidiPlayerMode.TYPE_SIMPLE);
		pm.setSimplePercent(percent);
		pm.reset();

		TGDocument document = TGDocumentListManager.getInstance(getContext()).findCurrentDocument();
		if (document != null && document.getMidiPlayerMode() != null) {
			document.getMidiPlayerMode().setType(MidiPlayerMode.TYPE_SIMPLE);
			document.getMidiPlayerMode().setSimplePercent(percent);
			document.getMidiPlayerMode().reset();
		}

		if (wasRunning) {
			try {
				midiPlayer.stop(true);
				midiPlayer.setTickPosition(currentTick);
				midiPlayer.play();
			} catch (MidiPlayerException e) {
				e.printStackTrace();
			}
		}
	}
}
