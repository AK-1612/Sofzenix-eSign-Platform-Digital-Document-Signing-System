create table templates (
    id uuid primary key,
    organization_id uuid not null references organizations(id),
    created_by uuid not null references users(id),
    name varchar(300) not null,
    description text,
    category varchar(100),
    status varchar(40) not null,
    created_at timestamptz not null,
    updated_at timestamptz not null
);

create index idx_templates_organization on templates(organization_id, status);
