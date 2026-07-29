alter table analysis
    add column publish_comment boolean not null default false,
    add column comment_url     varchar(512);
