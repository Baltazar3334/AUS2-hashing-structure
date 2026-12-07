package View_model;

import Hashing.IData;

import java.io.*;
import java.util.BitSet;
import java.util.Locale;
import java.util.Objects;

/**
 * Data class for GPS points.
 * IData for compatibility with dynamic hashing into external files.
 */
public class GPS_point implements HasDistance<GPS_point>, IData<GPS_point> {

    public static final int MAX_NAME_LENGTH = 10;
    public static final int MAX_DESC_LENGTH = 12;
    public static final int MAX_ADDR_LENGTH = 20;

    private double lon;
    private double lat;
    private int id;
    private String name;
    private String description;
    private String address;
    private Date cr_date;
    private Date ed_date;

    /**
     * Default constructor for creating instances.
     */
    public GPS_point() {
        this(0.0, 0.0, 0, "", "", "", new Date(0, 0, 0, 0, 0, 0), new Date(0, 0, 0, 0, 0, 0));
    }

    /**
     * Search constructor for finding points by ID.
     */
    public GPS_point(int id) {
        this(0.0, 0.0, id, "", "", "", null, null);
    }

    /**
     * Search constructor for finding points by lon and lat values.
     */
    public GPS_point(double lon, double lat) {
        this(lon, lat, 0, null, null, null, null, null);
    }

    public GPS_point(double x, double y, int id, String name, String description, String address, Date cr_date,
            Date ed_date) {
        this.lon = (x == 0.0) ? 0.0 : x;
        this.lat = (y == 0.0) ? 0.0 : y;
        this.id = id;
        this.name = name != null ? name : "";
        this.description = description != null ? description : "";
        this.address = address != null ? address : "";
        this.cr_date = cr_date;
        this.ed_date = ed_date;
    }

    // Data class for the creation and editing dates
    public static class Date {
        private int day;
        private int month;
        private int year;
        private int hour;
        private int minute;
        private int second;

        public Date() {
            this(0, 0, 0, 0, 0, 0);
        }

        public Date(int day, int month, int year, int hour, int minute, int second) {
            this.day = day;
            this.month = month;
            this.year = year;
            this.hour = hour;
            this.minute = minute;
            this.second = second;
        }

        public int getDay() {
            return day;
        }

        public int getMonth() {
            return month;
        }

        public int getYear() {
            return year;
        }

        public int getHour() {
            return hour;
        }

        public int getMinute() {
            return minute;
        }

        public int getSecond() {
            return second;
        }

        @Override
        public String toString() {
            return String.format("%02d.%02d.%04d %02d:%02d:%02d", day, month, year, hour, minute, second);
        }
    }

    /**
     * IData / IRecord implementations for Dynamic Hashing.
     */
    @Override
    public BitSet getHash() {
        // ID ako kluc pomocou bitset value of
        return BitSet.valueOf(new long[] { this.id });
    }

    @Override
    public int getHashSize() {
        return Integer.SIZE;
    }

    @Override
    public boolean myEquals(GPS_point data) {
        if (data == null) {
            return false;
        }
        return this.id == data.id;
    }

