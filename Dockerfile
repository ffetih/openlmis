# The same as openlmis/service-base:7, but with Java 17
FROM eclipse-temurin:17-jre-alpine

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

