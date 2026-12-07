-- Existing invalid rows must be corrected before applying this migration.
ALTER TABLE terminals
    MODIFY name VARCHAR(255) NOT NULL,
    MODIFY terminal_type VARCHAR(20) NOT NULL,
    MODIFY status VARCHAR(20) NOT NULL,
    ADD CONSTRAINT ck_terminals_name CHECK (CHAR_LENGTH(TRIM(name)) > 0),
    ADD CONSTRAINT ck_terminals_type CHECK (CHAR_LENGTH(TRIM(terminal_type)) > 0),
    ADD CONSTRAINT ck_terminals_status CHECK (CHAR_LENGTH(TRIM(status)) > 0);
