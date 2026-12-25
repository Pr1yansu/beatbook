-- The demo used to be four companies. Now it is one, and every other company here is a real one.
-- This removes Nashik Traders, Konkan Foods and the demo's own Beatbook with all they had.
create temporary table gone on commit drop as
select id from organization where id in (
    'b0000000-0000-0000-0000-000000000001',
    'd0000000-0000-0000-0000-000000000001',
    '90000000-0000-0000-0000-000000000001'
);

-- The triggers that write the change log wait for the end of a transaction. By then there is no company to write for.
set constraints all immediate;

delete from notification where org_id in (select id from gone);
delete from message where org_id in (select id from gone);
delete from whatsapp_account where org_id in (select id from gone);
delete from sync_conflict where org_id in (select id from gone);
delete from sync_operation where org_id in (select id from gone);
delete from phone_sync where org_id in (select id from gone);
delete from order_line where org_id in (select id from gone);
delete from sales_order where org_id in (select id from gone);
delete from visit where org_id in (select id from gone);
delete from route_stop where org_id in (select id from gone);
delete from product where org_id in (select id from gone);
delete from lead_stage_change where org_id in (select id from gone);
delete from lead where org_id in (select id from gone);
delete from customer where org_id in (select id from gone);
delete from social_account where org_id in (select id from gone);
delete from refresh_token where org_id in (select id from gone);
delete from app_user where org_id in (select id from gone);
delete from change_log where org_id in (select id from gone);
delete from change_counter where org_id in (select id from gone);
delete from organization where id in (select id from gone);
