#!/bin/sh
# The run.sh of openlmis/service-base:7, but Spring Boot moved PropertiesLauncher to another package

if [ -d "consul" ]; then
    node consul/registration.js -c register -f consul/config.json -r consul/api-definition.yaml
else
    echo "Warning: could not find consul directory"
fi
if [ -d "extensions" ]; then
    java $JAVA_OPTS -cp service.jar -Dloader.path=extensions/ org.springframework.boot.loader.launch.PropertiesLauncher
else
    java $JAVA_OPTS -jar service.jar
fi
