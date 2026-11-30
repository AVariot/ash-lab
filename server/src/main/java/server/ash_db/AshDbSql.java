package server.ash_db;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

public class AshDbSql {
    public sealed interface Statement permits CreateTable, Insert, Select, Delete {}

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

    // public static List<String> 

    public static CreateTable createTableParser(List<String> tokens) {
        if (!tokens.get(1).equalsIgnoreCase("TABLE")) {
            throw new IllegalArgumentException("Attendu TABLE après CREATE, trouvé : " + tokens.get(1));
        }
        if (!tokens.get(3).equals("(")) {
            throw new IllegalArgumentException("Attendu ( après le nom de la table, trouvé : " + tokens.get(3));
        }
        List<Column> columns = new ArrayList<>();

        for (int i = 4; i < tokens.size(); i += 3) {
            String name = tokens.get(i);
            String type = tokens.get(i + 1);
            String next = tokens.get(i + 2);

            columns.add(new Column(name, ColumnType.valueOf(type.toUpperCase())));

            if (next.equals(")")) {
                break;
            }
        }

        return new CreateTable(tokens.get(2), columns);
    }

    public static List<Statement> sql_paser(List<String> stmt) {
        List<Statement> parsed = new ArrayList<>();

        for (String stmt_str : stmt) {
            List<String> stmt_arr = tokenizer(stmt_str);
            switch (stmt_arr.get(0).toUpperCase()) {
                case "CREATE" -> parsed.add(createTableParser(stmt_arr));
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
