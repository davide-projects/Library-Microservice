-- Hibernate Envers: registro delle revisioni condiviso dalle tabelle di audit
-- del servizio. I nomi sono gia' normalizzati dalla physical naming strategy
-- (suffisso `_AUD` in minuscolo, tabella `revinfo`).
CREATE TABLE revinfo (
    rev         INT         NOT NULL AUTO_INCREMENT,
    revtstmp    BIGINT      NULL,
    PRIMARY KEY (rev)
);

CREATE TABLE book_aud (
    id          INT             NOT NULL,
    rev         INT             NOT NULL,
    revtype     TINYINT         NULL,
    title       VARCHAR(255)    NULL,
    author      VARCHAR(255)    NULL,
    publisher   VARCHAR(255)    NULL,
    PRIMARY KEY (id, rev),
    CONSTRAINT fk_book_aud_revinfo FOREIGN KEY (rev) REFERENCES revinfo (rev)
);
