CREATE TABLE IF NOT EXISTS users (
    id BIGINT GENERATED ALWAYS AS IDENTITY UNIQUE,
    name VARCHAR(255) NOT NULL,
    email VARCHAR(255) NOT NULL UNIQUE,
    password VARCHAR(255) NOT NULL,
    role VARCHAR(50) NOT NULL CHECK ( role IN ( 'CLIENT', 'FREELANCER', 'ADMIN' ) ),
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    preferred_language VARCHAR(50) NOT NULL CHECK ( preferred_language IN ( 'EN', 'RU' ) ),
    is_active BOOLEAN NOT NULL DEFAULT True
);

CREATE TABLE IF NOT EXISTS freelance_services (
    id BIGINT GENERATED ALWAYS AS IDENTITY UNIQUE,
    title VARCHAR(255) NOT NULL,
    description TEXT NOT NULL,
    freelancer_id BIGINT NOT NULL,
    hourly_rate NUMERIC(15, 2) NOT NULL,
    status VARCHAR(50) NOT NULL CHECK ( status IN ( 'ACTIVE', 'PAUSED', 'ARCHIVED' ) ),
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    language VARCHAR(50) NOT NULL CHECK ( language IN ( 'EN', 'RU' ) ),

    CONSTRAINT fk_freelance_service_author
        FOREIGN KEY (freelancer_id) REFERENCES users(id) ON DELETE CASCADE
);

CREATE TABLE IF NOT EXISTS client_jobs (
    id BIGINT GENERATED ALWAYS AS IDENTITY UNIQUE,
    title VARCHAR(255) NOT NULL,
    description TEXT NOT NULL,
    client_id BIGINT NOT NULL,
    job_type VARCHAR(50) NOT NULL CHECK ( job_type IN ( 'FIXED_PRICE', 'HOURLY_RATE' ) ),
    experience_level VARCHAR(50) NOT NULL CHECK ( experience_level IN ('ENTRY_LEVEL', 'INTERMEDIATE', 'EXPERT') ),
    budget NUMERIC(15, 2) NOT NULL,
    status VARCHAR(50) NOT NULL CHECK ( status IN ( 'OPEN', 'IN_PROGRESS', 'COMPLETED', 'CANCELLED' ) ),
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    language VARCHAR(50) NOT NULL CHECK ( language IN ( 'EN', 'RU' ) ),

    CONSTRAINT fk_client_job_author
        FOREIGN KEY (client_id) REFERENCES users(id) ON DELETE CASCADE
);

