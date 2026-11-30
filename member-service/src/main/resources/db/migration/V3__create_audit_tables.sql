-- Hibernate Envers: registro delle revisioni condiviso dalle tabelle di audit
-- del servizio. I nomi sono gia' normalizzati dalla physical naming strategy
-- (suffisso `_AUD` in minuscolo, tabella `revinfo`).
CREATE TABLE revinfo (
    rev         INT         NOT NULL AUTO_INCREMENT,
    revtstmp    BIGINT      NULL,
    PRIMARY KEY (rev)
);

CREATE TABLE members_aud (
    id          INT             NOT NULL,
    rev         INT             NOT NULL,
    revtype     TINYINT         NULL,
    first_name  VARCHAR(100)    NULL,
    last_name   VARCHAR(100)    NULL,
    city        VARCHAR(100)    NULL,
    phone       VARCHAR(20)     NULL,
    PRIMARY KEY (id, rev),
    CONSTRAINT fk_members_aud_revinfo FOREIGN KEY (rev) REFERENCES revinfo (rev)
);
