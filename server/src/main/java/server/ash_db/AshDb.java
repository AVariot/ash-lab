package server.ash_db;

import java.io.IOException;
import java.util.List;

public class AshDb {
    private AshDbEngine engine = new AshDbEngine();

    public AshDb() throws IOException {
        this.engine.init();
        Runtime.getRuntime().addShutdownHook(new Thread(() -> {
            try {
                engine.shutdown();
            } catch (IOException e) {
                System.err.println("Impossible d'enregistrer l'arrêt : " + e.getMessage());
            }
        }));
    }

    public int init(String config_path) throws IOException {
        List<String> stmt = AshDbSql.load_sql_file(config_path);

        this.run(stmt);
        return 0;
    }

    public String query(String query) throws IOException {
        String stmt = query.trim();
        if (stmt.endsWith(";")) {
            stmt = stmt.substring(0, stmt.length() - 1);
        }
        if (stmt.isEmpty()) {
            return "";
        }

        return this.run(List.of(stmt));
    }

    // Exécute les instructions et renvoie le résultat de la dernière
    private String run(List<String> stmt) throws IOException {
        List<AshDbSql.Statement> sql = AshDbSql.sql_paser(stmt);
        String result = "";

        for (AshDbSql.Statement s : sql) {
            result = switch (s) {
                case AshDbSql.CreateDatabase d -> {
                    engine.createDatabase(d.db());
                    yield "Database créée : " + d.db();
                }
                case AshDbSql.CreateTable c -> {
                    engine.createTable(c);
                    yield "OK";
                }
                case AshDbSql.ListDatabases l -> engine.listDatabase();
                default -> throw new UnsupportedOperationException("Pas encore supporté : " + s);
            };
        }

        return result;
    }

    public AshDbEngine getEngine() {
        return engine;
    }
}
