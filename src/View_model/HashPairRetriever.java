package View_model;

import Hashing.Hashing;

import java.io.*;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Retriever managing two Hashing structures for GPS_point records:
 * 1. primaryHash (Hashing GPS_point) unique GPS_point ID.
 * 2. pairHash (Hashing GPS_point_pair) (lon, lat) coordinates storing at most 2
 * GPS_point records per coordinate pair.
 */
public class HashPairRetriever {

    private final Hashing<GPS_point> primaryHash;
    private final Hashing<GPS_point_pair> pairHash;

    private final File primaryMetaFile;
    private final File pairMetaFile;

    // consstructor for string formats of files
    public HashPairRetriever(String primaryBinPath, String primaryMetaPath, String pairBinPath, String pairMetaPath,
            int blockFactor) throws FileNotFoundException {
        this(new File(primaryBinPath), new File(primaryMetaPath), new File(pairBinPath), new File(pairMetaPath),
                blockFactor);
    }

    public HashPairRetriever(File primaryBin, File primaryMeta, File pairBin, File pairMeta, int blockFactor)
            throws FileNotFoundException {
        this.primaryHash = new Hashing<>(primaryBin, blockFactor, GPS_point.class);
        this.pairHash = new Hashing<>(pairBin, blockFactor, GPS_point_pair.class);
        this.primaryMetaFile = primaryMeta;
        this.pairMetaFile = pairMeta;
    }

    /**
     * Searches for a GPS_point by its unique ID in the primary ID hash.
     */
    public GPS_point findById(int id) {
        return primaryHash.Find(new GPS_point(id));
    }

    /**
     * Searches for GPS_point records at the given lon in the coordinate pair hash.
     * Returns a list of 0, 1 or 2 matching points.
     */
    public List<GPS_point> findByCoordinates(double lon, double lat) {
        GPS_point_pair pair = pairHash.Find(new GPS_point_pair(lon, lat));
        if (pair == null) {
            return Collections.emptyList();
        }
        return pair.getItems();
    }

    /**
     * Inserts a GPS_point into both primaryHash (by ID) and pairHash (by lon lat).
     */
    public boolean insert(GPS_point point) {
        if (point == null) {
            return false;
        }

        // overim ci na suradniciach este nie je plny par
        GPS_point_pair searchKey = new GPS_point_pair(point.getLon(), point.getLat());
        GPS_point_pair existingPair = pairHash.Find(searchKey);
        if (existingPair != null && existingPair.isFull()) {
            return false;
        }

        // Vlozenie do primaryHash ak sa da
        if (!primaryHash.insert(point)) {
            return false;
        }

        // Zapis do pairHash
        boolean pairOk;
        if (existingPair == null) {
            pairOk = pairHash.insert(new GPS_point_pair(point));
        } else {
            pairOk = existingPair.add(point) && pairHash.update(existingPair);
        }

        if (!pairOk) {
            primaryHash.delete(point);
            return false;
        }
        return true;
    }

    /**
     * Deletes a GPS_point by ID from both primaryHash and pairHash.
     */
    public GPS_point deleteById(int id) {
        return delete(new GPS_point(id));
    }

    /**
     * Deletes a GPS_point from both primaryHash and pairHash.
     * Returns the removed GPS_point or null if it was not found.
     */
    public GPS_point delete(GPS_point point) {
        if (point == null) {
            return null;
        }

        GPS_point removed = primaryHash.delete(point);
        if (removed == null) {
            return null;
        }

        removePointFromPairHash(removed);
        return removed;
    }

    /**
     * Updates non-key attributes of an existing GPS_point matched by ID in both
     * primaryHash and pairHash.
     * Coordinates (lon, lat) and ID cannot be modified.
     */
    public boolean updatePoint(GPS_point updatedPoint) {
        if (updatedPoint == null) {
            return false;
        }

        GPS_point existing = primaryHash.Find(updatedPoint);
        if (existing == null) {
            return false;
        }

        // lon a lat nemozem menit
        if (Double.compare(existing.getLon(), updatedPoint.getLon()) != 0
                || Double.compare(existing.getLat(), updatedPoint.getLat()) != 0) {
            return false;
        }


        GPS_point_pair pair = pairHash.Find(new GPS_point_pair(existing.getLon(), existing.getLat()));
        if (pair == null || !pair.replace(updatedPoint)) {
            return false;
        }

        if (!primaryHash.update(updatedPoint)) {
            return false;
        }

        return pairHash.update(pair);
    }

    /**
     * Removes a GPS_point from its GPS_point_pair in pairHash.
     * If the pair is empty after removal, deletes it completely; otherwise updates
     * it in-place.
     */
    private boolean removePointFromPairHash(GPS_point point) {
        if (point == null) {
            return false;
        }
        GPS_point_pair searchKey = new GPS_point_pair(point.getLon(), point.getLat());
        GPS_point_pair existingPair = pairHash.Find(searchKey);
        if (existingPair == null || !existingPair.remove(point)) {
            return false;
        }

        if (existingPair.isEmpty()) {
            return pairHash.delete(searchKey) != null;
        }
        return pairHash.update(existingPair);
    }

    /**
     * Helper methods for data handling
     */
    public void saveMetadata() throws IOException {
        if (primaryMetaFile != null) {
            primaryHash.saveMetadata(primaryMetaFile);
        }
        if (pairMetaFile != null) {
            pairHash.saveMetadata(pairMetaFile);
        }
    }

    public void loadMetadata() throws IOException {
        if (primaryMetaFile != null && primaryMetaFile.exists()) {
            primaryHash.loadMetadata(primaryMetaFile);
        }
        if (pairMetaFile != null && pairMetaFile.exists()) {
            pairHash.loadMetadata(pairMetaFile);
        }
    }

    public int insertCSV(String fileName) {
        int inserted = 0;
        try (BufferedReader br = new BufferedReader(new FileReader(fileName))) {
            String line;
            while ((line = br.readLine()) != null) {
                if (line.isBlank()) {
                    continue;
                }
                GPS_point pt = GPS_point.fromCSV(line);
                if (pt != null && insert(pt)) {
                    inserted++;
                }
            }
        } catch (IOException e) {
            System.err.println("Error reading CSV file: " + e.getMessage());
            return -1;
        }
        return inserted;
    }

    public int saveToCSV(String fileName) {
        try (BufferedWriter bw = new BufferedWriter(new FileWriter(fileName))) {
            for (GPS_point pt : primaryHash.getAllRecords()) {
                bw.write(pt.toCSV());
                bw.newLine();
            }
        } catch (IOException e) {
            System.err.println("Error writing CSV file: " + e.getMessage());
            return -1;
        }
        return 0;
    }

    /**
     * Returns the sequential print of the data saved in the hashes
     */
    public String getPrimarySequentialReport() {
        return primaryHash.getSequentialReport();
    }

    public String getPairSequentialReport() {
        return pairHash.getSequentialReport();
    }

    /**
     * getters
     */
    public ArrayList<GPS_point> getAllRecords() {
        return primaryHash.getAllRecords();
    }

    public ArrayList<GPS_point> getRecords(int maxRecords) {
        return primaryHash.getRecords(maxRecords);
    }

    public int size() {
        return primaryHash.getSize();
    }

    public int pairCount() {
        return pairHash.getSize();
    }

    public void close() throws IOException {
        primaryHash.close();
        pairHash.close();
    }
}
