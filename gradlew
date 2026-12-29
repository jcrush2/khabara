#!/usr/bin/env sh
DEFAULT_JVM_OPTS='"-Xmx64m" "-Xms64m"'
APP_HOME=`pwd -P`
EXECUTABLE="$APP_HOME/gradle/wrapper/gradle-wrapper.jar"
if [ ! -f "$EXECUTABLE" ]; then
    exec gradle "$@"
fi
exec java $DEFAULT_JVM_OPTS -classpath "$EXECUTABLE" org.gradle.wrapper.GradleWrapperMain "$@"
