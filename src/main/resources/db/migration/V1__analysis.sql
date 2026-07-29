create table analysis (
    id                     uuid primary key,
    repository             varchar(255) not null,
    pull_request_number    integer      not null,
    status                 varchar(32)  not null,
    title                  varchar(1024),
    base_sha               varchar(64),
    head_sha               varchar(64),
    summary                text,
    deployment_risk        varchar(16),
    risk_rationale         text,
    report_json            text,
    structural_facts_json  text,
    coverage_json          text,
    changed_file_count     integer      not null default 0,
    included_file_count    integer      not null default 0,
    dropped_file_count     integer      not null default 0,
    estimated_prompt_tokens integer     not null default 0,
    last_error             varchar(1024),
    created_at             timestamptz  not null,
    completed_at           timestamptz
);

create index idx_analysis_repository_pr on analysis (repository, pull_request_number);
create index idx_analysis_status on analysis (status);
