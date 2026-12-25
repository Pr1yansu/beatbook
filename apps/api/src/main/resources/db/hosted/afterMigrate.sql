-- The PINs of the demo people are in the README, so everybody can be them.
update organization set shared = true
where not shared and id in (
    'a0000000-0000-0000-0000-000000000001',
    'b0000000-0000-0000-0000-000000000001',
    'd0000000-0000-0000-0000-000000000001',
    '90000000-0000-0000-0000-000000000001'
);
