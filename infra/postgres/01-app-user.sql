-- The user the API connects as. It owns no tables, so row-level security applies to it.
create role beatbook_app login password 'local-app';
