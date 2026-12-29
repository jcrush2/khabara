#!/usr/bin/env sh
DEFAULT_JVM_OPTS='"-Xmx64m" "-Xms64m"'
APP_BASE_NAME=`basename "$0"`
APP_HOME=`pwd -P`
GRADLE_OPTSArray=()
set -- "$@"
EXECUTABLE="$APP_HOME/gradle/wrapper/gradle-wrapper.jar"
if [ ! -x "$EXECUTABLE" ]; then
    # Fallback to system gradle if wrapper jar is not present
    exec gradle "$@"
fi
exec java $DEFAULT_JVM_OPTS -classpath "$EXECUTABLE" org.gradle.wrapper.GradleWrapperMain "$@"
