create table api_keys (
    id uuid primary key,
    organization_id uuid not null references organizations(id),
    created_by uuid not null references users(id),
    name varchar(200) not null,
    key_hash varchar(64) not null unique,
    key_prefix varchar(40) not null,
    active boolean not null default true,
    created_at timestamptz not null
);

create index idx_api_keys_organization on api_keys(organization_id);

create table webhook_subscriptions (
    id uuid primary key,
    organization_id uuid not null references organizations(id),
    created_by uuid not null references users(id),
    target_url varchar(2000) not null,
    events text not null,
    secret_key_hash varchar(64) not null,
    secret_key_prefix varchar(40) not null,
    active boolean not null default true,
    created_at timestamptz not null
);

create index idx_webhook_subscriptions_organization on webhook_subscriptions(organization_id);
