create table repository_architecture (
    id          uuid primary key,
    repository  varchar(255) not null,
    ref         varchar(64)  not null,
    graph_json  text         not null,
    node_count  integer      not null default 0,
    edge_count  integer      not null default 0,
    source_count integer     not null default 0,
    created_at  timestamptz  not null,
    constraint uq_repository_architecture unique (repository, ref)
);
