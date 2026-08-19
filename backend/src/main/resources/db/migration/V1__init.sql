CREATE TABLE companies (
    id         BIGINT       NOT NULL AUTO_INCREMENT,
    name       VARCHAR(120) NOT NULL,
    role       VARCHAR(120) NOT NULL,
    location   VARCHAR(120) NOT NULL,
    created_at DATETIME(6)  NOT NULL,
    updated_at DATETIME(6)  NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_company_name_role_location UNIQUE (name, role, location)
) ENGINE = InnoDB;

CREATE TABLE applications (
    id           BIGINT       NOT NULL AUTO_INCREMENT,
    company_id   BIGINT       NOT NULL,
    status       VARCHAR(20)  NOT NULL,
    applied_date DATE         NOT NULL,
    notes        VARCHAR(1000),
    created_at   DATETIME(6)  NOT NULL,
    updated_at   DATETIME(6)  NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT fk_application_company FOREIGN KEY (company_id) REFERENCES companies (id)
) ENGINE = InnoDB;

-- Backs the per-company listing and its status filter.
CREATE INDEX idx_application_company_status ON applications (company_id, status);
