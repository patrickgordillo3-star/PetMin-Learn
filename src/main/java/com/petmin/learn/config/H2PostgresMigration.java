package com.petmin.learn.config;

import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Collectors;
import javax.sql.DataSource;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

@Component
@Profile("migrate-h2")
class H2PostgresMigration implements ApplicationRunner {
    private static final Logger log = LoggerFactory.getLogger(H2PostgresMigration.class);
    private static final String SOURCE_SCHEMA = "PUBLIC";
    private static final String TARGET_SCHEMA = "public";

    private final DataSource dataSource;
    private final Path sourceFile;
    private final String sourceUser;
    private final String sourcePassword;

    H2PostgresMigration(DataSource dataSource,
                        @Value("${H2_SOURCE_FILE:/migration/petminlearn.mv.db}") String sourceFile,
                        @Value("${H2_SOURCE_USER:sa}") String sourceUser,
                        @Value("${H2_SOURCE_PASSWORD:}") String sourcePassword) {
        this.dataSource = dataSource;
        this.sourceFile = Path.of(sourceFile).toAbsolutePath().normalize();
        this.sourceUser = sourceUser;
        this.sourcePassword = sourcePassword;
    }

    @Override
    public void run(ApplicationArguments args) throws SQLException {
        String filename = sourceFile.toString();
        if (!Files.isRegularFile(sourceFile) || !filename.endsWith(".mv.db") || filename.contains(";")) {
            throw new IllegalArgumentException("Se requiere una copia H2 .mv.db existente: " + sourceFile);
        }
        String h2Url = "jdbc:h2:file:" + filename.substring(0, filename.length() - ".mv.db".length())
                + ";IFEXISTS=TRUE;ACCESS_MODE_DATA=r";
        try (var source = DriverManager.getConnection(h2Url, sourceUser, sourcePassword);
             var target = dataSource.getConnection()) {
            if (!"PostgreSQL".equals(target.getMetaData().getDatabaseProductName())) {
                throw new IllegalStateException("La base de destino debe ser PostgreSQL.");
            }
            target.setAutoCommit(false);
            try {
                Map<String, Long> counts = migrate(source, target);
                target.commit();
                counts.forEach((table, rows) -> log.info("{}: {} filas copiadas y verificadas", table, rows));
            } catch (SQLException | RuntimeException failure) {
                target.rollback();
                throw failure;
            }
        }
    }

    private static Map<String, Long> migrate(Connection source, Connection target) throws SQLException {
        var sourceTables = tables(source, SOURCE_SCHEMA);
        var targetTables = tables(target, TARGET_SCHEMA);
        if (!sourceTables.containsKey("preguntas") || !targetTables.keySet().containsAll(sourceTables.keySet())) {
            throw new IllegalStateException("El esquema H2 no corresponde a una versión compatible de PetMin Learn.");
        }
        // Prevent concurrent imports or writes while checking and populating the destination.
        try (var statement = target.createStatement()) {
            String tableNames = targetTables.values().stream()
                    .map(table -> qualified(TARGET_SCHEMA, table)).collect(Collectors.joining(", "));
            statement.execute("LOCK TABLE " + tableNames + " IN SHARE ROW EXCLUSIVE MODE");
        }
        for (var table : targetTables.values()) {
            if (count(target, TARGET_SCHEMA, table) != 0) {
                throw new IllegalStateException("La base de destino ya contiene datos en " + table + ".");
            }
        }

        Map<String, Long> counts = new LinkedHashMap<>();
        for (var name : insertionOrder(target, sourceTables)) {
            String sourceTable = sourceTables.get(name);
            long rows = copyTable(source, target, sourceTable, targetTables.get(name));
            restartIdentities(source, target, sourceTable, targetTables.get(name));
            counts.put(name, rows);
        }
        return counts;
    }

    private static Map<String, String> tables(Connection connection, String schema) throws SQLException {
        Map<String, String> tables = new LinkedHashMap<>();
        try (var result = connection.getMetaData().getTables(null, schema, "%", new String[]{"TABLE", "BASE TABLE"})) {
            while (result.next()) {
                String table = result.getString("TABLE_NAME");
                tables.put(table.toLowerCase(Locale.ROOT), table);
            }
        }
        return tables;
    }

