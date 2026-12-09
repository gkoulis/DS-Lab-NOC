CREATE TABLE IF NOT EXISTS directory_entry (
    academic_id VARCHAR(128) PRIMARY KEY,
    person_type VARCHAR(16) NOT NULL CHECK (person_type IN ('STUDENT', 'TEACHER', 'STAFF'))
);

CREATE TABLE IF NOT EXISTS sms_submission (
    client_id VARCHAR(128) NOT NULL,
    request_key VARCHAR(128) NOT NULL,
    payload_hash CHAR(64) NOT NULL,
    accepted BOOLEAN NOT NULL DEFAULT FALSE,
    PRIMARY KEY (client_id, request_key)
);
