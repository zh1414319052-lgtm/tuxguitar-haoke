#!/bin/sh
##dark mode
getTheme() {
    if defaults read -g AppleInterfaceStyle 2>/dev/null | grep -q "Dark"; then
        echo "dark"
    else
        echo "light"
    fi
}

##SCRIPT DIR
TG_DIR=`dirname "$0"`
TG_DIR=`cd "$TG_DIR" && pwd`
cd "${TG_DIR}"
##JAVA
JAVA="./jre/bin/java"
##LIBRARY_PATH
LD_LIBRARY_PATH="${LD_LIBRARY_PATH:+${LD_LIBRARY_PATH}:}${TG_DIR}/lib/"
##CLASSPATH
CLASSPATH="${CLASSPATH:+${CLASSPATH}:}${TG_DIR}/lib/*"
CLASSPATH="${CLASSPATH}:${TG_DIR}/share/"
CLASSPATH="${CLASSPATH}:${TG_DIR}/dist/"
##MAINCLASS
MAINCLASS=app.tuxguitar.app.TGMainSingleton
##SWT ARGUMENTS
SWT_ARGS=""
ls lib/*swt*.jar > /dev/null 2>&1 && SWT_ARGS="-XstartOnFirstThread"
##EXPORT VARS
export CLASSPATH
export LD_LIBRARY_PATH
##LAUNCH
exec "${JAVA}" ${SWT_ARGS} -cp "${CLASSPATH}" -Dtuxguitar.home.path="${TG_DIR}" -Dtuxguitar.share.path="share" -Djava.library.path="${LD_LIBRARY_PATH}" -Dtuxguitar.theme="$(getTheme)" ${MAINCLASS} "$@"
