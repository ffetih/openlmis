# The database of this service, in place of openlmis/postgres, which has PostGIS and Debezium for others too
FROM postgres:18

LABEL org.opencontainers.image.source=https://github.com/ffetih/openlmis

ENV POSTGRES_DB=open_lmis
COPY init.sql /docker-entrypoint-initdb.d/
