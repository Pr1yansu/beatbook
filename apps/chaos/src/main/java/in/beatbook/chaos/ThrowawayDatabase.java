package in.beatbook.chaos;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.regex.Pattern;

/** The lab's own database. It is wiped before every run, so nothing but the lab may use it. */
class ThrowawayDatabase {

    static final String OWNER = "beatbook_owner";
    static final String OWNER_PASSWORD = "local-owner";

    private static final Pattern ALLOWED =
            Pattern.compile("jdbc:postgresql://(localhost|127\\.0\\.0\\.1)(:\\d+)?/beatbook_chaos");

    private final String url;

    ThrowawayDatabase(String url) {
        if (!ALLOWED.matcher(url).matches()) {
            throw new IllegalArgumentException(
                    "The lab wipes its database, so it only accepts one called beatbook_chaos on this computer");
        }
        this.url = url;
    }

    Connection connect() throws SQLException {
        return DriverManager.getConnection(url, OWNER, OWNER_PASSWORD);
    }

    void empty() throws SQLException {
        try (var connection = connect(); var statement = connection.createStatement()) {
            statement.execute("drop schema public cascade");
            statement.execute("create schema public");
            statement.execute("grant usage on schema public to public");
        }
    }
}
