-- Something behind the bell when the demo is opened for the first time.
insert into notification (id, org_id, person_id, kind, title, body, record_id, on_phone, created_at)
select n.id::uuid, u.org_id, u.id, n.kind, n.title, n.body, n.record_id::uuid, u.role = 'REP', now() - n.ago::interval
from (values
    ('a1000000-0000-0000-0000-000000000001', '9822055520', 'SHOP_REPLIED', 'Sharma Kirana Store replied on WhatsApp',
     'Please send before 10 am.', 'c0000000-0000-0000-0000-000000000001', '2 hours'),
    ('a1000000-0000-0000-0000-000000000002', '9822055510', 'LEAD_WON', 'Magarpatta Mart is now a customer',
     'Sneha Deshmukh won this lead.', 'd0000000-0000-0000-0000-000000000008', '5 days'),
    ('a1000000-0000-0000-0000-000000000003', '9822055540', 'LEAD_GIVEN', 'New lead: Green Basket',
     'Meera Joshi gave you this lead.', 'd0000000-0000-0000-0000-000000000001', '3 hours')
) as n (id, phone, kind, title, body, record_id, ago)
join app_user u on u.phone = n.phone
on conflict do nothing;
