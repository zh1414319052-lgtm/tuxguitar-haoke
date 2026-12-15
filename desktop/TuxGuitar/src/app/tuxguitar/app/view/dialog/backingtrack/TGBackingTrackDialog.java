package app.tuxguitar.app.view.dialog.backingtrack;

import java.io.File;
import java.io.FileOutputStream;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import app.tuxguitar.app.TuxGuitar;
import app.tuxguitar.app.action.impl.view.TGOpenViewAction;
import app.tuxguitar.app.ui.TGApplication;
import app.tuxguitar.app.view.component.tab.TablatureEditor;
import app.tuxguitar.app.view.controller.TGViewContext;
import app.tuxguitar.app.view.dialog.message.TGMessageDialog;
import app.tuxguitar.app.view.dialog.message.TGMessageDialogController;
import app.tuxguitar.app.view.util.TGDialogUtil;
import app.tuxguitar.document.TGDocumentManager;
import app.tuxguitar.editor.TGEditorManager;
import app.tuxguitar.editor.action.TGActionProcessor;
import app.tuxguitar.io.base.TGFileFormat;
import app.tuxguitar.io.base.TGFileFormatManager;
import app.tuxguitar.io.base.TGSongStreamContext;
import app.tuxguitar.io.base.TGSongWriter;
import app.tuxguitar.io.base.TGSongWriterHandle;
import app.tuxguitar.player.base.MidiPlayer;
import app.tuxguitar.song.managers.TGSongManager;
import app.tuxguitar.song.models.TGSong;
import app.tuxguitar.song.models.TGTrack;
import app.tuxguitar.ui.UIFactory;
import app.tuxguitar.ui.chooser.UIFileChooser;
import app.tuxguitar.ui.chooser.UIFileChooserFormat;
import app.tuxguitar.ui.chooser.UIFileChooserHandler;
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
import app.tuxguitar.util.TGContext;
import app.tuxguitar.util.TGSynchronizer;
import app.tuxguitar.util.error.TGErrorManager;

public class TGBackingTrackDialog {

	private static final String ATTR_TEMPO_PERCENT = "haoke.backingTrack.tempoPercent";
	private static final String ATTR_INCLUDE_METRONOME = "haoke.backingTrack.includeMetronome";
	private static final String ATTR_METRONOME_VOLUME = "haoke.backingTrack.metronomeVolume";
	private static final int[] SPEED_OPTIONS = new int[] { 50, 60, 70, 75, 80, 90, 100, 110, 120 };

