package server.ash_db;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

public class AshDbSql {
    public sealed interface Statement permits CreateDatabase, CreateTable, ListDatabases, Insert, Select, Delete {}

    public record CreateDatabase(String db) implements Statement {}
    public record ListDatabases() implements Statement {}
    public record CreateTable(String table, List<Column> columns) implements Statement {}
    public record Insert(String table, List<Object> values)       implements Statement {}
    public record Select(String table, List<String> columns, Condition where) implements Statement {}
    public record Delete(String table, Condition where)           implements Statement {}

    public record Column(String name, ColumnType type) {}
    public enum ColumnType { INT, TEXT }
    public record Condition(String column, String operator, Object value) {}


    public static List<String> load_sql_file(String path) throws IOException {
        StringBuilder sql = new StringBuilder();

        for (String line : Files.readAllLines(Path.of(path))) {
            int comment = line.indexOf("--");
            if (comment >= 0) {
                line = line.substring(0, comment);
            }
            sql.append(line).append(' ');
        }

        List<String> statements = new ArrayList<>();
        for (String stmt: sql.toString().split(";")) {
            stmt = stmt.trim().replaceAll("\\s+", " ");
            if (!stmt.isEmpty()) {
                statements.add(stmt);
            }
        }

        return statements;
    }

    public static CreateTable createTableParser(List<String> tokens) {
        if (tokens.size() < 7) {
            throw new IllegalArgumentException("Instruction incomplète, attendu : CREATE TABLE nom (colonne TYPE, ...)");
        }
        if (!tokens.get(1).equalsIgnoreCase("TABLE")) {
            throw new IllegalArgumentException("Attendu TABLE après CREATE, trouvé : " + tokens.get(1));
        }
        if (!tokens.get(3).equals("(")) {
            throw new IllegalArgumentException("Attendu ( après le nom de la table, trouvé : " + tokens.get(3));
        }

        List<Column> columns = new ArrayList<>();
        int i = 4;

        while (true) {
            if (i + 2 >= tokens.size()) {
                throw new IllegalArgumentException("Colonne incomplète ou ) manquante");
            }

            String name = tokens.get(i);
            String type = tokens.get(i + 1);
            String next = tokens.get(i + 2);

            for (Column c : columns) {
                if (c.name().equalsIgnoreCase(name)) {
                    throw new IllegalArgumentException("Colonne en double : " + name);
                }
            }

            ColumnType columnType;
            try {
                columnType = ColumnType.valueOf(type.toUpperCase());
            } catch (IllegalArgumentException e) {
                throw new IllegalArgumentException("Type inconnu : " + type + " (types possibles : INT, TEXT)");
            }

            columns.add(new Column(name, columnType));

            if (next.equals(")")) {
                break;
            }
            if (!next.equals(",")) {
                throw new IllegalArgumentException("Attendu , ou ) après la colonne " + name + ", trouvé : " + next);
            }
            i += 3;
        }

        if (i + 3 < tokens.size()) {
            throw new IllegalArgumentException("Texte en trop après ) : " + tokens.get(i + 3));
        }

        return new CreateTable(tokens.get(2), columns);
    }

    public static CreateDatabase createDatabaseParser(List<String> tokens) {
        if (tokens.size() < 3) {
            throw new IllegalArgumentException("Instruction incomplète, attendu : CREATE DATABASE nom");
        }
        if (!tokens.get(1).equalsIgnoreCase("DATABASE")) {
            throw new IllegalArgumentException("Attendu DATABASE après CREATE, trouvé : " + tokens.get(1));
        }
        if (tokens.size() > 3) {
            throw new IllegalArgumentException("Texte en trop après le nom de la database : " + tokens.get(3));
        }

        return new CreateDatabase(tokens.get(2));
    }

    // LIST DATABASE   (ou LIST DATABASES)
    public static ListDatabases listParser(List<String> tokens) {
        if (tokens.size() < 2) {
            throw new IllegalArgumentException("Instruction incomplète, attendu : LIST DATABASE");
        }
        String what = tokens.get(1).toUpperCase();
        if (!what.equals("DATABASE") && !what.equals("DATABASES")) {
            throw new IllegalArgumentException("Attendu DATABASE après LIST, trouvé : " + tokens.get(1));
        }
        if (tokens.size() > 2) {
            throw new IllegalArgumentException("Texte en trop après LIST DATABASE : " + tokens.get(2));
        }

        return new ListDatabases();
    }

    public static List<Statement> sql_paser(List<String> stmt) {
        List<Statement> parsed = new ArrayList<>();

        for (String stmt_str : stmt) {
            List<String> stmt_arr = tokenizer(stmt_str);
            switch (stmt_arr.get(0).toUpperCase()) {
                case "CREATE" -> {
                    switch (stmt_arr.get(1).toUpperCase()) {
                        case "DATABASE" -> parsed.add(createDatabaseParser(stmt_arr));
                        case "TABLE" -> parsed.add(createTableParser(stmt_arr));
                        default -> throw new IllegalArgumentException("Attendu TABLE ou DATABASE après CREATE, trouvé : " + stmt_arr.get(1));
                    }

                }
                case "LIST" -> parsed.add(listParser(stmt_arr));
                default -> throw new IllegalArgumentException("Instruction inconnue : " + stmt_arr.get(0));
            }
        }

        return parsed;
    }

    public static List<String> tokenizer(String stmt) {
        List<String> tokens = new ArrayList<>();
        int i = 0;

        while (i < stmt.length()) {
            char c = stmt.charAt(i);

            switch (c) {
                case ' ' -> i++;

                case '\'' -> {
                    int end = stmt.indexOf('\'', i + 1);
                    tokens.add(stmt.substring(i, end + 1));
                    i = end + 1;
                }

                case '(' -> {
                    tokens.add(String.valueOf(c));
                    i++;
                }

                case ')' -> {
                    tokens.add(String.valueOf(c));
                    i++;
                }

                case ',' -> {
                    tokens.add(String.valueOf(c));
                    i++;
                }

                default -> {
                    int start = i;
                    while (i < stmt.length() && " (),'".indexOf(stmt.charAt(i)) < 0) {
                        i++;
                    }
                    tokens.add(stmt.substring(start, i));
                }
            }
        }

        return tokens;
    }
}
