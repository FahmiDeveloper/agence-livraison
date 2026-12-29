-- ============================================================================
-- ColisFlow - Schéma PostgreSQL complet pour Agence de Livraison
-- Version: V1__init_schema.sql
-- ============================================================================

-- 1. Utilisateurs & Rôles (ADMIN, AGENT, LIVREUR, CLIENT)
CREATE TABLE users (
    id                  BIGSERIAL PRIMARY KEY,
    email               VARCHAR(150) NOT NULL UNIQUE,
    password_hash       VARCHAR(255) NOT NULL,
    full_name           VARCHAR(150) NOT NULL,
    phone               VARCHAR(30)  NOT NULL,
    role                VARCHAR(20)  NOT NULL CHECK (role IN ('ADMIN', 'AGENT', 'LIVREUR', 'CLIENT')),
    status              VARCHAR(20)  NOT NULL DEFAULT 'ACTIVE' CHECK (status IN ('PENDING', 'ACTIVE', 'REJECTED', 'SUSPENDED')),
    company_name        VARCHAR(150),
    tax_id              VARCHAR(80),
    rib                 VARCHAR(50),
    bank_name           VARCHAR(100),
    assigned_zone       VARCHAR(100),
    vehicle_info        VARCHAR(100),
    is_vip              BOOLEAN      NOT NULL DEFAULT FALSE,
    avatar_initials     VARCHAR(4),
    created_at          TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    updated_at          TIMESTAMPTZ  NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_users_role ON users(role);
CREATE INDEX idx_users_status ON users(status);
CREATE INDEX idx_users_email ON users(email);

-- 2. Adresses de ramassage (Pick-up) des clients expéditeurs
CREATE TABLE pickup_addresses (
    id                  BIGSERIAL PRIMARY KEY,
    client_id           BIGINT       NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    label               VARCHAR(100) NOT NULL,
    address             VARCHAR(255) NOT NULL,
    city_governorate    VARCHAR(100) NOT NULL,
    postal_code         VARCHAR(20),
    contact_name        VARCHAR(120),
    contact_phone       VARCHAR(30),
    is_default          BOOLEAN      NOT NULL DEFAULT FALSE,
    created_at          TIMESTAMPTZ  NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_pickup_addresses_client ON pickup_addresses(client_id);

-- 3. Zones / Gouvernorats & Grille tarifaire standard
CREATE TABLE zones (
    id                      BIGSERIAL PRIMARY KEY,
    name                    VARCHAR(100)  NOT NULL UNIQUE,
    region                  VARCHAR(80)   NOT NULL,
    standard_delivery_fee   NUMERIC(10,3) NOT NULL DEFAULT 7.000,
    standard_return_fee     NUMERIC(10,3) NOT NULL DEFAULT 3.000,
    estimated_hours         INTEGER       NOT NULL DEFAULT 24,
    active                  BOOLEAN       NOT NULL DEFAULT TRUE,
    created_at              TIMESTAMPTZ   NOT NULL DEFAULT NOW()
);

-- 4. Grilles tarifaires personnalisées pour clients VIP
CREATE TABLE client_custom_pricing (
    id              BIGSERIAL PRIMARY KEY,
    client_id       BIGINT        NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    zone_id         BIGINT        NOT NULL REFERENCES zones(id) ON DELETE CASCADE,
    delivery_fee    NUMERIC(10,3) NOT NULL,
    return_fee      NUMERIC(10,3) NOT NULL,
    created_at      TIMESTAMPTZ   NOT NULL DEFAULT NOW(),
    updated_at      TIMESTAMPTZ   NOT NULL DEFAULT NOW(),
    CONSTRAINT uq_client_zone_pricing UNIQUE (client_id, zone_id)
);

-- 5. Factures et bordereaux de paiement clients
CREATE TABLE invoices (
    id                      BIGSERIAL PRIMARY KEY,
    invoice_number          VARCHAR(40)   NOT NULL UNIQUE,
    client_id               BIGINT        NOT NULL REFERENCES users(id),
    created_by_id           BIGINT        NOT NULL REFERENCES users(id),
    period_start            DATE          NOT NULL,
    period_end              DATE          NOT NULL,
    total_delivered_count   INTEGER       NOT NULL DEFAULT 0,
    total_returned_count    INTEGER       NOT NULL DEFAULT 0,
    total_cod_collected     NUMERIC(12,3) NOT NULL DEFAULT 0.000,
    total_delivery_fees     NUMERIC(12,3) NOT NULL DEFAULT 0.000,
    total_return_fees       NUMERIC(12,3) NOT NULL DEFAULT 0.000,
    net_payable             NUMERIC(12,3) NOT NULL DEFAULT 0.000,
    status                  VARCHAR(20)   NOT NULL DEFAULT 'ISSUED' CHECK (status IN ('DRAFT', 'ISSUED', 'PAID')),
    paid_at                 TIMESTAMPTZ,
    payment_reference       VARCHAR(100),
    notes                   TEXT,
    created_at              TIMESTAMPTZ   NOT NULL DEFAULT NOW(),
    updated_at              TIMESTAMPTZ   NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_invoices_client ON invoices(client_id);
CREATE INDEX idx_invoices_status ON invoices(status);

-- 6. Rapprochements de caisse livreurs
CREATE TABLE cash_reconciliations (
    id                      BIGSERIAL PRIMARY KEY,
    reference               VARCHAR(40)   NOT NULL UNIQUE,
    courier_id              BIGINT        NOT NULL REFERENCES users(id),
    agent_id                BIGINT        NOT NULL REFERENCES users(id),
    reconciliation_date     DATE          NOT NULL,
    parcel_count            INTEGER       NOT NULL DEFAULT 0,
    expected_amount         NUMERIC(12,3) NOT NULL DEFAULT 0.000,
    remitted_amount         NUMERIC(12,3) NOT NULL DEFAULT 0.000,
    discrepancy_amount      NUMERIC(12,3) NOT NULL DEFAULT 0.000,
    status                  VARCHAR(20)   NOT NULL CHECK (status IN ('BALANCED', 'DISCREPANCY')),
    notes                   TEXT,
    created_at              TIMESTAMPTZ   NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_reconciliations_courier ON cash_reconciliations(courier_id);
CREATE INDEX idx_reconciliations_date ON cash_reconciliations(reconciliation_date);

-- 7. Demandes de ramassage (Pick-up)
CREATE TABLE pickup_requests (
    id                      BIGSERIAL PRIMARY KEY,
    code                    VARCHAR(40)  NOT NULL UNIQUE,
    client_id               BIGINT       NOT NULL REFERENCES users(id),
    pickup_address_id       BIGINT       REFERENCES pickup_addresses(id),
    assigned_courier_id     BIGINT       REFERENCES users(id),
    requested_date          DATE         NOT NULL,
    parcel_count            INTEGER      NOT NULL DEFAULT 0,
    notes                   TEXT,
    status                  VARCHAR(20)  NOT NULL DEFAULT 'PENDING' CHECK (status IN ('PENDING', 'ASSIGNED', 'COLLECTED', 'CANCELLED')),
    collected_at            TIMESTAMPTZ,
    created_at              TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    updated_at              TIMESTAMPTZ  NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_pickup_requests_client ON pickup_requests(client_id);
CREATE INDEX idx_pickup_requests_status ON pickup_requests(status);
CREATE INDEX idx_pickup_requests_courier ON pickup_requests(assigned_courier_id);

-- 8. Colis (Table centrale du workflow)
CREATE TABLE parcels (
    id                      BIGSERIAL PRIMARY KEY,
    tracking_code           VARCHAR(40)   NOT NULL UNIQUE,
    client_id               BIGINT        NOT NULL REFERENCES users(id),
    courier_id              BIGINT        REFERENCES users(id),
    pickup_address_id       BIGINT        REFERENCES pickup_addresses(id),
    zone_id                 BIGINT        NOT NULL REFERENCES zones(id),
    city_governorate        VARCHAR(100)  NOT NULL,
    recipient_name          VARCHAR(150)  NOT NULL,
    recipient_phone         VARCHAR(30)   NOT NULL,
    recipient_alt_phone     VARCHAR(30),
    delivery_address        VARCHAR(255)  NOT NULL,
    cod_amount              NUMERIC(10,3) NOT NULL DEFAULT 0.000,
    delivery_fee            NUMERIC(10,3) NOT NULL DEFAULT 7.000,
    return_fee              NUMERIC(10,3) NOT NULL DEFAULT 3.000,
    net_amount              NUMERIC(10,3) NOT NULL DEFAULT 0.000,
    weight_kg               NUMERIC(6,2)  NOT NULL DEFAULT 1.00,
    description             VARCHAR(255),
    is_fragile              BOOLEAN       NOT NULL DEFAULT FALSE,
    is_openable             BOOLEAN       NOT NULL DEFAULT FALSE,
    notes                   TEXT,
    status                  VARCHAR(30)   NOT NULL DEFAULT 'EN_ATTENTE' CHECK (status IN (
        'EN_ATTENTE',
        'RAMASSE',
        'AU_DEPOT',
        'EN_COURS_LIVRAISON',
        'REPORTE',
        'INJOIGNABLE',
        'LIVRE',
        'RETOUR_EN_COURS',
        'RETOURNE_EXPEDITEUR',
        'PAYE'
    )),
    rescheduled_date        DATE,
    failure_reason          VARCHAR(255),
    attempt_count           INTEGER       NOT NULL DEFAULT 0,
    batch_code              VARCHAR(60),
    picked_up_at            TIMESTAMPTZ,
    received_at_hub_at      TIMESTAMPTZ,
    assigned_at             TIMESTAMPTZ,
    delivered_at            TIMESTAMPTZ,
    returned_at             TIMESTAMPTZ,
    paid_at                 TIMESTAMPTZ,
    invoice_id              BIGINT        REFERENCES invoices(id),
    reconciliation_id       BIGINT        REFERENCES cash_reconciliations(id),
    created_at              TIMESTAMPTZ   NOT NULL DEFAULT NOW(),
    updated_at              TIMESTAMPTZ   NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_parcels_tracking ON parcels(tracking_code);
CREATE INDEX idx_parcels_client ON parcels(client_id);
CREATE INDEX idx_parcels_courier ON parcels(courier_id);
CREATE INDEX idx_parcels_status ON parcels(status);
CREATE INDEX idx_parcels_zone ON parcels(zone_id);
CREATE INDEX idx_parcels_created ON parcels(created_at DESC);
CREATE INDEX idx_parcels_invoice ON parcels(invoice_id);
CREATE INDEX idx_parcels_reconciliation ON parcels(reconciliation_id);

-- 9. Historique horodaté des changements de statut d'un colis
CREATE TABLE parcel_status_history (
    id                  BIGSERIAL PRIMARY KEY,
    parcel_id           BIGINT       NOT NULL REFERENCES parcels(id) ON DELETE CASCADE,
    previous_status     VARCHAR(30),
    new_status          VARCHAR(30)  NOT NULL,
    actor_id            BIGINT       REFERENCES users(id),
    actor_name          VARCHAR(150) NOT NULL,
    actor_role          VARCHAR(20)  NOT NULL,
    note                TEXT,
    reason              VARCHAR(255),
    rescheduled_date    DATE,
    location            VARCHAR(150),
    created_at          TIMESTAMPTZ  NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_parcel_history_parcel ON parcel_status_history(parcel_id, created_at ASC);

-- 10. Journal d'audit global (sécurité & traçabilité)
CREATE TABLE audit_logs (
    id              BIGSERIAL PRIMARY KEY,
    actor_id        BIGINT,
    actor_email     VARCHAR(150),
    actor_role      VARCHAR(20),
    action          VARCHAR(80)  NOT NULL,
    entity_type     VARCHAR(60)  NOT NULL,
    entity_id       VARCHAR(60),
    details         TEXT,
    created_at      TIMESTAMPTZ  NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_audit_logs_created ON audit_logs(created_at DESC);
CREATE INDEX idx_audit_logs_entity ON audit_logs(entity_type, entity_id);
