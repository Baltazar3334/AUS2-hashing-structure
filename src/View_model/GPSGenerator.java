package View_model;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;


/**
 *  Simple Generator for GPS_points.
 */
public class GPSGenerator {

    /**
     *  Values that can be used for generating names, addresses, and descriptions of GPS_points.
     */
    private final String[] validNames = new String[]{
            "Name1",
            "Name2",
            "Name3",
            "Name4",
            "Name5",
            "Name6",
            "Name7",
            "Name8",
            "Name9",
            "Name10",
            "Name11",
            "Name12",
            "Name13",
            "Name14",
            "Name15",
            "Name16",
            "Name17",
            "Name18",
            "Name19",
            "Name20",

    };
    private final String[] validDescriptions = new String[]{
            "desc1",
            "desc2",
            "desc3",
            "desc4",
            "desc5",
            "desc6",
            "desc7",
            "desc8",
            "desc9",
            "desc10",
            "desc11",
            "desc12",
            "desc13",
            "desc14",
            "desc15",
            "desc16",
            "desc17",
            "desc18",
            "desc19",
            "desc20",

    };
    private final String[] validAddresses = new String[]{
            "adr1",
            "adr2",
            "adr3",
            "adr4",
            "adr5",
            "adr6",
            "adr7",
            "adr8",
            "adr9",
            "adr10",
            "adr11",
            "adr12",
            "adr13",
            "adr14",
            "adr15",
            "adr16",
            "adr17",
            "adr18",
            "adr19",
            "adr20",

    };

    /**
     *  Generates a list of GPS_point objects with random coordinates, names, addresses, and descriptions.
     *  The generated points will have unique IDs.
     *  The coordinates will be within the specified minX, maxX, minY, maxY bounds.
     *  The number of points generated will be equal to numberOfPoints.
     */
    public List<GPS_point> generatePoints(int maxId, int numberOfPoints, double minX, double maxX, double minY, double maxY) {

        Random rng = new Random();
        List<GPS_point> points = new ArrayList<>();

        for (int i = 0; i < numberOfPoints; i++) {
            double x = rng.nextDouble() * (maxX - minX) + minX;
            double y = rng.nextDouble() * (maxY - minY) + minY;
            String address = validAddresses[rng.nextInt(validAddresses.length)];
            String description = validDescriptions[rng.nextInt(validDescriptions.length)];
            String name = validNames[rng.nextInt(validNames.length)];
            GPS_point.Date cr_date = MainFrame.getDateTimeNow();
            GPS_point.Date ed_date = MainFrame.getDateTimeNow();

            maxId++;

            GPS_point point = new GPS_point(x,y, maxId, name, description, address, cr_date, ed_date);
            points.add(point);
        }
        return points;
    }


}
