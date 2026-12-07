package Hashing;

import View_model.GPSGenerator;
import View_model.GPS_point;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * Simple class for testing the hashing
 */
public class HashTest {

    public static void main(String[] args) {
        String testFileName = "hashing_test2.bin";
        int blockFactor = 3; // pre viacero splitov


        try {
            // inicializacia pre GPS_point
            Hashing<GPS_point> hashing = new Hashing<GPS_point>(testFileName, blockFactor, GPS_point.class);
            System.out.println("hash subor inicializovany.");

            // 2. generovanie testovacich dat  pomocou GPS generatora z View_model
            GPSGenerator generator = new GPSGenerator();
            int count = 100000;
            List<GPS_point> testPoints = generator.generatePoints(0, count, 1, 20, 1, 20);
            System.out.println("vygenerovane pointy");

            // 2.1 pokus o vlozenie 2 rovnakych bodov
            System.out.println("zahajeny test");
            System.out.println("vkladanie duplicity:");
            GPS_point dup = new GPS_point(15, 15, 99999999, "duplicate", "duplicateDesc", "DuplicateAdd", new GPS_point.Date(), new GPS_point.Date());
            hashing.insert(dup);
            if (hashing.insert(dup)) {
                System.out.println("vlozil sa duplikat!");
            } else {
                System.out.println("Duplikat sa spravne nasiel a nevlozil");
            }

            // 3. nahodne vkladanie dat + hladanie + mazanie
            System.out.println("Testujem " + count + " akcii na subore..");
            List<GPS_point> groundTruth = new ArrayList<>();

            Random rng = new Random(42);

            int misscount = 0;
            int inserts = 0;
            int finds = 0;
            int deletes = 0;

            for (int i = 0; i < count; i++) {
                double chance = rng.nextDouble();
                if (chance < 0.5) {
                    hashing.insert(testPoints.get(i));
                    groundTruth.add(testPoints.get(i));
                    inserts++;
                } else if ( chance < 0.75 && !groundTruth.isEmpty()) {
                    GPS_point point = hashing.delete(groundTruth.getFirst());
                    if (point == null) {
                        misscount++;
                    }
                    groundTruth.remove(groundTruth.getFirst());
                    deletes++;
                } else {
                    if (!groundTruth.isEmpty()) {
                        GPS_point point = hashing.Find(groundTruth.getFirst());
                        if (point == null) {
                            misscount++;
                        }
                        groundTruth.remove(groundTruth.getFirst());
                        finds++;
                    } else {
                        GPS_point point = hashing.Find(new GPS_point(100, 100, -1, "bad", "bad", "bad", new GPS_point.Date(), new GPS_point.Date()));
                        if (point != null) {
                            misscount++;
                        }
                        finds++;
                    }

                }
            }


            System.out.println("Vysledok: akcii: " + count + ", vlozeni: " + inserts + ", hladani: " + finds + ", vymazani: " + deletes + ", nenajdenych/stratenych blokov: " + misscount);


            // 5. sekvencny vypis
            System.out.println("\nsekvencny vypis:");
            hashing.getSequentialReport();


            // 6. zatvorenie suboru
            hashing.close();

        } catch (IOException e) {
            e.printStackTrace();
        }
    }
}
