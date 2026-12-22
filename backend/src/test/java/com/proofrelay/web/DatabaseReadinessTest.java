package com.proofrelay.web;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class DatabaseReadinessTest {
    @Test void currentDatabaseResponseIsRequiredAndResourcesClose() throws Exception {
        var source=mock(DataSource.class);
        var connection=mock(Connection.class);
        var statement=mock(PreparedStatement.class);
        var result=mock(ResultSet.class);
        when(source.getConnection()).thenReturn(connection);
        when(connection.prepareStatement("select 1")).thenReturn(statement);
        when(statement.executeQuery()).thenReturn(result);
        when(result.next()).thenReturn(true);
        when(result.getInt(1)).thenReturn(1);
        assertTrue(new DatabaseReadiness(source).ready());
        verify(statement).setQueryTimeout(2);
        verify(result).close();
        verify(statement).close();
        verify(connection).close();
    }

    @Test void databaseFailureIsSanitizedAndReturnsUnavailable() throws Exception {
        var source=mock(DataSource.class);
        when(source.getConnection()).thenThrow(new SQLException("synthetic sensitive connection detail"));
        var response=new FoundationController(new DatabaseReadiness(source)).ready();
        assertEquals(503,response.getStatusCode().value());
        assertEquals(java.util.Map.of("status","DOWN"),response.getBody());
        assertEquals("no-store",response.getHeaders().getCacheControl());
    }
}
