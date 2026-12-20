create table if not exists feeds (
    id integer primary key,
    name text not null,
    url text not null,
    enabled integer not null default 1 check (enabled in (0, 1)),
    request_timeout_seconds integer not null default 10 check (request_timeout_seconds > 0)
);

create table if not exists entries (
    id integer primary key autoincrement,
    external_id text not null,
    published_at integer not null,
    feed_id integer not null references feeds (id),
    title text not null,
    link text not null,
    unique (external_id, feed_id)
);

create index if not exists entries_published_at_idx on entries (published_at desc);

create table if not exists entry_contents (
    entry_id integer primary key references entries (id) on delete cascade,
    body text not null,
    body_content_type text
);

create table if not exists briefs (
    published_at integer not null,
    body text not null,
    last_entry_id integer not null references entries (id)
);

create index if not exists briefs_published_at_idx on briefs (published_at desc);
