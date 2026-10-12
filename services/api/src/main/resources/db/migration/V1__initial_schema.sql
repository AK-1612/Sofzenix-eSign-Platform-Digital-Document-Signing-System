create table organizations (
    id uuid primary key,
    name varchar(200) not null,
    status varchar(40) not null,
    created_at timestamptz not null
);

create table users (
    id uuid primary key,
    organization_id uuid references organizations(id),
    full_name varchar(200) not null,
    email varchar(320) not null unique,
    mobile varchar(40),
    password_hash varchar(200) not null,
    role varchar(60) not null,
    status varchar(40) not null,
    created_at timestamptz not null
);

create table documents (
    id uuid primary key,
    organization_id uuid not null references organizations(id),
    owner_id uuid not null references users(id),
    file_name varchar(500) not null,
    content_type varchar(120) not null,
    storage_key varchar(900) not null,
    checksum_sha256 varchar(64) not null,
    size_bytes bigint not null,
    status varchar(60) not null,
    version integer not null,
    uploaded_at timestamptz not null
);

create table signature_requests (
    id uuid primary key,
    organization_id uuid not null references organizations(id),
    document_id uuid not null references documents(id),
    created_by uuid not null references users(id),
    signing_mode varchar(40) not null,
    status varchar(60) not null,
    expires_at timestamptz,
    created_at timestamptz not null
);

create table signature_recipients (
    id uuid primary key,
    request_id uuid not null references signature_requests(id),
    name varchar(200) not null,
    email varchar(320) not null,
    signing_order integer not null,
    status varchar(60) not null,
    signed_at timestamptz
);

create table signing_session_tokens (
    id uuid primary key,
    recipient_id uuid not null references signature_recipients(id),
    token_hash varchar(64) not null unique,
    expires_at timestamptz,
    used_at timestamptz,
    created_at timestamptz not null
);

create table audit_events (
    id uuid primary key,
    organization_id uuid references organizations(id),
    actor_id uuid references users(id),
    event_type varchar(80) not null,
    resource_type varchar(80) not null,
    resource_id uuid,
    ip_address varchar(80),
    user_agent text,
    event_hash varchar(128),
    previous_event_hash varchar(128),
    created_at timestamptz not null
);

create index idx_documents_organization_status on documents(organization_id, status);
create index idx_signature_requests_document on signature_requests(document_id);
create index idx_signature_recipients_request on signature_recipients(request_id);
create index idx_signing_session_tokens_recipient on signing_session_tokens(recipient_id);
create index idx_audit_events_resource on audit_events(resource_type, resource_id);
