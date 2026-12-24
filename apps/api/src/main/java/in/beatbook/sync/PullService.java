package in.beatbook.sync;

import java.sql.Timestamp;
import java.time.Clock;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

import in.beatbook.identity.CurrentUser;

import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
class PullService {

    private static final int PAGE_SIZE = 500;

    private final JdbcClient jdbc;
    private final RecordLookup records;
    private final Clock clock;

    PullService(JdbcClient jdbc, RecordLookup records, Clock clock) {
        this.jdbc = jdbc;
        this.records = records;
        this.clock = clock;
    }

    /** Everything that changed after {@code cursor}, oldest change first. Start with 0 to get it all. */
    @Transactional
    Pulled after(long cursor, CurrentUser rep) {
        List<Entry> entries = jdbc.sql("""
                        select type, record_id, number from change_log
                        where org_id = current_org() and number > ? order by number limit ?""")
                .params(cursor, PAGE_SIZE + 1)
                .query((row, number) -> new Entry(row.getString("type"), row.getObject("record_id", UUID.class),
                        row.getLong("number")))
                .list();
        boolean hasMore = entries.size() > PAGE_SIZE;
        List<Entry> page = hasMore ? entries.subList(0, PAGE_SIZE) : entries;

        Map<UUID, Object> found = new HashMap<>();
        page.stream()
                .collect(Collectors.groupingBy(Entry::type, Collectors.mapping(Entry::recordId, Collectors.toList())))
                .forEach((type, ids) -> found.putAll(records.findAll(type, ids, rep)));

        if (!hasMore) {
            rememberSync(rep);
        }
        return new Pulled(
                page.stream().map(entry -> new Change(entry.type(), entry.recordId(), found.get(entry.recordId()))).toList(),
                page.isEmpty() ? cursor : page.getLast().number(),
                hasMore);
    }

    private void rememberSync(CurrentUser rep) {
        jdbc.sql("""
                        insert into phone_sync (org_id, rep_id, synced_at) values (current_org(), ?, ?)
                        on conflict (org_id, rep_id) do update set synced_at = excluded.synced_at""")
                .params(rep.id(), Timestamp.from(clock.instant()))
                .update();
    }

    private record Entry(String type, UUID recordId, long number) {
    }

    /** {@code record} is null when the phone should delete its copy. */
    record Change(String type, UUID id, Object record) {
    }

    record Pulled(List<Change> changes, long cursor, boolean hasMore) {
    }
}