	public void show(final TGViewContext viewContext) {
		final TGContext tgContext = viewContext.getContext();
		final UIFactory uiFactory = TGApplication.getInstance(tgContext).getFactory();
		final UIWindow uiParent = viewContext.getAttribute(TGViewContext.ATTRIBUTE_PARENT);

		final TGSong currentSong = TGDocumentManager.getInstance(tgContext).getSong();
		if (currentSong == null || currentSong.countTracks() == 0) {
			return;
		}
		final TGSongWriter wavWriter = findWavWriter(tgContext);
		if (wavWriter == null) {
			showMessage(tgContext, TGMessageDialog.STYLE_WARNING,
					TuxGuitar.getProperty("haoke.backing-track.title"),
					TuxGuitar.getProperty("haoke.backing-track.no-synth"));
			return;
		}

		final TGTrack currentTrack = TablatureEditor.getInstance(tgContext).getTablature().getCaret().getTrack();
		final int activeTrackNum = (currentTrack != null ? currentTrack.getNumber() : -1);

		final UITableLayout dialogLayout = new UITableLayout();
		final UIWindow dialog = uiFactory.createWindow(uiParent, true, false);
		dialog.setLayout(dialogLayout);
		dialog.setText(TuxGuitar.getProperty("haoke.backing-track.title"));

		// Tracks selection group
		UITableLayout tracksLayout = new UITableLayout();
		UILegendPanel tracksGroup = uiFactory.createLegendPanel(dialog);
		tracksGroup.setLayout(tracksLayout);
		tracksGroup.setText(TuxGuitar.getProperty("haoke.backing-track.tracks"));
		dialogLayout.set(tracksGroup, 1, 1, UITableLayout.ALIGN_FILL, UITableLayout.ALIGN_FILL, true, true);

		final List<UICheckBox> trackChecks = new ArrayList<UICheckBox>();
		int trackCount = currentSong.countTracks();
		for (int i = 0; i < trackCount; i++) {
			TGTrack track = currentSong.getTrack(i);
			UICheckBox check = uiFactory.createCheckBox(tracksGroup);
			String label = "#" + track.getNumber() + "  " + track.getName();
			if (track.getNumber() == activeTrackNum) {
				label += "  (" + TuxGuitar.getProperty("haoke.backing-track.current-track") + ")";
			}
			check.setText(label);
			// Default: keep all backing tracks except current track (unless single-track song)
			boolean defaultIncluded = (trackCount == 1) || (track.getNumber() != activeTrackNum);
			check.setSelected(defaultIncluded);
			tracksLayout.set(check, i + 1, 1, UITableLayout.ALIGN_FILL, UITableLayout.ALIGN_CENTER, true, false);
			trackChecks.add(check);
		}

		// Options group
		UITableLayout optionsLayout = new UITableLayout();
		UILegendPanel optionsGroup = uiFactory.createLegendPanel(dialog);
		optionsGroup.setLayout(optionsLayout);
		optionsGroup.setText(TuxGuitar.getProperty("options"));
		dialogLayout.set(optionsGroup, 2, 1, UITableLayout.ALIGN_FILL, UITableLayout.ALIGN_FILL, true, false);

		UILabel speedLabel = uiFactory.createLabel(optionsGroup);
		speedLabel.setText(TuxGuitar.getProperty("haoke.backing-track.speed") + ":");
		optionsLayout.set(speedLabel, 1, 1, UITableLayout.ALIGN_LEFT, UITableLayout.ALIGN_CENTER, false, false);

		final UIDropDownSelect<Integer> speedCombo = uiFactory.createDropDownSelect(optionsGroup);
		int playerPercent = MidiPlayer.getInstance(tgContext).getMode().getCurrentPercent();
		int selectedSpeed = 100;
		for (int pct : SPEED_OPTIONS) {
			speedCombo.addItem(new UISelectItem<Integer>(pct + "%", Integer.valueOf(pct)));
			if (pct == playerPercent) {
				selectedSpeed = pct;
			}
		}
		speedCombo.setSelectedValue(Integer.valueOf(selectedSpeed));
		optionsLayout.set(speedCombo, 1, 2, UITableLayout.ALIGN_FILL, UITableLayout.ALIGN_CENTER, true, false);

		final UICheckBox includeMetronomeCheck = uiFactory.createCheckBox(optionsGroup);
		includeMetronomeCheck.setText(TuxGuitar.getProperty("haoke.backing-track.include-metronome"));
		includeMetronomeCheck.setSelected(true);
		optionsLayout.set(includeMetronomeCheck, 2, 1, UITableLayout.ALIGN_FILL, UITableLayout.ALIGN_CENTER, true, false, 1, 2);

		// Buttons
		UITableLayout buttonsLayout = new UITableLayout(0f);
		UIPanel buttons = uiFactory.createPanel(dialog, false);
		buttons.setLayout(buttonsLayout);
		dialogLayout.set(buttons, 3, 1, UITableLayout.ALIGN_RIGHT, UITableLayout.ALIGN_FILL, true, false);

		UIButton exportButton = uiFactory.createButton(buttons);
		exportButton.setText(TuxGuitar.getProperty("haoke.backing-track.export-btn"));
		exportButton.setDefaultButton();
		exportButton.addSelectionListener(new UISelectionListener() {
			@Override
			public void onSelect(UISelectionEvent event) {
				final boolean[] included = new boolean[trackChecks.size()];
				boolean anySelected = false;
				for (int i = 0; i < trackChecks.size(); i++) {
					included[i] = trackChecks.get(i).isSelected();
					anySelected |= included[i];
				}
				final boolean includeMetronome = includeMetronomeCheck.isSelected();
				if (!anySelected && !includeMetronome) {
					showMessage(tgContext, TGMessageDialog.STYLE_WARNING,
							TuxGuitar.getProperty("haoke.backing-track.title"),
							TuxGuitar.getProperty("haoke.backing-track.empty-selection"));
					return;
				}
				Integer speedObj = speedCombo.getSelectedValue();
				final int tempoPercent = (speedObj != null ? speedObj.intValue() : 100);
				final int metronomeVol = MidiPlayer.getInstance(tgContext).getMetronomeVolume();

				String baseName = (currentSong.getName() != null && !currentSong.getName().trim().isEmpty())
						? currentSong.getName().trim().replaceAll("[\\\\/:*?\"<>|]", "_")
						: "backing-track";
				File defaultFile = new File(System.getProperty("user.home"), baseName + "-backing-" + tempoPercent + "pct.wav");

				UIFileChooser chooser = uiFactory.createSaveFileChooser(dialog);
				chooser.setText(TuxGuitar.getProperty("haoke.backing-track.title"));
				chooser.setDefaultPath(defaultFile);
				chooser.setSupportedFormats(Collections.singletonList(new UIFileChooserFormat("WAV Audio (*.wav)", Collections.singletonList("wav"))));
				chooser.choose(new UIFileChooserHandler() {
					@Override
					public void onSelectFile(File file) {
						if (file != null) {
							final File targetFile = file.getName().toLowerCase().endsWith(".wav")
									? file
									: new File(file.getParentFile(), file.getName() + ".wav");
							dialog.dispose();
							exportAsync(tgContext, wavWriter, targetFile, included, tempoPercent, includeMetronome, metronomeVol);
						}
					}
				});
			}
		});
		buttonsLayout.set(exportButton, 1, 1, UITableLayout.ALIGN_FILL, UITableLayout.ALIGN_FILL, true, true, 1, 1, 110f, 25f, null);

		UIButton cancelButton = uiFactory.createButton(buttons);
		cancelButton.setText(TuxGuitar.getProperty("cancel"));
		cancelButton.addSelectionListener(new UISelectionListener() {
			@Override
			public void onSelect(UISelectionEvent event) {
				dialog.dispose();
			}
		});
		buttonsLayout.set(cancelButton, 1, 2, UITableLayout.ALIGN_FILL, UITableLayout.ALIGN_FILL, true, true, 1, 1, 80f, 25f, null);
		buttonsLayout.set(cancelButton, UITableLayout.MARGIN_RIGHT, 0f);

		TGDialogUtil.openDialog(dialog, TGDialogUtil.OPEN_STYLE_CENTER | TGDialogUtil.OPEN_STYLE_PACK);
	}

