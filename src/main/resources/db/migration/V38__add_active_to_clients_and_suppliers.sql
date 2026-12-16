-- Master data is deactivated, never deleted: an inactive client or supplier keeps its history but takes no new
-- projects or expenses. Everything that exists today stays active.
alter table clients add column active boolean not null default true;
alter table suppliers add column active boolean not null default true;
