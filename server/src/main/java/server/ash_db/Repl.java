package server.ash_db;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;

// Terminal SQL : lit une requête, l'exécute, affiche le résultat, recommence
public class Repl {
    public static void start(AshDb db) throws IOException {
        BufferedReader console = new BufferedReader(new InputStreamReader(System.in, StandardCharsets.UTF_8));
        System.out.println("ash_db - tape une requête SQL, ou 'exit' pour quitter");
        System.out.print("ash_db> ");

        String line;
        while ((line = console.readLine()) != null) {
            if (line.trim().equalsIgnoreCase("exit")) {
                break;
            }
            try {
                String result = db.query(line);
                if (!result.isEmpty()) {
                    System.out.println(result);
                }
            } catch (Exception e) {
                System.out.println("Erreur : " + e.getMessage());
            }
            System.out.print("ash_db> ");
        }
    }
}
