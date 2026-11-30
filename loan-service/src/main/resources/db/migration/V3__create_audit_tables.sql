-- Hibernate Envers: registro delle revisioni condiviso dalle tabelle di audit
-- del servizio. I nomi sono gia' normalizzati dalla physical naming strategy
-- (suffisso `_AUD` in minuscolo, tabella `revinfo`).
CREATE TABLE revinfo (
    rev         INT         NOT NULL AUTO_INCREMENT,
    revtstmp    BIGINT      NULL,
    PRIMARY KEY (rev)
);

CREATE TABLE loans_aud (
    id          INT         NOT NULL,
    rev         INT         NOT NULL,
    revtype     TINYINT     NULL,
    book_id     INT         NULL,
    member_id   INT         NULL,
    loan_date   DATE        NULL,
    return_date DATE        NULL,
    PRIMARY KEY (id, rev),
    CONSTRAINT fk_loans_aud_revinfo FOREIGN KEY (rev) REFERENCES revinfo (rev)
);
