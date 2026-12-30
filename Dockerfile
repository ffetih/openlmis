FROM eclipse-temurin:25-jre-alpine

# the registry of GitHub gives the build access to the package of this repository only
LABEL org.opencontainers.image.source=https://github.com/ffetih/openlmis

# fonts for the PDF reports
RUN apk add --no-cache fontconfig ttf-dejavu

COPY docker/run.sh /
EXPOSE 8080
CMD ["/run.sh"]

COPY build/libs/*.jar /service.jar
COPY src/main/resources/db/demo-data/*.csv /demo-data/
COPY build/schema /schema
