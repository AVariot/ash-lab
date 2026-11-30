package server.ash_db;

import java.io.File;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.io.PrintWriter;
import java.lang.System.Logger;
import java.lang.System.Logger.Level;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.StandardOpenOption;
import java.util.HashMap;
import java.util.Map;
import java.util.Scanner;
import java.util.TreeSet;

public class AshDbEngine {
    private record ArchDatabase(String name, int oid, Map<String, ArchTable> tables) {}
    private record ArchTable(String name, int oid, Map<String, ArchColumns> columns) {}
    private record ArchColumns(String name, int oid, AshDbSql.ColumnType type) {}

    public enum State { working, stopped }
    private State state;
    private int oid;
    private int atomic;
    private static final Logger LOGGER = System.getLogger("AshDbEngine");
    private final Path control = Path.of("./data/global/pg_control");
    private final Map<String, ArchDatabase> databases = new HashMap<>();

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

        loadArch();

        return 0;
    }

    public void shutdown() throws IOException {
        this.state = State.stopped;
        saveControl();
    }

    // CREATE

    public int createDatabase(AshDbSql.CreateDatabase sql) {
        return 0;
    }

    public synchronized int createDatabase(String name) throws IOException {
        if (databases.containsKey(name)) {
            throw new IllegalArgumentException("Database already exists: " + name);
        }

        this.createFolder("./data/" + oid);
        int dbOid = oid;
        oid++;
        saveControl();

        Files.writeString(Path.of("./data/" + dbOid + "/1200"), "",
            StandardOpenOption.CREATE,
            StandardOpenOption.APPEND);

        Files.writeString(Path.of("./data/global/1200"), name + ";" + dbOid + "\n",
            StandardOpenOption.CREATE,
            StandardOpenOption.APPEND);

        databases.put(name, new ArchDatabase(name, dbOid, new HashMap<>()));   // la mémoire en dernier

        return 0;
    }

    public int createTable(AshDbSql.Statement sql) {
        return 0;
    }

    // LIST
    public String listDatabase() {
        if (databases.isEmpty()) {
            return "(aucune database)";
        }
        return String.join("\n", new TreeSet<>(databases.keySet()));
    }

    private void loadArch() {
        File file = new File("./data/global/1200");

        if (file.exists()) {
            try (Scanner myReader = new Scanner(file)) {
                while (myReader.hasNextLine()) {
                    String line = myReader.nextLine();
                    int sep = line.indexOf(';');
                    String dbName = line.substring(0, sep);
                    String dbOid = line.substring(sep + 1, line.length());
                    databases.put(dbName, new ArchDatabase(dbName, Integer.parseInt(dbOid), loadArchTable(dbOid)));
                }
            } catch (FileNotFoundException ex) {
                LOGGER.log(Level.ERROR, (String) null, ex);
            }
        }
    }

    private Map<String, ArchTable> loadArchTable(String dbOid) {
        File file = new File("./data/" + dbOid + "/1200");
        Map<String, ArchTable> archTable = new HashMap<>();

        if (file.exists()) {
            try (Scanner myReader = new Scanner(file)) {
                while (myReader.hasNextLine()) {
                    String line = myReader.nextLine();
                    int sep = line.indexOf(';');
                    String tableName = line.substring(0, sep);
                    String tableOid = line.substring(sep + 1, line.length());
                    archTable.put(tableName, new ArchTable(tableName, Integer.parseInt(tableOid), loadArchColumns(dbOid, tableOid)));
                }
            } catch (FileNotFoundException ex) {
                LOGGER.log(Level.ERROR, (String) null, ex);
            }
        }

        return archTable;
    }

    private Map<String, ArchColumns> loadArchColumns(String dbOid, String tableOid) {
        File file = new File("./data/" + dbOid + "/" + tableOid + "/1200");
        Map<String, ArchColumns> archColumns = new HashMap<>();

        if (file.exists()) {
            try (Scanner myReader = new Scanner(file)) {
                while (myReader.hasNextLine()) {
                    String line = myReader.nextLine();
                    int sep = line.indexOf(';');
                    String columnName = line.substring(0, sep);
                    String columnOid = line.substring(sep + 1, line.length());
                    String columnType = line.substring(sep + 1, line.length());
                    archColumns.put(columnName, new ArchColumns(columnName, Integer.parseInt(columnOid), ("TEXT".equals(columnType)) ? AshDbSql.ColumnType.TEXT : AshDbSql.ColumnType.INT));
                }
            } catch (FileNotFoundException ex) {
                LOGGER.log(Level.ERROR, (String) null, ex);
            }
        }

        return archColumns;
    }

    private int createFolder(String path) {
        File new_folder = new File(path);

        if (new_folder.exists()) {
            return 1;
        }

        new_folder.mkdir();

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
