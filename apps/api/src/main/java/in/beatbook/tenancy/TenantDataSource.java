package in.beatbook.tenancy;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.UUID;

import javax.sql.DataSource;

import org.springframework.jdbc.datasource.DelegatingDataSource;

/**
 * Tells Postgres which organisation is asking, every time a connection is borrowed.
 *
 * <p>The value is always written, even when there is no organisation. Pooled
 * connections are reused, and skipping it would leave the previous caller's value behind.
 */
class TenantDataSource extends DelegatingDataSource {

    TenantDataSource(DataSource pool) {
        super(pool);
    }

    @Override
    public Connection getConnection() throws SQLException {
        Connection connection = super.getConnection();
        try (var statement = connection.prepareStatement("select set_config('app.org_id', ?, false)")) {
            statement.setString(1, TenantContext.current().map(UUID::toString).orElse(""));
            statement.execute();
            return connection;
        } catch (SQLException e) {
            connection.close();
            throw e;
        }
    }
}
