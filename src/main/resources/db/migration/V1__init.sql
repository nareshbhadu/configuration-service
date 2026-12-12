CREATE TABLE configuration (
    id BIGINT NOT NULL AUTO_INCREMENT,
    name VARCHAR(255) NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_configuration_name UNIQUE (name)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE configuration_version (
    id BIGINT NOT NULL AUTO_INCREMENT,
    version VARCHAR(255) NOT NULL,
    configuration_id BIGINT NOT NULL,
    creator VARCHAR(255) NOT NULL,
    description VARCHAR(1024) NULL,
    created_at DATETIME(6) NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_configuration_version_config_version UNIQUE (configuration_id, version),
    CONSTRAINT fk_configuration_version_configuration
        FOREIGN KEY (configuration_id) REFERENCES configuration (id) ON DELETE CASCADE,
    INDEX idx_configuration_version_config_created (configuration_id, created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE configuration_version_field (
    id BIGINT NOT NULL AUTO_INCREMENT,
    configuration_version_id BIGINT NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT fk_cfg_ver_field_version
        FOREIGN KEY (configuration_version_id) REFERENCES configuration_version (id) ON DELETE CASCADE,
    INDEX idx_cfg_ver_field_version_id (configuration_version_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE configuration_version_field_path_entry (
    id BIGINT NOT NULL AUTO_INCREMENT,
    field_id BIGINT NOT NULL,
    path_order INT NOT NULL,
    value VARCHAR(255) NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_field_path_entry_field_order UNIQUE (field_id, path_order),
    CONSTRAINT fk_field_path_entry_field
        FOREIGN KEY (field_id) REFERENCES configuration_version_field (id) ON DELETE CASCADE,
    INDEX idx_field_path_entry_field_id (field_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE configuration_version_rule (
    id BIGINT NOT NULL AUTO_INCREMENT,
    configuration_version_field_id BIGINT NOT NULL,
    rule_order INT NOT NULL,
    value LONGTEXT NOT NULL,
    comparison_json LONGTEXT NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_cfg_ver_rule_field_order UNIQUE (configuration_version_field_id, rule_order),
    CONSTRAINT fk_cfg_ver_rule_field
        FOREIGN KEY (configuration_version_field_id) REFERENCES configuration_version_field (id) ON DELETE CASCADE,
    INDEX idx_cfg_ver_rule_field_id (configuration_version_field_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE timeline_entry (
    id BIGINT NOT NULL AUTO_INCREMENT,
    configuration_id BIGINT NOT NULL,
    applied_at DATETIME(6) NOT NULL,
    promoter VARCHAR(255) NOT NULL,
    version VARCHAR(255) NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT fk_timeline_entry_configuration
        FOREIGN KEY (configuration_id) REFERENCES configuration (id) ON DELETE CASCADE,
    INDEX idx_timeline_entry_config_applied (configuration_id, applied_at, id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
