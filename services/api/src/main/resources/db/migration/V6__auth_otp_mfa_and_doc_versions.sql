alter table users
    add column if not exists email_verified boolean not null default false,
    add column if not exists mobile_verified boolean not null default false,
    add column if not exists mfa_enabled boolean not null default false,
    add column if not exists otp_code_hash varchar(128),
    add column if not exists otp_expires_at timestamptz,
    add column if not exists reset_token_hash varchar(128),
    add column if not exists reset_token_expires_at timestamptz;

create table if not exists document_versions (
    id uuid primary key,
    document_id uuid not null references documents(id) on delete cascade,
    version_number integer not null,
    storage_key varchar(900) not null,
    checksum_sha256 varchar(64) not null,
    size_bytes bigint not null,
    uploaded_by uuid not null references users(id),
    created_at timestamptz not null
);

create index if not exists idx_document_versions_doc on document_versions(document_id, version_number desc);

create table if not exists admin_banners (
    id uuid primary key,
    organization_id uuid references organizations(id),
    title varchar(200) not null,
    message text not null,
    active boolean not null default true,
    created_at timestamptz not null
);
