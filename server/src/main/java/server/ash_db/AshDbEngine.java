package server.ash_db;

import java.io.File;
import java.io.IOException;
import java.io.PrintWriter;
import java.lang.System.Logger;
import java.lang.System.Logger.Level;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Scanner;

public class AshDbEngine {
    public enum State { working, stopped }
    private State state;
    private int oid;
    private int atomic;
    private static final Logger LOGGER = System.getLogger("AshDbEngine");
    private final Path control = Path.of("./data/global/pg_control");

    public int init() throws IOException {
        new File("./data/global").mkdirs();
        File file = new File("./data/global/pg_control");

        if (file.exists()) {
            try (Scanner myReader = new Scanner(file)) {
                while (myReader.hasNextLine()) {
                    String data = myReader.nextLine();
                    int index = data.indexOf('=');
                    if (index != -1) {
                        String key   = data.substring(0, index);
                        String value = data.substring(index + 1);

                        if (key.equalsIgnoreCase("state")) {
                            this.state = switch (value.toLowerCase()) {
                                case "working" -> State.working;
                                case "stopped" -> State.stopped;
                                default -> throw new IOException("Unknown state: " + value);
                            };
                        } else if (key.equalsIgnoreCase("oid")) {
                            this.oid = Integer.parseInt(value);
                        } else if (key.equalsIgnoreCase("atomic")) {
                            this.atomic = Integer.parseInt(value);
                        }
                    }
                }
            }

            if (this.oid < 1200 || this.atomic < 0 || this.state == null) {
                throw new IOException("Compromise control");
            }

            if (this.state == State.working) {
                LOGGER.log(Level.WARNING, "Anomaly detected");
                // TODO: fix errors
            } else if (this.state == State.stopped) {
                this.state = State.working;
                saveControl();
            }
        } else {
            if (!file.createNewFile()) {
                throw new IOException("Can\'t create pg_control");
            }
            try (PrintWriter writer = new PrintWriter("./data/global/pg_control", "UTF-8")) {
                writer.println("version=0.1");
                writer.println("state=working");
                this.state = State.working;
                writer.println("oid=1300");
                this.oid = 1300;
                writer.println("atomic=0");
                this.atomic = 0;
                writer.close();
            }
        }

        return 0;
    }

    public void shutdown() throws IOException {
        this.state = State.stopped;
        saveControl();
    }

    public int createDatabase(String name) {
        return 0;
    }

    public int createTable(AshDbSql.Statement sql) {
        return 0;
    }

    private void saveControl() throws IOException {
        String content =
            "version=0.1\n" +
            "state=" + state + "\n" +
            "oid=" + oid + "\n" +
            "atomic=" + atomic + "\n";

        Path tmp = control.resolveSibling("pg_control.tmp");
        Files.writeString(tmp, content);                       // 1. écrire dans un fichier temporaire
        Files.move(tmp, control,                               // 2. remplacer l'ancien d'un coup
                StandardCopyOption.REPLACE_EXISTING,
                StandardCopyOption.ATOMIC_MOVE);
    }
}
