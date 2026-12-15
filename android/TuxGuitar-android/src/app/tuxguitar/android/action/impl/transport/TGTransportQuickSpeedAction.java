package app.tuxguitar.android.action.impl.transport;

import app.tuxguitar.action.TGActionContext;
import app.tuxguitar.android.action.TGActionBase;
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
