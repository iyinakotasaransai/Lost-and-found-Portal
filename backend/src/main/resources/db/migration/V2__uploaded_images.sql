CREATE TABLE IF NOT EXISTS uploaded_images (
    filename VARCHAR(120) PRIMARY KEY,
    content_type VARCHAR(100) NOT NULL,
    data BYTEA NOT NULL,
    created_at TIMESTAMP(6)
);
