-- A bank account or partner is deactivated, never deleted: it keeps its history but takes no new movements or
-- contributions. Everything that exists today stays active.
alter table bank_accounts add column active boolean not null default true;
alter table partners add column active boolean not null default true;
