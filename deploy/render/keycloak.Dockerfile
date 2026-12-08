FROM quay.io/keycloak/keycloak:26.4
ENV KC_DB=postgres
RUN /opt/keycloak/bin/kc.sh build
COPY --chmod=755 deploy/render/keycloak-start.sh /opt/keycloak/bin/render-start
COPY keycloak/mediconnect-realm.json /opt/keycloak/data/import/mediconnect-realm.json
ENTRYPOINT ["/opt/keycloak/bin/render-start"]
