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

        return this.run(stmt);
    }

    public int query(String query) {
        return 0;
    }

    private int run(List<String> stmt) {
        List<AshDbSql.Statement> sql = AshDbSql.sql_paser(stmt);


        return 0;
    }
}
