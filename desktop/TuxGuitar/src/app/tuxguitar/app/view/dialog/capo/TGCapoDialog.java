package app.tuxguitar.app.view.dialog.capo;

import app.tuxguitar.app.TuxGuitar;
import app.tuxguitar.app.action.impl.track.TGApplyCapoAction;
import app.tuxguitar.app.ui.TGApplication;
import app.tuxguitar.app.view.component.tab.TablatureEditor;
import app.tuxguitar.app.view.controller.TGViewContext;
import app.tuxguitar.app.view.util.TGDialogUtil;
import app.tuxguitar.document.TGDocumentContextAttributes;
import app.tuxguitar.document.TGDocumentManager;
import app.tuxguitar.editor.action.TGActionProcessor;
import app.tuxguitar.song.models.TGSong;
import app.tuxguitar.song.models.TGTrack;
import app.tuxguitar.ui.UIFactory;
import app.tuxguitar.ui.event.UISelectionEvent;
import app.tuxguitar.ui.event.UISelectionListener;
import app.tuxguitar.ui.layout.UITableLayout;
import app.tuxguitar.ui.widget.UIButton;
import app.tuxguitar.ui.widget.UICheckBox;
import app.tuxguitar.ui.widget.UIDropDownSelect;
import app.tuxguitar.ui.widget.UILabel;
import app.tuxguitar.ui.widget.UILegendPanel;
import app.tuxguitar.ui.widget.UIPanel;
import app.tuxguitar.ui.widget.UISelectItem;
import app.tuxguitar.ui.widget.UIWindow;
import app.tuxguitar.ui.widget.UIWrapLabel;
import app.tuxguitar.util.TGContext;

public class TGCapoDialog {

	private static final int MAX_CAPO = 12;