	private static TGSongWriter findWavWriter(TGContext tgContext) {
		List<TGSongWriter> writers = TGFileFormatManager.getInstance(tgContext).findSongWriters(false);
		for (TGSongWriter writer : writers) {
			TGFileFormat fmt = writer.getFileFormat();
			if (fmt != null) {
				if ("audio/wav".equalsIgnoreCase(fmt.getMimeType()) || "audio/wave".equalsIgnoreCase(fmt.getMimeType())) {
					return writer;
				}
				String[] exts = fmt.getSupportedFormats();
				if (exts != null) {
					for (String ext : exts) {
						if ("wav".equalsIgnoreCase(ext)) {
							return writer;
						}
					}
				}
			}
		}
		return null;
	}

	private static void exportAsync(
			final TGContext tgContext,
			final TGSongWriter wavWriter,
			final File targetFile,
			final boolean[] includedTracks,
			final int tempoPercent,
			final boolean includeMetronome,
			final int metronomeVol) {
		new Thread(new Runnable() {
			@Override
			public void run() {
				File tmpFile = null;
				try {
					TGSong clonedSong;
					TGSongManager songManager = TGDocumentManager.getInstance(tgContext).getSongManager();
					TGEditorManager editor = TGEditorManager.getInstance(tgContext);
					editor.lock();
					try {
						clonedSong = TGDocumentManager.getInstance(tgContext).getSong().clone(songManager.getFactory());
					} finally {
						editor.unlock();
					}

					for (int i = 0; i < clonedSong.countTracks(); i++) {
						TGTrack track = clonedSong.getTrack(i);
						boolean keep = (i < includedTracks.length) && includedTracks[i];
						track.setSolo(false);
						track.setMute(!keep);
					}

					File parentDir = targetFile.getParentFile();
					if (parentDir != null && !parentDir.exists()) {
						parentDir.mkdirs();
					}
					tmpFile = File.createTempFile("tuxguitar-backing-", ".tmp", parentDir);

					FileOutputStream fos = new FileOutputStream(tmpFile);
					try {
						TGSongWriterHandle handle = new TGSongWriterHandle();
						handle.setFactory(songManager.getFactory());
						handle.setSong(clonedSong);
						handle.setFormat(wavWriter.getFileFormat());
						handle.setOutputStream(fos);
						handle.setContext(new TGSongStreamContext());
						handle.getContext().setAttribute(ATTR_TEMPO_PERCENT, Integer.valueOf(tempoPercent));
						handle.getContext().setAttribute(ATTR_INCLUDE_METRONOME, Boolean.valueOf(includeMetronome));
						handle.getContext().setAttribute(ATTR_METRONOME_VOLUME, Integer.valueOf(metronomeVol));
						wavWriter.write(handle);
						fos.flush();
						fos.getFD().sync();
					} finally {
						fos.close();
					}

					try {
						Files.move(tmpFile.toPath(), targetFile.toPath(), StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
					} catch (Throwable atomicUnsupported) {
						Files.move(tmpFile.toPath(), targetFile.toPath(), StandardCopyOption.REPLACE_EXISTING);
					}
					tmpFile = null;

					showMessage(tgContext, TGMessageDialog.STYLE_INFO,
							TuxGuitar.getProperty("haoke.backing-track.title"),
							TuxGuitar.getProperty("haoke.backing-track.done", new String[] { targetFile.getName() }));
				} catch (Throwable t) {
					TGErrorManager.getInstance(tgContext).handleError(t);
				} finally {
					if (tmpFile != null && tmpFile.exists()) {
						tmpFile.delete();
					}
				}
			}
		}, "TuxGuitar-BackingTrackExport").start();
	}

	private static void showMessage(final TGContext tgContext, final Integer style, final String title, final String message) {
		TGSynchronizer.getInstance(tgContext).executeLater(new Runnable() {
			@Override
			public void run() {
				TGActionProcessor processor = new TGActionProcessor(tgContext, TGOpenViewAction.NAME);
				processor.setAttribute(TGOpenViewAction.ATTRIBUTE_CONTROLLER, new TGMessageDialogController());
				processor.setAttribute(TGMessageDialog.ATTRIBUTE_STYLE, style);
				processor.setAttribute(TGMessageDialog.ATTRIBUTE_TITLE, title);
				processor.setAttribute(TGMessageDialog.ATTRIBUTE_MESSAGE, message);
				processor.process();
			}
		});
	}
}
