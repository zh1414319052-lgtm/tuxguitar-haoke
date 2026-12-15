package app.tuxguitar.app.action.impl.track;

import app.tuxguitar.action.TGActionContext;
import app.tuxguitar.document.TGDocumentContextAttributes;
import app.tuxguitar.editor.action.TGActionBase;
import app.tuxguitar.song.managers.TGSongManager;
import app.tuxguitar.song.models.TGSong;
import app.tuxguitar.song.models.TGTrack;
import app.tuxguitar.util.TGContext;

public class TGApplyCapoAction extends TGActionBase {

	public static final String NAME = "action.track.apply-capo";
	public static final String ATTRIBUTE_CAPO = "capo";
	public static final String ATTRIBUTE_KEEP_CONCERT_PITCH = "keepConcertPitch";
	public static final String ATTRIBUTE_APPLY_TO_CHORDS = "applyToChords";

	public TGApplyCapoAction(TGContext context) {
		super(context, NAME);
	}

	protected void processAction(TGActionContext context) {
		TGSongManager songManager = context.getAttribute(TGDocumentContextAttributes.ATTRIBUTE_SONG_MANAGER);
		TGSong song = context.getAttribute(TGDocumentContextAttributes.ATTRIBUTE_SONG);
		TGTrack track = context.getAttribute(TGDocumentContextAttributes.ATTRIBUTE_TRACK);
		Integer capoObj = context.getAttribute(ATTRIBUTE_CAPO);
		if (songManager == null || song == null || track == null || capoObj == null) {
			return;
		}
		int newCapo = Math.max(0, Math.min(12, capoObj.intValue()));
		int oldCapo = track.getOffset();
		int deltaCapo = newCapo - oldCapo;

		boolean keepConcertPitch = Boolean.TRUE.equals(context.getAttribute(ATTRIBUTE_KEEP_CONCERT_PITCH));
		boolean applyToChords = Boolean.TRUE.equals(context.getAttribute(ATTRIBUTE_APPLY_TO_CHORDS));

		songManager.getTrackManager().changeInfo(track, track.getName(), track.getColor(), newCapo);

		if (keepConcertPitch && deltaCapo != 0 && !songManager.isPercussionChannel(song, track.getChannelId())) {
			// Raising capo by +deltaCapo raises sounding pitch by +deltaCapo semitones,
			// so shift written frets by -deltaCapo to preserve sounding pitch with simpler chord shapes.
			songManager.getTrackManager().transposeNotes(track, -deltaCapo, true, applyToChords, -1);
		}
	}
}
