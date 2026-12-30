# Builds and tests the service, in place of openlmis/dev:10, which has Java 8
FROM eclipse-temurin:25-jdk-alpine

# fonts for the PDF reports, Node for the API documentation, pg_dump for export_schema.sh
RUN apk add --no-cache bash fontconfig ttf-dejavu nodejs npm postgresql-client \
  && npm install --global raml-cop

ENV GRADLE_USER_HOME=/gradle
WORKDIR /app
CMD ["bash"]
