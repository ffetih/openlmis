# The same as openlmis/service-base:7, but with Java 25
FROM eclipse-temurin:25-jre-alpine

# the registry of GitHub gives the build access to the package of this repository only
LABEL org.opencontainers.image.source=https://github.com/ffetih/openlmis

# fonts for the PDF reports, Node for the registration in Consul, psql for wait-for-postgres.sh
RUN apk add --no-cache bash fontconfig ttf-dejavu nodejs npm postgresql-client

COPY --from=openlmis/service-base:7 /wait-for-postgres.sh /
COPY docker/run.sh /
EXPOSE 8080
CMD ["/run.sh"]

COPY build/libs/*.jar /service.jar
COPY src/main/resources/db/demo-data/*.csv /demo-data/
COPY build/schema /schema

COPY build/consul /consul
WORKDIR /consul

RUN npm install --production

WORKDIR /

