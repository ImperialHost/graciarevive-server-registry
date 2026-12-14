CREATE TABLE IF NOT EXISTS game_servers (
    server_id      TINYINT UNSIGNED NOT NULL COMMENT 'ID unic al GameServer-ului (1..127)',
    hexid          VARBINARY(32) NOT NULL COMMENT 'Cheie binară de autentificare (256-bit)',
    is_enabled     TINYINT(1) NOT NULL DEFAULT 1 COMMENT 'Flag status: 1 = Activ/Permis, 0 = Dezactivat/Suspendat',
    created_at     TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT 'Data la care serverul a fost înregistrat',
    updated_at     TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT 'Data ultimei modificări (status sau cheie)',

    PRIMARY KEY (server_id),

    -- Garantează că ID-ul respectă intervalul valid definit în aplicație
    CONSTRAINT chk_game_servers_id_range CHECK (server_id BETWEEN 1 AND 127),

    -- Garantează unicitatea cheii hexid și oferă căutare instantanee la autentificarea GameServer-ului
    CONSTRAINT uk_game_servers_hexid UNIQUE (hexid)
)
ENGINE=InnoDB
DEFAULT CHARSET=utf8mb4
COLLATE=utf8mb4_unicode_ci
COMMENT='Registry pentru GameServer-ele autorizate să se conecteze la AuthService';
