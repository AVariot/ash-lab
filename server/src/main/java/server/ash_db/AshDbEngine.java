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

        loadArchDatabases();

        return 0;
    }

    public void shutdown() throws IOException {
        this.state = State.stopped;
        saveControl();
    }

    // CREATE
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

        return dbOid;
    }
    // FIXME: Fix le create Table avec le loadArch
    public int createTable(AshDbSql.CreateTable sql, String dbOid) throws IOException {
        Map<String, ArchTable> tables = this.loadArchTables(dbOid);
        String tableName = sql.table();
        int newOid = oid;

        if (tables.get(tableName) != null) {
            createFolder("./data/" + dbOid + "/" + newOid);
            oid++;
            saveControl();
            createFile("./data/" + dbOid + "/" + newOid + "/1200");
            try (PrintWriter writer = new PrintWriter("./data/" + dbOid + "/1200", "UTF-8")) {
                writer.println(tableName + ";" + newOid);
                writer.close();
            }
        } else {
            return -1;
        }

        return 0;
    }

    private Map<String, ArchDatabase> loadArchDatabases() {
        File file = new File("./data/global/1200");
        Map<String, ArchDatabase> archDatabase = new HashMap<>();

        if (file.exists()) {
            try (Scanner myReader = new Scanner(file)) {
                while (myReader.hasNextLine()) {
                    String line = myReader.nextLine();
                    int sep = line.indexOf(';');
                    String dbName = line.substring(0, sep);
                    String dbOid = line.substring(sep + 1, line.length());
                    Map<String, ArchTable> archTables = loadArchTables(dbOid);
                    ArchDatabase newDb = new ArchDatabase(dbName, Integer.parseInt(dbOid), archTables);
                    archDatabase.put(dbName, newDb);
                }
            } catch (FileNotFoundException ex) {
                LOGGER.log(Level.ERROR, (String) null, ex);
            }
        }


        return archDatabase;
    }

    private Map<String, ArchTable> loadArchTables(String dbOid) {
        File file = new File("./data/" + dbOid + "/1200");
        Map<String, ArchTable> archTables = new HashMap<>();

        if (file.exists()) {
            try (Scanner myReader = new Scanner(file)) {
                while (myReader.hasNextLine()) {
                    String line = myReader.nextLine();
                    int sep = line.indexOf(';');
                    String tableName = line.substring(0, sep);
                    String tableOid = line.substring(sep + 1, line.length());
                    Map<String, ArchColumns> archColumns = loadArchColumns(dbOid, tableOid);
                    ArchTable newTable = new ArchTable(tableName, Integer.parseInt(tableOid), archColumns);
                    archTables.put(tableName, newTable);
                }
            } catch (FileNotFoundException ex) {
                LOGGER.log(Level.ERROR, (String) null, ex);
            }
        }

        return archTables;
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

    private int createFile(String path) {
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