    @Override
    public byte[] toByteArray() {
        ByteArrayOutputStream baos = new ByteArrayOutputStream(getSize());
        DataOutputStream out = new DataOutputStream(baos);
        try {
            out.writeInt(id);
            out.writeDouble(lon);
            out.writeDouble(lat);
            writeFixedString(out, name, MAX_NAME_LENGTH);
            writeFixedString(out, description, MAX_DESC_LENGTH);
            writeFixedString(out, address, MAX_ADDR_LENGTH);
            writeDate(out, cr_date);
            writeDate(out, ed_date);
            out.flush();
            return baos.toByteArray();
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }

    @Override
    public void fromByteArray(byte[] paArray) {
        ByteArrayInputStream bais = new ByteArrayInputStream(paArray);
        DataInputStream in = new DataInputStream(bais);
        try {
            this.id = in.readInt();
            this.lon = in.readDouble();
            this.lat = in.readDouble();
            this.name = readFixedString(in, MAX_NAME_LENGTH);
            this.description = readFixedString(in, MAX_DESC_LENGTH);
            this.address = readFixedString(in, MAX_ADDR_LENGTH);
            this.cr_date = readDate(in);
            this.ed_date = readDate(in);
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }

    @Override
    public int getSize() {
        return Integer.BYTES // id
                + (2 * Double.BYTES) // lon, lat
                + (MAX_NAME_LENGTH * Character.BYTES) // name
                + (MAX_DESC_LENGTH * Character.BYTES) // description
                + (MAX_ADDR_LENGTH * Character.BYTES) // address
                + (2 * 6 * Integer.BYTES); // cr_date (6 intov) + ed_date (6 intov)
    }

    /**
     * Kod vygenerovany AI podla kapitoly 1.1
     */
    private void writeFixedString(DataOutputStream out, String str, int maxChars) throws IOException {
        StringBuilder sb = new StringBuilder(str == null ? "" : str);
        if (sb.length() > maxChars) {
            sb.setLength(maxChars);
        } else {
            while (sb.length() < maxChars) {
                sb.append('\0');
            }
        }
        out.writeChars(sb.toString());
    }

    /**
     * Kod vygenerovany AI podla kapitoly 1.1
     */
    private String readFixedString(DataInputStream in, int maxChars) throws IOException {
        char[] chars = new char[maxChars];
        for (int i = 0; i < maxChars; i++) {
            chars[i] = in.readChar();
        }
        return new String(chars).replace("\0", "").trim();
    }


    private void writeDate(DataOutputStream out, Date d) throws IOException {
        if (d == null) {
            for (int i = 0; i < 6; i++) {
                out.writeInt(0);
            }
        } else {
            out.writeInt(d.day);
            out.writeInt(d.month);
            out.writeInt(d.year);
            out.writeInt(d.hour);
            out.writeInt(d.minute);
            out.writeInt(d.second);
        }
    }

    private Date readDate(DataInputStream in) throws IOException {
        int day = in.readInt();
        int month = in.readInt();
        int year = in.readInt();
        int hour = in.readInt();
        int min = in.readInt();
        int sec = in.readInt();
        return new Date(day, month, year, hour, min, sec);
    }

    /**
     * Getters for the data class.
     */
    public String getName() {
        return name;
    }

    public String getAddress() {
        return address;
    }

    public String getDescription() {
        return description;
    }

    public Date getCr_date() {
        return cr_date;
    }

    public Double getLon() {
        return lon;
    }

    public Double getLat() {
        return lat;
    }

    public int getId() {
        return id;
    }


    @Override
    public boolean equals(Object o) {
        if (this == o)
            return true;
        if (o == null || getClass() != o.getClass())
            return false;
        GPS_point point = (GPS_point) o;
        return this.id == point.id && Double.compare(point.lon, lon) == 0 && Double.compare(point.lat, lat) == 0;
    }

    @Override
    public int hashCode() {
        return Objects.hash(id, lon, lat);
    }

    @Override
    public String toString() {
        return String.format("ID %d, %s(lon=%.6f, lat=%.6f), adr: %s, cd.date: %s, ed.date: %s, desc.: %s", id, name,
                lon, lat, address, cr_date, ed_date, description);
    }

    /**
     * Creates a String from a GPS_point object in format:
     * id;name;description;lat;lon;created_at;updated_at
     */
    @Override
    public String toCSV() {
        String formattedCrDate = dateToCSV(cr_date);
        String formattedEdDate = dateToCSV(ed_date);
        return String.format(Locale.US, "%d;%s;%s;%f;%f;%s;%s", id, name, description, lat, lon, formattedCrDate,
                formattedEdDate);
    }

    public String dateToCSV(Date date) {
        if (date == null)
            return "0.0.0:0.0.0";
        return String.format("%d.%d.%d:%d.%d.%d", date.day, date.month, date.year, date.hour, date.minute, date.second);
    }

    /**
     * Parses a CSV line into a GPS_point object from format:
     * id;name;description;lat;lon;created_at;updated_at
     */
    public static GPS_point fromCSV(String line) {
        if (line == null || line.isBlank())
            return null;
        String[] values = line.split(";", -1);

        int id = Integer.parseInt(values[0].trim());
        String name = values[1].trim();
        String description = values[2].trim();
        double lat = Double.parseDouble(values[3].trim());
        double lon = Double.parseDouble(values[4].trim());

        Date cr_date = parseDate(values[5].trim());
        Date ed_date = parseDate(values[6].trim());

        return new GPS_point(lon, lat, id, name, description, "", cr_date, ed_date);
    }

    public static Date parseDate(String dateString) {
        if (dateString == null || dateString.isBlank())
            return null;
        try {
            String[] parts = dateString.trim().split("[ :T]");
            String[] valuesDate = parts[0].contains(".") ? parts[0].split("\\.") : parts[0].split("-");
            String[] valuesTime = parts.length > 1
                    ? (parts[1].contains(".") ? parts[1].split("\\.") : parts[1].split(":"))
                    : new String[] { "0", "0", "0" };

            int day, month, year;
            if (valuesDate[0].length() == 4) {
                year = Integer.parseInt(valuesDate[0]);
                month = Integer.parseInt(valuesDate[1]);
                day = Integer.parseInt(valuesDate[2]);
            } else {
                day = Integer.parseInt(valuesDate[0]);
                month = Integer.parseInt(valuesDate[1]);
                year = Integer.parseInt(valuesDate[2]);
            }
            int hour = Integer.parseInt(valuesTime[0]);
            int min = valuesTime.length > 1 ? Integer.parseInt(valuesTime[1]) : 0;
            int sec = valuesTime.length > 2 ? Integer.parseInt(valuesTime[2]) : 0;
            return new Date(day, month, year, hour, min, sec);
        } catch (Exception e) {
            return new Date(0, 0, 0, 0, 0, 0);
        }
    }
}