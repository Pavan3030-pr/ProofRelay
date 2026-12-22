package com.proofrelay.web;

import javax.sql.DataSource;
import java.sql.SQLException;
import org.springframework.stereotype.Service;

/** Bounded database probe; the HTTP response never exposes connection or exception details. */
@Service
public final class DatabaseReadiness {
    private final DataSource dataSource;

    public DatabaseReadiness(DataSource dataSource) {
        this.dataSource = dataSource;
    }

    public boolean ready() {
        try (var connection = dataSource.getConnection();
             var statement = connection.prepareStatement("select 1")) {
            statement.setQueryTimeout(2);
            try (var result = statement.executeQuery()) {
                return result.next() && result.getInt(1) == 1;
            }
        } catch (SQLException exception) {
            return false;
        }
    }
}