	public void show(final TGViewContext viewContext) {
		final TGContext tgContext = viewContext.getContext();
		final UIFactory uiFactory = TGApplication.getInstance(tgContext).getFactory();
		final UIWindow uiParent = viewContext.getAttribute(TGViewContext.ATTRIBUTE_PARENT);

		final TGSong song = TGDocumentManager.getInstance(tgContext).getSong();
		final TGTrack track = TablatureEditor.getInstance(tgContext).getTablature().getCaret().getTrack();
		if (song == null || track == null) {
			return;
		}
		final boolean percussion = TGDocumentManager.getInstance(tgContext).getSongManager().isPercussionChannel(song, track.getChannelId());

		final UITableLayout dialogLayout = new UITableLayout();
		final UIWindow dialog = uiFactory.createWindow(uiParent, true, false);
		dialog.setLayout(dialogLayout);
		dialog.setText(TuxGuitar.getProperty("haoke.capo.title"));

		UITableLayout groupLayout = new UITableLayout();
		UILegendPanel group = uiFactory.createLegendPanel(dialog);
		group.setLayout(groupLayout);
		group.setText(track.getName());
		dialogLayout.set(group, 1, 1, UITableLayout.ALIGN_FILL, UITableLayout.ALIGN_FILL, true, true);

		UILabel capoLabel = uiFactory.createLabel(group);
		capoLabel.setText(TuxGuitar.getProperty("haoke.capo.fret") + ":");
		groupLayout.set(capoLabel, 1, 1, UITableLayout.ALIGN_LEFT, UITableLayout.ALIGN_CENTER, false, false);

		final UIDropDownSelect<Integer> capoCombo = uiFactory.createDropDownSelect(group);
		for (int i = 0; i <= MAX_CAPO; i++) {
			String text = (i == 0)
					? TuxGuitar.getProperty("haoke.capo.none")
					: TuxGuitar.getProperty("haoke.capo.fret-item", new String[] { String.valueOf(i) });
			capoCombo.addItem(new UISelectItem<Integer>(text, Integer.valueOf(i)));
		}
		int currentCapo = Math.max(0, Math.min(MAX_CAPO, track.getOffset()));
		capoCombo.setSelectedValue(Integer.valueOf(currentCapo));
		groupLayout.set(capoCombo, 1, 2, UITableLayout.ALIGN_FILL, UITableLayout.ALIGN_CENTER, true, false);

		final UICheckBox keepPitchCheck = uiFactory.createCheckBox(group);
		keepPitchCheck.setText(TuxGuitar.getProperty("haoke.capo.keep-concert-pitch"));
		keepPitchCheck.setSelected(!percussion);
		keepPitchCheck.setEnabled(!percussion);
		groupLayout.set(keepPitchCheck, 2, 1, UITableLayout.ALIGN_FILL, UITableLayout.ALIGN_CENTER, true, false, 1, 2);

		final UICheckBox applyToChordsCheck = uiFactory.createCheckBox(group);
		applyToChordsCheck.setText(TuxGuitar.getProperty("tools.transpose.apply-to-chords"));
		applyToChordsCheck.setSelected(!percussion);
		applyToChordsCheck.setEnabled(!percussion);
		groupLayout.set(applyToChordsCheck, 3, 1, UITableLayout.ALIGN_FILL, UITableLayout.ALIGN_CENTER, true, false, 1, 2);

		keepPitchCheck.addSelectionListener(new UISelectionListener() {
			@Override
			public void onSelect(UISelectionEvent event) {
				applyToChordsCheck.setEnabled(!percussion && keepPitchCheck.isSelected());
			}
		});

		UIWrapLabel hintLabel = uiFactory.createWrapLabel(group);
		hintLabel.setText(TuxGuitar.getProperty("haoke.capo.hint"));
		groupLayout.set(hintLabel, 4, 1, UITableLayout.ALIGN_FILL, UITableLayout.ALIGN_CENTER, true, false, 1, 2);
		groupLayout.set(hintLabel, UITableLayout.PACKED_WIDTH, 340f);

		// Buttons
		UITableLayout buttonsLayout = new UITableLayout(0f);
		UIPanel buttons = uiFactory.createPanel(dialog, false);
		buttons.setLayout(buttonsLayout);
		dialogLayout.set(buttons, 2, 1, UITableLayout.ALIGN_RIGHT, UITableLayout.ALIGN_FILL, true, false);

		UIButton buttonOK = uiFactory.createButton(buttons);
		buttonOK.setText(TuxGuitar.getProperty("ok"));
		buttonOK.setDefaultButton();
		buttonOK.addSelectionListener(new UISelectionListener() {
			@Override
			public void onSelect(UISelectionEvent event) {
				Integer selected = capoCombo.getSelectedValue();
				if (selected != null) {
					TGActionProcessor processor = new TGActionProcessor(tgContext, TGApplyCapoAction.NAME);
					processor.setAttribute(TGDocumentContextAttributes.ATTRIBUTE_SONG, song);
					processor.setAttribute(TGDocumentContextAttributes.ATTRIBUTE_TRACK, track);
					processor.setAttribute(TGApplyCapoAction.ATTRIBUTE_CAPO, selected);
					processor.setAttribute(TGApplyCapoAction.ATTRIBUTE_KEEP_CONCERT_PITCH, Boolean.valueOf(keepPitchCheck.isSelected()));
					processor.setAttribute(TGApplyCapoAction.ATTRIBUTE_APPLY_TO_CHORDS, Boolean.valueOf(applyToChordsCheck.isSelected()));
					processor.processOnNewThread();
				}
				dialog.dispose();
			}
		});
		buttonsLayout.set(buttonOK, 1, 1, UITableLayout.ALIGN_FILL, UITableLayout.ALIGN_FILL, true, true, 1, 1, 80f, 25f, null);

		UIButton buttonCancel = uiFactory.createButton(buttons);
		buttonCancel.setText(TuxGuitar.getProperty("cancel"));
		buttonCancel.addSelectionListener(new UISelectionListener() {
			@Override
			public void onSelect(UISelectionEvent event) {
				dialog.dispose();
			}
		});
		buttonsLayout.set(buttonCancel, 1, 2, UITableLayout.ALIGN_FILL, UITableLayout.ALIGN_FILL, true, true, 1, 1, 80f, 25f, null);
		buttonsLayout.set(buttonCancel, UITableLayout.MARGIN_RIGHT, 0f);

		TGDialogUtil.openDialog(dialog, TGDialogUtil.OPEN_STYLE_CENTER | TGDialogUtil.OPEN_STYLE_PACK);
	}
}
