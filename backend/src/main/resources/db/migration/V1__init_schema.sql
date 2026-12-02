-- ============================================================
-- Project Green — Initial Database Schema
-- ============================================================

-- 1. Users
CREATE TABLE users (
    id              BIGSERIAL       PRIMARY KEY,
    uuid            UUID            NOT NULL UNIQUE DEFAULT gen_random_uuid(),
    email           VARCHAR(255)    NOT NULL UNIQUE,
    password_hash   VARCHAR(255)    NOT NULL,
    full_name       VARCHAR(255),
    role            VARCHAR(50)     NOT NULL DEFAULT 'USER',
    created_at      TIMESTAMPTZ     NOT NULL DEFAULT now(),
    updated_at      TIMESTAMPTZ     NOT NULL DEFAULT now()
);
CREATE INDEX idx_users_email ON users (email);

-- 2. Land Requests (central entity linking photo → GIS → records)
CREATE TABLE land_requests (
    id                  BIGSERIAL       PRIMARY KEY,
    request_id          UUID            NOT NULL UNIQUE DEFAULT gen_random_uuid(),
    user_id             BIGINT          NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    status              VARCHAR(50)     NOT NULL DEFAULT 'RECEIVED',
    latitude            DOUBLE PRECISION,
    longitude           DOUBLE PRECISION,
    altitude_meters     DOUBLE PRECISION,
    accuracy_meters     DOUBLE PRECISION,
    coordinate_source   VARCHAR(50),
    capture_timestamp   TIMESTAMPTZ,
    location_validated  BOOLEAN         NOT NULL DEFAULT FALSE,
    created_at          TIMESTAMPTZ     NOT NULL DEFAULT now(),
    updated_at          TIMESTAMPTZ     NOT NULL DEFAULT now()
);
CREATE INDEX idx_land_requests_user   ON land_requests (user_id);
CREATE INDEX idx_land_requests_status ON land_requests (status);

-- 3. Uploaded Images
CREATE TABLE uploaded_images (
    id                  BIGSERIAL       PRIMARY KEY,
    land_request_id     BIGINT          NOT NULL REFERENCES land_requests(id) ON DELETE CASCADE,
    original_filename   VARCHAR(500),
    stored_filename     VARCHAR(500)    NOT NULL,
    content_type        VARCHAR(100)    NOT NULL,
    file_size_bytes     BIGINT          NOT NULL,
    sha256_hash         VARCHAR(64),
    storage_path        VARCHAR(1000)   NOT NULL,
    width_pixels        INTEGER,
    height_pixels       INTEGER,
    exif_latitude       DOUBLE PRECISION,
    exif_longitude      DOUBLE PRECISION,
    exif_gps_present    BOOLEAN         NOT NULL DEFAULT FALSE,
    uploaded_at         TIMESTAMPTZ     NOT NULL DEFAULT now()
);
CREATE INDEX idx_uploaded_images_request ON uploaded_images (land_request_id);

-- 4. Parcel Information (GIS identification result)
CREATE TABLE parcel_information (
    id                          BIGSERIAL       PRIMARY KEY,
    land_request_id             BIGINT          NOT NULL UNIQUE REFERENCES land_requests(id) ON DELETE CASCADE,
    matched                     BOOLEAN         NOT NULL DEFAULT FALSE,
    match_confidence            VARCHAR(50),
    survey_number               VARCHAR(100),
    hissa_number                VARCHAR(100),
    parcel_id                   VARCHAR(200),
    village                     VARCHAR(255),
    hobli                       VARCHAR(255),
    taluk                       VARCHAR(255),
    district                    VARCHAR(255),
    state                       VARCHAR(100)    DEFAULT 'Karnataka',
    approximate_area_sq_meters  DOUBLE PRECISION,
    boundary_data               TEXT,
    gis_source                  VARCHAR(255),
    note                        TEXT,
    retrieved_at                TIMESTAMPTZ     NOT NULL DEFAULT now()
);

-- 5. Land Records (one row per data source per request)
CREATE TABLE land_records (
    id                          BIGSERIAL       PRIMARY KEY,
    land_request_id             BIGINT          NOT NULL REFERENCES land_requests(id) ON DELETE CASCADE,
    source_name                 VARCHAR(50)     NOT NULL,
    source_status               VARCHAR(50)     NOT NULL DEFAULT 'UNAVAILABLE',
    record_data                 TEXT,
    owner_summary               VARCHAR(500),
    khata_number                VARCHAR(100),
    land_classification         VARCHAR(255),
    extent_display              VARCHAR(255),
    sensitive_fields_redacted   BOOLEAN         NOT NULL DEFAULT TRUE,
    retrieved_at                TIMESTAMPTZ     NOT NULL DEFAULT now()
);
CREATE INDEX idx_land_records_request ON land_records (land_request_id);

-- 6. Processing Logs (audit trail for each step)
CREATE TABLE processing_logs (
    id                  BIGSERIAL       PRIMARY KEY,
    land_request_id     BIGINT          NOT NULL REFERENCES land_requests(id) ON DELETE CASCADE,
    step_name           VARCHAR(100)    NOT NULL,
    status              VARCHAR(50)     NOT NULL,
    message             TEXT,
    duration_ms         BIGINT,
    created_at          TIMESTAMPTZ     NOT NULL DEFAULT now()
);
CREATE INDEX idx_processing_logs_request ON processing_logs (land_request_id);
