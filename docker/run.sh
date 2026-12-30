#!/bin/sh
# exec, so that Java is the main process and gets the signal to stop

if [ -d "extensions" ]; then
    exec java $JAVA_OPTS -cp service.jar -Dloader.path=extensions/ org.springframework.boot.loader.launch.PropertiesLauncher
else
    exec java $JAVA_OPTS -jar service.jar
fi
