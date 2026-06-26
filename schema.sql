CREATE TABLE IF NOT EXISTS users (
    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    name VARCHAR(255) NOT NULL,
    email VARCHAR(255) NOT NULL UNIQUE,
    password VARCHAR(255) NOT NULL,
    role VARCHAR(50) NOT NULL CHECK ( role IN ( 'CLIENT', 'FREELANCER', 'ADMIN' ) ),
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    preferred_language VARCHAR(50) NOT NULL CHECK ( preferred_language IN ( 'EN', 'RU' ) ),
    is_active BOOLEAN NOT NULL DEFAULT True
);

CREATE TABLE IF NOT EXISTS client_jobs (
    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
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

CREATE TABLE IF NOT EXISTS job_applications (
    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    job_id BIGINT NOT NULL,
    freelancer_id BIGINT NOT NULL,
    cover_letter TEXT,
    proposed_price NUMERIC(15, 2) NOT NULL,
    status VARCHAR(50) NOT NULL CHECK ( status IN ( 'PENDING', 'ACCEPTED', 'REJECTED' ) ),
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT fk_job_application_job
        FOREIGN KEY (job_id) REFERENCES client_jobs(id) ON DELETE CASCADE,
    CONSTRAINT fk_job_application_applicant
        FOREIGN KEY (freelancer_id) REFERENCES users(id) ON DELETE CASCADE
);

CREATE TABLE IF NOT EXISTS freelance_offers (
    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    title VARCHAR(255) NOT NULL,
    description TEXT NOT NULL,
    freelancer_id BIGINT NOT NULL,
    hourly_rate NUMERIC(15, 2) NOT NULL,
    status VARCHAR(50) NOT NULL CHECK ( status IN ( 'ACTIVE', 'PAUSED', 'ARCHIVED' ) ),
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    language VARCHAR(50) NOT NULL CHECK ( language IN ( 'EN', 'RU' ) ),

    CONSTRAINT fk_freelance_offer_author
        FOREIGN KEY (freelancer_id) REFERENCES users(id) ON DELETE CASCADE
);

CREATE TABLE IF NOT EXISTS offer_orders (
    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    offer_id BIGINT NOT NULL,
    client_id BIGINT NOT NULL,
    estimated_hours INTEGER NOT NULL,
    status VARCHAR(50) NOT NULL CHECK ( status IN ( 'PENDING', 'ACCEPTED', 'REJECTED' ) ),
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT fk_service_order_service
        FOREIGN KEY (offer_id) REFERENCES freelance_offers(id) ON DELETE CASCADE,
    CONSTRAINT fk_service_order_client
        FOREIGN KEY (client_id) REFERENCES users(id) ON DELETE CASCADE
);

CREATE TABLE contracts (
    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    source_type VARCHAR(50) NOT NULL CHECK ( source_type IN ( 'APPLICATION', 'ORDER' ) ),
    source_id BIGINT NOT NULL,
    client_id BIGINT NOT NULL,
    freelancer_id BIGINT NOT NULL,
    agreed_price NUMERIC(15, 2) NOT NULL,
    status VARCHAR(50) NOT NULL CHECK ( status IN ( 'IN_PROGRESS' , 'COMPLETED', 'CANCELLED' ) ),
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT uq_contract_source
        UNIQUE (source_type, source_id),
    CONSTRAINT fk_contract_client
        FOREIGN KEY (client_id) REFERENCES users(id) ON DELETE CASCADE,
    CONSTRAINT fk_contract_freelancer
        FOREIGN KEY (freelancer_id) REFERENCES users(id) ON DELETE CASCADE
);

CREATE TABLE IF NOT EXISTS wallets (
    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    user_id BIGINT UNIQUE,
    card_number VARCHAR(16) NOT NULL UNIQUE,
    balance NUMERIC(15, 2) NOT NULL DEFAULT 0 CHECK ( balance >= 0 ),
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT fk_wallet_user
        FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE SET NULL
);

CREATE SEQUENCE IF NOT EXISTS wallet_card_number_seq
    START WITH 1
    INCREMENT BY 1;