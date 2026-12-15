package app.tuxguitar.android.variables;

import app.tuxguitar.util.TGHaokeLocaleResolver;

public class TGVarAppName {

	public static final String NAME = "appname";
	public static final String APPLICATION_NAME = "TuxGuitar";

	public String toString() {
		return TGHaokeLocaleResolver.getCurrentDisplayAppName();
	}
}
