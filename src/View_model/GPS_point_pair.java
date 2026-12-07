package View_model;

import Hashing.IData;

import java.io.*;
import java.util.ArrayList;
import java.util.BitSet;
import java.util.List;

/**
 * Data class representing a pair of 2 GPS_point records sharing the same (lon,
 * lat) coordinates.
 * Used for handling duplicate coordinates of GPS_point classes inside the
 * hashing.
 */
public class GPS_point_pair implements IData<GPS_point_pair> {

    private int validCount;
    private GPS_point point1;
    private GPS_point point2;

    /**
     * Default no-arg constructor required by Block constructor(prefills every new block with dummy objects) and removeRecord method(empty T object) and hashing constructor(sample instance of T)
     */
    public GPS_point_pair() {
        this((GPS_point) null);
    }

    public GPS_point_pair(double lon, double lat) {
        this.point1 = new GPS_point(lon, lat);
        this.point2 = new GPS_point();
        this.validCount = 1;
    }

    public GPS_point_pair(GPS_point first) {
        this.point1 = first != null ? first : new GPS_point();
        this.point2 = new GPS_point();
        this.validCount = first != null ? 1 : 0;
    }

    public boolean isEmpty() {
        return validCount == 0;
    }

    public boolean isFull() {
        return validCount >= 2;
    }

    /**
     * methods for manipulation of GPS points in the class
     */
    public boolean add(GPS_point point) {
        if (point == null) {
            return false;
        }
        if (validCount == 0) {
            this.point1 = point;
            this.validCount = 1;
            return true;
        } else if (validCount == 1) {
            if (Double.compare(point1.getLon(), point.getLon()) != 0
                    || Double.compare(point1.getLat(), point.getLat()) != 0) {
                return false;
            }
            if (point1.myEquals(point)) {
                return false;
            }
            this.point2 = point;
            this.validCount = 2;
            return true;
        }
        return false;
    }

    public boolean replace(GPS_point updatedPoint) {
        if (updatedPoint == null) {
            return false;
        }
        if (validCount >= 1 && point1.myEquals(updatedPoint)) {
            if (Double.compare(point1.getLon(), updatedPoint.getLon()) != 0
                    || Double.compare(point1.getLat(), updatedPoint.getLat()) != 0) {
                return false;
            }
            this.point1 = updatedPoint;
            return true;
        } else if (validCount >= 2 && point2.myEquals(updatedPoint)) {
            if (Double.compare(point2.getLon(), updatedPoint.getLon()) != 0
                    || Double.compare(point2.getLat(), updatedPoint.getLat()) != 0) {
                return false;
            }
            this.point2 = updatedPoint;
            return true;
        }
        return false;
    }

    public boolean remove(GPS_point item) {
        if (item == null) {
            return false;
        }
        if (validCount >= 1 && point1.myEquals(item)) {
            // Posuniem druhy na prvu poziciu druhu vyresetujem
            point1 = point2;
            point2 = new GPS_point();
            validCount--;
            return true;
        } else if (validCount >= 2 && point2.myEquals(item)) {
            point2 = new GPS_point();
            validCount--;
            return true;
        }
        return false;
    }

    /**
     * returns a list of all the GPS points in the class
     */
    public List<GPS_point> getItems() {
        List<GPS_point> points = new ArrayList<>(2);
        if (validCount >= 1) {
            points.add(point1);
        }
        if (validCount >= 2) {
            points.add(point2);
        }
        return points;
    }

    /**
     * Methods required to be usable for Hashing
     */
    @Override
    public BitSet getHash() {
        long bitsLon = Double.doubleToLongBits(point1.getLon());
        long bitsLat = Double.doubleToLongBits(point1.getLat());
        return BitSet.valueOf(new long[] { bitsLon ^ (bitsLat * 31L) });
    }

    /**
     * returns the size of the hash key
     */
    @Override
    public int getHashSize() {
        return Long.SIZE;
    }

    @Override
    public boolean myEquals(GPS_point_pair data) {
        if (data == null || this.validCount == 0 || data.validCount == 0) {
            return false;
        }
        // Pary su rovnake ked maju rovnake suradnice (lon, lat) prveho bodu
        return Double.compare(this.point1.getLon(), data.point1.getLon()) == 0
                && Double.compare(this.point1.getLat(), data.point1.getLat()) == 0;
    }

    @Override
    public byte[] toByteArray() {
        ByteArrayOutputStream baos = new ByteArrayOutputStream(getSize());
        DataOutputStream out = new DataOutputStream(baos);
        try {
            out.writeInt(validCount);
            out.write(point1.toByteArray());
            out.write(point2.toByteArray());
            out.flush();
            return baos.toByteArray();
        } catch (IOException e) {
            throw new RuntimeException("Error serializing GPS_point_pair", e);
        }
    }

    @Override
    public void fromByteArray(byte[] paArray) {
        ByteArrayInputStream bais = new ByteArrayInputStream(paArray);
        DataInputStream in = new DataInputStream(bais);
        try {
            this.validCount = in.readInt();
            int ptSize = new GPS_point().getSize();

            byte[] b1 = new byte[ptSize];
            in.readFully(b1);
            this.point1.fromByteArray(b1);

            byte[] b2 = new byte[ptSize];
            in.readFully(b2);
            this.point2.fromByteArray(b2);
        } catch (IOException e) {
            throw new RuntimeException("Error deserializing GPS_point_pair", e);
        }
    }

    /**
     * returns the size of the class
     */
    @Override
    public int getSize() {
        return Integer.BYTES + (2 * new GPS_point().getSize());
    }

    @Override
    public String toString() {
        StringBuilder sb = new StringBuilder("GPS_point_pair[count=" + validCount);
        if (validCount >= 1)
            sb.append(", p1=").append(point1);
        if (validCount >= 2)
            sb.append(", p2=").append(point2);
        sb.append("]");
        return sb.toString();
    }
}
