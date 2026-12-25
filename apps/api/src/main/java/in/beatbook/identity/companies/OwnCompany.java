package in.beatbook.identity.companies;

import in.beatbook.shared.RefusedException;

import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/** Row-level security leaves only one company to see and to change here: the one of whoever is signed in. */
@Component
public class OwnCompany {

    private final JdbcClient jdbc;

    OwnCompany(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    @Transactional
    void rename(String name) {
        checkIsNoDemo();
        jdbc.sql("update organization set name = :name").param("name", name.strip()).update();
    }

    /** For what one visitor of the demo could spoil for the next. */
    public void checkIsNoDemo() {
        if (jdbc.sql("select shared from organization").query(Boolean.class).single()) {
            throw new RefusedException("Everybody shares this demo, so its name and its people stay as they are.");
        }
    }
}