    private static List<String> insertionOrder(Connection target, Map<String, String> sourceTables)
            throws SQLException {
        Map<String, List<String>> dependencies = new LinkedHashMap<>();
        for (String table : sourceTables.keySet()) {
            List<String> parents = new ArrayList<>();
            try (var keys = target.getMetaData().getImportedKeys(null, TARGET_SCHEMA, table)) {
                while (keys.next()) {
                    String parent = keys.getString("PKTABLE_NAME");
                    if (sourceTables.containsKey(parent)) {
                        parents.add(parent);
                    }
                }
            }
            dependencies.put(table, parents);
        }
        List<String> ordered = new ArrayList<>();
        while (!dependencies.isEmpty()) {
            var ready = dependencies.entrySet().stream()
                    .filter(entry -> ordered.containsAll(entry.getValue())).map(Map.Entry::getKey).toList();
            if (ready.isEmpty()) {
                throw new IllegalStateException("Hay dependencias circulares entre las tablas de destino.");
            }
            ordered.addAll(ready);
            ready.forEach(dependencies::remove);
        }
        return ordered;
    }

    private static long copyTable(Connection source, Connection target, String sourceTable, String targetTable)
            throws SQLException {
        try (var read = source.createStatement();
             var rows = read.executeQuery("SELECT * FROM " + qualified(SOURCE_SCHEMA, sourceTable))) {
            if (!rows.next()) {
                return 0;
            }
            var metadata = rows.getMetaData();
            List<String> columns = new ArrayList<>();
            for (int index = 1; index <= metadata.getColumnCount(); index++) {
                columns.add(quote(metadata.getColumnName(index).toLowerCase(Locale.ROOT)));
            }
            String placeholders = String.join(", ", java.util.Collections.nCopies(columns.size(), "?"));
            String sql = "INSERT INTO " + qualified(TARGET_SCHEMA, targetTable)
                    + " (" + String.join(", ", columns) + ") VALUES (" + placeholders + ")";
            long copied = 0;
            try (var insert = target.prepareStatement(sql)) {
                do {
                    for (int index = 1; index <= columns.size(); index++) {
                        insert.setObject(index, readValue(rows, index, metadata.getColumnType(index)));
                    }
                    copied += insert.executeUpdate();
                } while (rows.next());
            }
            if (copied != count(source, SOURCE_SCHEMA, sourceTable)
                    || copied != count(target, TARGET_SCHEMA, targetTable)) {
                throw new IllegalStateException("El recuento no coincide en " + targetTable + ".");
            }
            return copied;
        }
    }

    private static Object readValue(ResultSet rows, int index, int type) throws SQLException {
        return switch (type) {
            case Types.CLOB, Types.NCLOB -> rows.getString(index);
            case Types.DATE -> rows.getObject(index, LocalDate.class);
            case Types.TIMESTAMP -> rows.getObject(index, LocalDateTime.class);
            case Types.TIMESTAMP_WITH_TIMEZONE -> rows.getObject(index, OffsetDateTime.class);
            default -> rows.getObject(index);
        };
    }

    private static void restartIdentities(Connection source, Connection target, String sourceTable, String targetTable)
            throws SQLException {
        String sql = """
                SELECT COLUMN_NAME, IDENTITY_BASE FROM INFORMATION_SCHEMA.COLUMNS
                WHERE TABLE_SCHEMA = ? AND TABLE_NAME = ? AND IS_IDENTITY = 'YES'
                """;
        try (var query = source.prepareStatement(sql); var ddl = target.createStatement()) {
            query.setString(1, SOURCE_SCHEMA);
            query.setString(2, sourceTable);
            try (var identities = query.executeQuery()) {
                while (identities.next()) {
                    String column = quote(identities.getString(1).toLowerCase(Locale.ROOT));
                    long sourceNext = identities.getLong(2);
                    String table = qualified(TARGET_SCHEMA, targetTable);
                    long next;
                    try (var max = ddl.executeQuery("SELECT COALESCE(MAX(" + column + "), 0) FROM " + table)) {
                        max.next();
                        next = Math.max(sourceNext, Math.addExact(max.getLong(1), 1));
                    }
                    ddl.execute("ALTER TABLE " + table + " ALTER COLUMN " + column + " RESTART WITH " + next);
                }
            }
        }
    }

    private static long count(Connection connection, String schema, String table) throws SQLException {
        try (var statement = connection.createStatement();
             var rows = statement.executeQuery("SELECT COUNT(*) FROM " + qualified(schema, table))) {
            rows.next();
            return rows.getLong(1);
        }
    }

    private static String qualified(String schema, String table) {
        return quote(schema) + "." + quote(table);
    }

    private static String quote(String name) {
        return "\"" + name.replace("\"", "\"\"") + "\"";
    }
}
