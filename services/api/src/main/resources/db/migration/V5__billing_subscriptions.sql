create table organization_subscriptions (
    id uuid primary key,
    organization_id uuid not null unique references organizations(id),
    plan_id varchar(40) not null,
    status varchar(40) not null,
    renews_at timestamptz not null,
    updated_at timestamptz not null
);

create table billing_invoices (
    id uuid primary key,
    organization_id uuid not null references organizations(id),
    invoice_number varchar(60) not null unique,
    plan_id varchar(40) not null,
    amount_cents integer not null,
    status varchar(40) not null,
    issued_at timestamptz not null
);

create index idx_billing_invoices_org on billing_invoices(organization_id, issued_at desc);
