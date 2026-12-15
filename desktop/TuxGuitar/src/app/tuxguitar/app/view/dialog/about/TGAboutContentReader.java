package app.tuxguitar.app.view.dialog.about;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;

import app.tuxguitar.resource.TGResourceManager;
import app.tuxguitar.util.TGContext;
import app.tuxguitar.util.TGMessagesManager;

public class TGAboutContentReader {

	private static final String PREFIX = "about_";
	private static final String EXTENSION = ".dist";

	public static final String DESCRIPTION = "description";
	public static final String AUTHORS = "authors";
	public static final String LICENSE = "license";

	private TGContext context;

	public TGAboutContentReader(TGContext context){
		this.context = context;
	}

	public StringBuffer read(String doc){
		String lang = TGMessagesManager.getInstance().getLanguage();
		InputStream is = null;
		if (lang != null && !lang.isEmpty()) {
			is = TGResourceManager.getInstance(this.context).getResourceAsStream(PREFIX + doc + "_" + lang + EXTENSION);
		}
		if( is == null){
			is = TGResourceManager.getInstance(this.context).getResourceAsStream(PREFIX + doc + EXTENSION);
		}
		if( is != null){
			return read(is);
		}
		return new StringBuffer();
	}

	public StringBuffer read(InputStream is){
		StringBuffer sb = new StringBuffer();
		try (InputStream in = is; ByteArrayOutputStream out = new ByteArrayOutputStream()) {
			int length = 0;
			byte[] buffer = new byte[4096];
			while((length = in.read(buffer)) != -1){
				out.write(buffer, 0, length);
			}
			sb.append(new String(out.toByteArray(), StandardCharsets.UTF_8));
		} catch (IOException e) {
			e.printStackTrace();
		}
		return sb;
	}
}
