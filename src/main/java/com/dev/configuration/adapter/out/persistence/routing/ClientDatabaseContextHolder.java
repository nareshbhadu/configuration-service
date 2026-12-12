package com.dev.configuration.adapter.out.persistence.routing;

public final class ClientDatabaseContextHolder {

    private static final ThreadLocal<DatabaseConnection> CONTEXT = new ThreadLocal<>();

    private ClientDatabaseContextHolder() {
    }

    public static void set(DatabaseConnection connection) {
        if (connection == null) {
            CONTEXT.remove();
        } else {
            CONTEXT.set(connection);
        }
    }

    public static DatabaseConnection get() {
        DatabaseConnection connection = CONTEXT.get();
        return connection != null ? connection : DatabaseConnection.WRITE;
    }

    public static void clear() {
        CONTEXT.remove();
    }
}
