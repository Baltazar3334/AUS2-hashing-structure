package View_model;

import javax.swing.*;
import javax.swing.filechooser.FileNameExtensionFilter;
import java.awt.*;
import java.io.BufferedReader;
import java.io.File;
import java.io.FileReader;
import java.io.IOException;
import java.time.LocalDateTime;
import java.util.List;

/**
 * MainFrame class which uses Java Swing to create a GUI for the application.
 * Uses HashPairRetriever to manage both the ID hash and coordinate pair hash.
 */
public class MainFrame extends JFrame {

    private static final int MAX_LIST_SIZE = 1000;

    private CardLayout cardLayout = new CardLayout();
    private JPanel container = new JPanel(cardLayout);

    private DefaultListModel<GPS_point> resultListModel = new DefaultListModel<>();
    private JList<GPS_point> resultList = new JList<>(resultListModel);
    private JLabel fileLabel = new JLabel("File: ");
    private JLabel structureLabel = new JLabel("Structure: Dynamic Hash. (ID + Pair)");
    private JLabel sizeLabel = new JLabel("Size: 0");
    private JLabel idLabel = new JLabel("max ID: 0");
    private JPanel bottomPanel = new JPanel(new FlowLayout());

    private String fileName;
    private HashPairRetriever retriever;
    private int maxId = 0;

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> new MainFrame().setVisible(true));
    }

    public MainFrame() {
        setSize(1400, 900);
        setTitle("GPS_POI visualiser - Dynamic Hashing");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLocationRelativeTo(null);

        container.add(createHashCreationScene(), "HASH_CREATION_SCENE");
        container.add(createMainScene(), "MAIN_SCENE");

        addWindowListener(new java.awt.event.WindowAdapter() {
            @Override
            public void windowClosing(java.awt.event.WindowEvent e) {
                saveMetadata();
                if (retriever != null) {
                    try {
                        retriever.close();
                    } catch (Exception ignored) {
                    }
                }
            }
        });

        add(container);
    }

    /**
     * Scene for loading or creating a new hashing file
     */
    private JPanel createHashCreationScene() {
        JPanel scene = new JPanel();

        JLabel text = new JLabel("Dynamic Hashing - Choose Initialization Option");
        scene.add(text);

        JButton load = new JButton("LOAD EXISTING (.bin)");
        load.setPreferredSize(new Dimension(210, 45));
        scene.add(load);

        JButton create = new JButton("CREATE NEW (.bin)");
        create.setPreferredSize(new Dimension(210, 45));
        scene.add(create);

        JButton loadCsv = new JButton("LOAD CSV DATA (.csv)");
        loadCsv.setPreferredSize(new Dimension(210, 45));
        scene.add(loadCsv);

        load.addActionListener(e -> loadBin());
        create.addActionListener(e -> createBin());
        loadCsv.addActionListener(e -> loadCSVData());

        return scene;
    }

    /**
     * Main scene of the application
     */
    private JPanel createMainScene() {
        JPanel mainScene = new JPanel(new BorderLayout(10, 10));

        // Header
        JPanel headerPanel = new JPanel(new GridLayout(1, 6, 5, 0));
        headerPanel.setBorder(BorderFactory.createTitledBorder("Status"));
        headerPanel.add(fileLabel);
        headerPanel.add(structureLabel);
        headerPanel.add(sizeLabel);
        headerPanel.add(idLabel);
        JButton saveDataBtn = new JButton("Save data");
        JButton saveCsvBtn = new JButton("Save to CSV");
        headerPanel.add(saveDataBtn);
        headerPanel.add(saveCsvBtn);
        mainScene.add(headerPanel, BorderLayout.NORTH);

        // West Action Buttons
        JPanel actionsPanel = new JPanel(new GridLayout(0, 1, 5, 5));
        actionsPanel.setPreferredSize(new Dimension(250, 0));
        actionsPanel.setBorder(BorderFactory.createTitledBorder("Actions"));

        JButton findIdBtn = new JButton("Find by ID");
        JButton findCoordsBtn = new JButton("Find by Lon & Lat");
        JButton createBtn = new JButton("Insert new GPS point");
        JButton replaceBtn = new JButton("Edit selected point");
        JButton generateBtn = new JButton("Generate random points");
        JButton printAllBtn = new JButton("Print all points");
        JButton deletePointBtn = new JButton("Delete by ID");

        actionsPanel.add(findIdBtn);
        actionsPanel.add(findCoordsBtn);
        actionsPanel.add(createBtn);
        actionsPanel.add(replaceBtn);
        actionsPanel.add(generateBtn);
        actionsPanel.add(printAllBtn);
        actionsPanel.add(deletePointBtn);

        mainScene.add(actionsPanel, BorderLayout.WEST);

        // center List
        JScrollPane scrollPane = new JScrollPane(resultList);
        scrollPane.setBorder(BorderFactory.createTitledBorder("GPS Points"));
        mainScene.add(scrollPane, BorderLayout.CENTER);

        // bottom panel
        bottomPanel.setBorder(BorderFactory.createTitledBorder("Options"));
        mainScene.add(bottomPanel, BorderLayout.SOUTH);

        // Listeners
        saveDataBtn.addActionListener(e -> saveData());
        saveCsvBtn.addActionListener(e -> saveToCSV());
        generateBtn.addActionListener(e -> generatePoints());
        printAllBtn.addActionListener(e -> printAll());
        findIdBtn.addActionListener(e -> findById());
        findCoordsBtn.addActionListener(e -> findByCoords());
        replaceBtn.addActionListener(e -> editPoint());
        createBtn.addActionListener(e -> createPoint());
        deletePointBtn.addActionListener(e -> deletePoint());

        return mainScene;
    }

    /**
     * Deleting a point from both hash files with a search by ID
     */
    private void deletePoint() {
        bottomPanel.removeAll();

        bottomPanel.add(new JLabel("ID: "));
        JTextField idField = new JTextField(5);
        bottomPanel.add(idField);

        JButton acceptButton = new JButton("Delete");
        bottomPanel.add(acceptButton);

        acceptButton.addActionListener(e -> {

            try {
                int id = Integer.parseInt(idField.getText().trim());

                resultListModel.clear();
                if (retriever.deleteById(id) != null) {
                    JOptionPane.showMessageDialog(this, "Point has been deleted.", "Success",
                            JOptionPane.INFORMATION_MESSAGE);
                } else {
                    JOptionPane.showMessageDialog(this, "Point doesnt exist or couldnt be found.", "Input Error",
                            JOptionPane.ERROR_MESSAGE);
                }
                updateHeaderInfo();

            } catch (NumberFormatException ex) {
                JOptionPane.showMessageDialog(this, "Please enter valid number to generate", "Input Error",
                        JOptionPane.ERROR_MESSAGE);
            }

        });

        bottomPanel.revalidate();
        bottomPanel.repaint();

    }

    /**
     * Creating a new point in the hash file
     */
    private void createPoint() {
        bottomPanel.removeAll();

        bottomPanel.add(new JLabel("enter Longtitude and latitute:"));
        JTextField longitudeField = new JTextField(10);
        JTextField latitudeField = new JTextField(10);
        bottomPanel.add(longitudeField);
        bottomPanel.add(latitudeField);
        bottomPanel.add(new JLabel("enter Name:"));
        JTextField nameField = new JTextField(10);
        bottomPanel.add(nameField);
        bottomPanel.add(new JLabel("enter address:"));
        JTextField addressField = new JTextField(10);
        bottomPanel.add(addressField);
        bottomPanel.add(new JLabel("enter description:"));
        JTextField descriptionField = new JTextField(10);
        bottomPanel.add(descriptionField);

        JButton acceptButton = new JButton("Accept");
        bottomPanel.add(acceptButton);

        acceptButton.addActionListener(e -> {
            try {

                double lon = Double.parseDouble(longitudeField.getText().trim());
                double lat = Double.parseDouble(latitudeField.getText().trim());
                String name = nameField.getText().trim();
                String address = addressField.getText().trim();
                String description = descriptionField.getText().trim();
                if (!Double.isFinite(lon) || !Double.isFinite(lat) || name.isEmpty() || address.isEmpty()
                        || description.isEmpty()) {
                    JOptionPane.showMessageDialog(null, "Invalid input. Please enter valid data.");
                    return;
                }
                GPS_point.Date cr_date = getDateTimeNow();
                GPS_point.Date ed_date = cr_date;
                int newId = ++maxId;
                GPS_point gps_point = new GPS_point(lon, lat, newId, name, description, address, cr_date, ed_date);
                boolean result = retriever.insert(gps_point);
                if (result) {
                    JOptionPane.showMessageDialog(this, "GPS point has been added", "Notification",
                            JOptionPane.INFORMATION_MESSAGE);
                    resultListModel.addElement(gps_point);
                } else {
                    JOptionPane.showMessageDialog(this,
                            "Failed to add GPS point. Duplicate count at 2 before insertion", "Error",
                            JOptionPane.ERROR_MESSAGE);
                    maxId = maxId - 1;
                }
                updateHeaderInfo();

            } catch (NumberFormatException ex) {
                JOptionPane.showMessageDialog(this, "Please enter valid data", "Input Error",
                        JOptionPane.ERROR_MESSAGE);
            }

        });

        bottomPanel.revalidate();
        bottomPanel.repaint();

    }

    /**
     * Searching for a point with lon and lat parameters and editing it
     */
    private void editPoint() {
        bottomPanel.removeAll();

        bottomPanel.add(new JLabel("enter Longtitude and latitute:"));
        JTextField longitudeField = new JTextField(10);
        JTextField latitudeField = new JTextField(10);
        bottomPanel.add(longitudeField);
        bottomPanel.add(latitudeField);

        JButton acceptButton = new JButton("Accept");
        bottomPanel.add(acceptButton);

        JButton editButton = new JButton("Edit");
        bottomPanel.add(editButton);

        acceptButton.addActionListener(e -> {

            try {

                double lon = Double.parseDouble(longitudeField.getText().trim());
                double lat = Double.parseDouble(latitudeField.getText().trim());
                java.util.List<GPS_point> results = retriever.findByCoordinates(lon, lat);
                resultListModel.clear();
                for (GPS_point gps_point : results) {
                    resultListModel.addElement(gps_point);
                }
                updateHeaderInfo();

            } catch (NumberFormatException ex) {
                JOptionPane.showMessageDialog(this, "Please enter valid Lat and Lon", "Input Error",
                        JOptionPane.ERROR_MESSAGE);
            }

        });

        editButton.addActionListener(e -> {

            if (resultList.getSelectedValuesList().isEmpty() || resultList.getSelectedValuesList().size() > 1) {
                JOptionPane.showMessageDialog(this, "Please select exactly one result", "Input Error",
                        JOptionPane.ERROR_MESSAGE);
                return;
            }
            GPS_point selectedPoint = resultList.getSelectedValuesList().get(0);
            bottomPanel.removeAll();

            bottomPanel.add(new JLabel("enter Name:"));
            JTextField nameField = new JTextField(10);
            nameField.setText(selectedPoint.getName());
            bottomPanel.add(nameField);
            bottomPanel.add(new JLabel("enter address:"));
            JTextField addressField = new JTextField(10);
            addressField.setText(selectedPoint.getAddress());
            bottomPanel.add(addressField);
            bottomPanel.add(new JLabel("enter description:"));
            JTextField descriptionField = new JTextField(10);
            descriptionField.setText(selectedPoint.getDescription());
            bottomPanel.add(descriptionField);

            JButton acceptButton1 = new JButton("Accept");
            bottomPanel.add(acceptButton1);

            bottomPanel.revalidate();
            bottomPanel.repaint();

            acceptButton1.addActionListener(e1 -> {

                String name = nameField.getText().trim();
                String address = addressField.getText().trim();
                String description = descriptionField.getText().trim();
                int id = selectedPoint.getId();
                double lon = selectedPoint.getLon();
                double lat = selectedPoint.getLat();
                GPS_point.Date cr_date = selectedPoint.getCr_date();
                GPS_point.Date ed_date = getDateTimeNow();

                if (name.isEmpty() || address.isEmpty() || description.isEmpty()) {
                    JOptionPane.showMessageDialog(null, "Invalid input. Please enter valid data.");
                    return;
                }

                GPS_point newPoint = new GPS_point(lon, lat, id, name, description, address, cr_date, ed_date);
                if (!retriever.updatePoint(newPoint)) {
                    JOptionPane.showMessageDialog(this, "GPS point could not be edited.", "Input Error",
                            JOptionPane.ERROR_MESSAGE);
                    return;
                }

                int index = resultListModel.indexOf(selectedPoint);
                if (index != -1) {
                    resultListModel.set(index, newPoint);
                    resultList.setSelectedIndex(index);
                }

                JOptionPane.showMessageDialog(this, "GPS point has been edited", "Success",
                        JOptionPane.INFORMATION_MESSAGE);
                updateHeaderInfo();

            });

        });

        bottomPanel.revalidate();
        bottomPanel.repaint();
    }

    /**
     * Search for a point using lon and lat parameters
     */
    private void findByCoords() {
        bottomPanel.removeAll();

        bottomPanel.add(new JLabel("Lat: "));
        JTextField CoordField1 = new JTextField(5);
        bottomPanel.add(CoordField1);

        bottomPanel.add(new JLabel("Lon: "));
        JTextField CoordField2 = new JTextField(5);
        bottomPanel.add(CoordField2);

        JButton acceptButton = new JButton("Accept");
        bottomPanel.add(acceptButton);

        acceptButton.addActionListener(e -> {

            try {
                double lat = Double.parseDouble(CoordField1.getText().trim());
                double lon = Double.parseDouble(CoordField2.getText().trim());

                if (Double.isNaN(lat) || Double.isInfinite(lat) || Double.isNaN(lon) || Double.isInfinite(lon)) {
                    throw new NumberFormatException();
                }

                List<GPS_point> found = retriever.findByCoordinates(lon, lat);
                resultListModel.clear();
                if (found.isEmpty()) {
                    JOptionPane.showMessageDialog(this, "No GPS points found at these coordinates.", "Info",
                            JOptionPane.INFORMATION_MESSAGE);
                } else {
                    resultListModel.addAll(found);
                }
                updateHeaderInfo();

            } catch (NumberFormatException ex) {
                JOptionPane.showMessageDialog(this, "Please enter valid double values for Lat and Lot", "Input Error",
                        JOptionPane.ERROR_MESSAGE);
            }

        });

        bottomPanel.revalidate();
        bottomPanel.repaint();

    }

    /**
     * Searching for a point using the ID parameter
     */
    private void findById() {
        bottomPanel.removeAll();

        bottomPanel.add(new JLabel("ID: "));
        JTextField idField = new JTextField(5);
        bottomPanel.add(idField);

        JButton acceptButton = new JButton("Accept");
        bottomPanel.add(acceptButton);

        acceptButton.addActionListener(e -> {

            try {
                int id = Integer.parseInt(idField.getText().trim());

                resultListModel.clear();
                GPS_point found = retriever.findById(id);
                if (found != null) {
                    resultListModel.addElement(found);
                } else {
                    JOptionPane.showMessageDialog(this, "Point with ID " + id + " was not found.", "Not Found",
                            JOptionPane.INFORMATION_MESSAGE);
                }

                updateHeaderInfo();

            } catch (NumberFormatException ex) {
                JOptionPane.showMessageDialog(this, "Please enter valid number to generate", "Input Error",
                        JOptionPane.ERROR_MESSAGE);
            }

        });

        bottomPanel.revalidate();
        bottomPanel.repaint();

    }

    /**
     * Sequential print of both the hash files
     */
    private void printAll() {
        bottomPanel.removeAll();

        refreshListAndMaxId();
        updateHeaderInfo();

        JButton showBlocksBtn = new JButton("Show Sequential Blocks (ID & Pair)");
        bottomPanel.add(showBlocksBtn);

        showBlocksBtn.addActionListener(e -> showSequentialBlocksDialog());

        bottomPanel.revalidate();
        bottomPanel.repaint();
    }

    /**
     * Helper method for showing the sequential print dialog
     */
    private void showSequentialBlocksDialog() {
        if (retriever == null) {
            return;
        }

        JTextArea idArea = new JTextArea(retriever.getPrimarySequentialReport());
        idArea.setEditable(false);

        JTextArea pairArea = new JTextArea(retriever.getPairSequentialReport());
        pairArea.setEditable(false);

        JTabbedPane tabs = new JTabbedPane();
        tabs.addTab("Primary ID Hash (_id.bin)", new JScrollPane(idArea));
        tabs.addTab("Coordinate Pair Hash (_pair.bin)", new JScrollPane(pairArea));

        JDialog dialog = new JDialog(this, "Sequential Block Dump", false);
        dialog.setSize(950, 650);
        dialog.setLocationRelativeTo(this);
        dialog.add(tabs);
        dialog.setVisible(true);
    }

    /**
     * Generating a set amount of points into the hash file
     */
    private void generatePoints() {
        bottomPanel.removeAll();

        bottomPanel.add(new JLabel("Number of points: "));
        JTextField nField = new JTextField(5);
        bottomPanel.add(nField);

        bottomPanel.add(new JLabel("Lat. lower and upper in deg.: "));
        JTextField minXField = new JTextField(8);
        bottomPanel.add(minXField);
        JTextField maxXField = new JTextField(8);
        bottomPanel.add(maxXField);

        bottomPanel.add(new JLabel("Lon. lower and upper bounds in deg.: "));
        JTextField minYField = new JTextField(8);
        bottomPanel.add(minYField);
        JTextField maxYField = new JTextField(8);
        bottomPanel.add(maxYField);

        JButton acceptButton = new JButton("Accept");
        bottomPanel.add(acceptButton);

        acceptButton.addActionListener(e -> {

            try {
                int n = Integer.parseInt(nField.getText());
                double minXl = Double.parseDouble(minXField.getText());
                double maxXl = Double.parseDouble(maxXField.getText());
                double minYl = Double.parseDouble(minYField.getText());
                double maxYl = Double.parseDouble(maxYField.getText());

                if (minXl > maxXl || minYl > maxYl || n <= 0) {
                    JOptionPane.showMessageDialog(this, "Invalid bounds or number of points", "Error",
                            JOptionPane.ERROR_MESSAGE);
                    return;
                }

                GPSGenerator gen = new GPSGenerator();
                java.util.List<GPS_point> gpsPoints = List.of();
                gpsPoints = gen.generatePoints(maxId, n, minYl, maxYl, minXl, maxXl);

                int inserted = 0;
                for (GPS_point gps_point : gpsPoints) {
                    if (retriever.insert(gps_point)) {
                        inserted++;

                        if (gps_point.getId() > maxId) {
                            maxId = gps_point.getId();
                        }

                        if (resultListModel.size() < MAX_LIST_SIZE) {
                            resultListModel.addElement(gps_point);
                        }
                    }

                }
                if (n != inserted) {
                    JOptionPane.showMessageDialog(this,
                            (n - inserted) + " out of " + n
                                    + " GPS points could not be added due to duplicate coordinates (more than 2).",
                            "Notification", JOptionPane.INFORMATION_MESSAGE);
                } else {
                    JOptionPane.showMessageDialog(this, " All " + n + " GPS points have been added", "Notification",
                            JOptionPane.INFORMATION_MESSAGE);
                }

                updateHeaderInfo();

            } catch (NumberFormatException ex) {
                JOptionPane.showMessageDialog(this, "Please enter valid number to generate", "Input Error",
                        JOptionPane.ERROR_MESSAGE);
            }

        });

        bottomPanel.revalidate();
        bottomPanel.repaint();
    }

    /**
     * Creating a binary files for the hashes
     */
    private int createBin() {
        JTextField dirField = new JTextField(System.getProperty("user.dir"), 26);
        JButton browseBtn = new JButton("Browse...");
        JTextField nameField = new JTextField("hash_data", 20);
        JTextField factorField = new JTextField("5", 8);

        browseBtn.addActionListener(ev -> {
            Window parentWindow = SwingUtilities.getWindowAncestor(browseBtn);
            File currentDir = new File(dirField.getText().trim());
            if (!currentDir.exists() || !currentDir.isDirectory()) {
                currentDir = new File(System.getProperty("user.dir"));
            }
            JFileChooser chooser = new JFileChooser(currentDir);
            chooser.setDialogTitle("Select folder for new hash files");
            chooser.setFileSelectionMode(JFileChooser.DIRECTORIES_ONLY);
            chooser.setAcceptAllFileFilterUsed(false);
            if (chooser.showOpenDialog(parentWindow) == JFileChooser.APPROVE_OPTION) {
                File selectedDir = chooser.getSelectedFile();
                if (selectedDir != null) {
                    dirField.setText(selectedDir.getAbsolutePath());
                }
            }
        });

        JPanel dirPanel = new JPanel(new BorderLayout(5, 0));
        dirPanel.add(dirField, BorderLayout.CENTER);
        dirPanel.add(browseBtn, BorderLayout.EAST);

        JPanel formPanel = new JPanel();

        formPanel.add(new JLabel("Folder:"));
        formPanel.add(dirPanel);

        formPanel.add(new JLabel("Base file name:"));
        formPanel.add(nameField);

        formPanel.add(new JLabel("Block factor:"));
        formPanel.add(factorField);

        int result = JOptionPane.showConfirmDialog(this, formPanel, "Create New Hash (.bin)",
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);

        if (result != JOptionPane.OK_OPTION) {
            return -1;
        }

        String dirPath = dirField.getText().trim();
        String rawName = nameField.getText().trim();
        String factorStr = factorField.getText().trim();

        if (dirPath.isEmpty() || rawName.isEmpty() || factorStr.isEmpty()) {
            JOptionPane.showMessageDialog(this, "All fields must be filled in!", "Error", JOptionPane.ERROR_MESSAGE);
            return -1;
        }

        String cleanName = rawName;
        String lowerName = cleanName.toLowerCase();
        if (lowerName.endsWith("_id.bin")) {
            cleanName = cleanName.substring(0, cleanName.length() - 7);
        } else if (lowerName.endsWith("_pair.bin")) {
            cleanName = cleanName.substring(0, cleanName.length() - 9);
        } else if (lowerName.endsWith(".bin")) {
            cleanName = cleanName.substring(0, cleanName.length() - 4);
        }

        if (cleanName.isBlank()) {
            JOptionPane.showMessageDialog(this, "Invalid file name!", "Error", JOptionPane.ERROR_MESSAGE);
            return -1;
        }

        try {
            int blockFactor = Integer.parseInt(factorStr);
            if (blockFactor <= 0) {
                throw new NumberFormatException();
            }

            File dir = new File(dirPath);
            if (!dir.exists() && !dir.mkdirs()) {
                JOptionPane.showMessageDialog(this, "Target folder does not exist and could not be created!", "Error",
                        JOptionPane.ERROR_MESSAGE);
                return -1;
            }

            File primaryBin = new File(dir, cleanName + "_id.bin");
            File primaryMeta = new File(dir, cleanName + "_id.csv");
            File pairBin = new File(dir, cleanName + "_pair.bin");
            File pairMeta = new File(dir, cleanName + "_pair.csv");

            if (primaryBin.exists() || primaryMeta.exists() || pairBin.exists() || pairMeta.exists()) {
                int confirm = JOptionPane.showConfirmDialog(
                        this,
                        "Hash files for this base name already exist:\n"
                                + primaryBin.getName() + ", " + primaryMeta.getName() + "\n"
                                + pairBin.getName() + ", " + pairMeta.getName() + "\n\n"
                                + "Do you want to overwrite them?",
                        "Confirm Overwrite",
                        JOptionPane.YES_NO_OPTION,
                        JOptionPane.WARNING_MESSAGE);
                if (confirm != JOptionPane.YES_OPTION) {
                    return -1;
                }
            }

            if (this.retriever != null) {
                try {
                    this.retriever.close();
                } catch (Exception ignored) {
                }
                this.retriever = null;
            }

            if (primaryBin.exists() && !primaryBin.delete()) {
                throw new IOException("Could not overwrite file: " + primaryBin.getName());
            }
            if (primaryMeta.exists() && !primaryMeta.delete()) {
                throw new IOException("Could not overwrite file: " + primaryMeta.getName());
            }
            if (pairBin.exists() && !pairBin.delete()) {
                throw new IOException("Could not overwrite file: " + pairBin.getName());
            }
            if (pairMeta.exists() && !pairMeta.delete()) {
                throw new IOException("Could not overwrite file: " + pairMeta.getName());
            }

            HashPairRetriever pairRetriever = new HashPairRetriever(primaryBin, primaryMeta, pairBin, pairMeta,
                    blockFactor);
            pairRetriever.saveMetadata();

            this.retriever = pairRetriever;
            this.fileName = primaryBin.getName();

            refreshListAndMaxId();
            updateHeaderInfo();

            cardLayout.show(container, "MAIN_SCENE");
            return 0;
        } catch (NumberFormatException ex) {
            JOptionPane.showMessageDialog(this, "Invalid block factor. Must be a positive integer.", "Error",
                    JOptionPane.ERROR_MESSAGE);
            return -1;
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "Error creating hash file: " + ex.getMessage(), "Error",
                    JOptionPane.ERROR_MESSAGE);
            return -1;
        }
    }

    /**
     * Loading data from a CSV file
     */
    private int loadCSVData() {
        JFileChooser fileChooser = new JFileChooser(new File(System.getProperty("user.dir")));
        fileChooser.setDialogTitle("Select CSV data file to import");
        fileChooser.setFileFilter(new FileNameExtensionFilter("CSV Data Files (*.csv)", "csv"));

        if (fileChooser.showOpenDialog(this) != JFileChooser.APPROVE_OPTION) {
            return -1;
        }

        File csvFile = fileChooser.getSelectedFile();
        if (!csvFile.exists()) {
            JOptionPane.showMessageDialog(this, "Selected CSV file does not exist!", "Error",
                    JOptionPane.ERROR_MESSAGE);
            return -1;
        }

        String factorStr = JOptionPane.showInputDialog(this, "Enter block factor for new hash file:", "5");
        if (factorStr == null || factorStr.isBlank()) {
            return -1;
        }

        try {
            int blockFactor = Integer.parseInt(factorStr.trim());
            if (blockFactor <= 0) {
                throw new NumberFormatException();
            }

            String basePath = csvFile.getAbsolutePath().replaceAll("(?i)\\.csv$", "");
            File primaryBin = new File(basePath + "_id.bin");
            File primaryMeta = new File(basePath + "_id.csv");
            File pairBin = new File(basePath + "_pair.bin");
            File pairMeta = new File(basePath + "_pair.csv");

            if (primaryBin.exists())
                primaryBin.delete();
            if (primaryMeta.exists())
                primaryMeta.delete();
            if (pairBin.exists())
                pairBin.delete();
            if (pairMeta.exists())
                pairMeta.delete();

            HashPairRetriever pairRetriever = new HashPairRetriever(primaryBin, primaryMeta, pairBin, pairMeta,
                    blockFactor);
            int inserted = pairRetriever.insertCSV(csvFile.getAbsolutePath());
            if (inserted < 0) {
                pairRetriever.close();
                JOptionPane.showMessageDialog(this, "Error reading CSV data!", "Error", JOptionPane.ERROR_MESSAGE);
                return -1;
            }
            pairRetriever.saveMetadata();

            if (this.retriever != null) {
                try {
                    this.retriever.close();
                } catch (Exception ignored) {
                }
            }

            this.retriever = pairRetriever;
            this.fileName = primaryBin.getName();

            refreshListAndMaxId();
            updateHeaderInfo();

            cardLayout.show(container, "MAIN_SCENE");
            JOptionPane.showMessageDialog(this,
                    "Imported " + retriever.size() + " records from CSV!\n" + "ID hash: " + primaryBin.getName() + " / "
                            + primaryMeta.getName() + "\n" + "Pair hash: " + pairBin.getName() + " / "
                            + pairMeta.getName(),
                    "Import Successful", JOptionPane.INFORMATION_MESSAGE);
            return 0;

        } catch (NumberFormatException ex) {
            JOptionPane.showMessageDialog(this, "Invalid block factor. Must be a positive integer.", "Error",
                    JOptionPane.ERROR_MESSAGE);
            return -1;
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "Error importing CSV: " + ex.getMessage(), "Error",
                    JOptionPane.ERROR_MESSAGE);
            return -1;
        }
    }

    /**
     * Loading a binary file
     */
    private int loadBin() {
        JFileChooser fileChooser = new JFileChooser(new File(System.getProperty("user.dir")));
        fileChooser.setFileFilter(new FileNameExtensionFilter("Binary Data Files (*.bin)", "bin"));

        if (fileChooser.showOpenDialog(this) != JFileChooser.APPROVE_OPTION) {
            return -1;
        }

        File selectedBin = fileChooser.getSelectedFile();
        if (!selectedBin.exists()) {
            JOptionPane.showMessageDialog(this, "File does not exist!", "Error", JOptionPane.ERROR_MESSAGE);
            return -1;
        }

        String absPath = selectedBin.getAbsolutePath();
        String basePath;
        if (absPath.matches("(?i).*_id\\.bin$")) {
            basePath = absPath.replaceAll("(?i)_id\\.bin$", "");
        } else if (absPath.matches("(?i).*_pair\\.bin$")) {
            basePath = absPath.replaceAll("(?i)_pair\\.bin$", "");
        } else {
            basePath = absPath.replaceAll("(?i)\\.bin$", "");
        }

        File primaryBin = new File(basePath + "_id.bin");
        File primaryMeta = new File(basePath + "_id.csv");
        File pairBin = new File(basePath + "_pair.bin");
        File pairMeta = new File(basePath + "_pair.csv");

        if (!primaryBin.exists() || !primaryMeta.exists() || !pairBin.exists() || !pairMeta.exists()) {
            JOptionPane.showMessageDialog(this,
                    "Required hash files were not found for base name:\n"
                            + primaryBin.getName() + ", " + primaryMeta.getName() + "\n"
                            + pairBin.getName() + ", " + pairMeta.getName(),
                    "Error", JOptionPane.ERROR_MESSAGE);
            return -1;
        }

        try {
            int blockFactor = 5;
            try (BufferedReader br = new BufferedReader(new FileReader(primaryMeta))) {
                String header = br.readLine();
                if (header != null) {
                    String[] parts = header.split(";");
                    if (parts.length >= 3) {
                        blockFactor = Integer.parseInt(parts[2].trim());
                    }
                }
            }

            HashPairRetriever pairRetriever = new HashPairRetriever(primaryBin, primaryMeta, pairBin, pairMeta,
                    blockFactor);
            pairRetriever.loadMetadata();

            if (this.retriever != null) {
                try {
                    this.retriever.close();
                } catch (Exception ignored) {
                }
            }

            this.retriever = pairRetriever;
            this.fileName = primaryBin.getName();
            refreshListAndMaxId();
            updateHeaderInfo();

            cardLayout.show(container, "MAIN_SCENE");
            return 0;
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "Error loading hash: " + ex.getMessage(), "Error",
                    JOptionPane.ERROR_MESSAGE);
            return -1;
        }
    }

    /**
     * Saving the current hashing into a CSV
     */
    private void saveToCSV() {
        if (retriever == null || retriever.size() == 0) {
            JOptionPane.showMessageDialog(this, "There is no data to save!", "Warning", JOptionPane.WARNING_MESSAGE);
            return;
        }
        String defaultName = (fileName != null) ? fileName.replaceAll("(?i)(_id)?\\.bin$", "_export.csv")
                : "output.csv";
        String chosenName = JOptionPane.showInputDialog(this, "Enter CSV path:", defaultName);
        if (chosenName == null || chosenName.isBlank()) {
            return;
        }

        if (retriever.saveToCSV(chosenName.trim()) == 0) {
            JOptionPane.showMessageDialog(this, "Saved to CSV successfully!");
        } else {
            JOptionPane.showMessageDialog(this, "Error saving CSV!", "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    /**
     * Saving the meta data of the hash file
     */
    private void saveData() {
        if (retriever == null) {
            JOptionPane.showMessageDialog(this, "No hash structure loaded!", "Warning", JOptionPane.WARNING_MESSAGE);
            return;
        }
        try {
            retriever.saveMetadata();
            JOptionPane.showMessageDialog(this, "Data and tree metadata saved successfully!", "Success",
                    JOptionPane.INFORMATION_MESSAGE);
        } catch (IOException ex) {
            JOptionPane.showMessageDialog(this, "Error saving metadata: " + ex.getMessage(), "Error",
                    JOptionPane.ERROR_MESSAGE);
        }
    }

    /**
     * Saves the meta data
     */
    private void saveMetadata() {
        if (retriever != null) {
            try {
                retriever.saveMetadata();
            } catch (IOException ignored) {
            }
        }
    }



    /**
     * Refreshes the search list and maxId value in the UI
     */
    private void refreshListAndMaxId() {
        resultListModel.clear();
        int highestId = 0;
        if (retriever != null) {
            List<GPS_point> records = retriever.getRecords(MAX_LIST_SIZE);
            for (GPS_point pt : records) {
                if (pt.getId() > highestId) {
                    highestId = pt.getId();
                }
            }
            resultListModel.addAll(records);
        }
        this.maxId = highestId;
    }


    public static GPS_point.Date getDateTimeNow() {
        LocalDateTime now = LocalDateTime.now();
        return new GPS_point.Date(
                now.getDayOfMonth(),
                now.getMonthValue(),
                now.getYear(),
                now.getHour(),
                now.getMinute(),
                now.getSecond());
    }


    /**
     * Updates the header info in the UI
     */
    private void updateHeaderInfo() {
        fileLabel.setText("File: " + (fileName != null ? fileName : "None"));
        structureLabel.setText("Structure: Dynamic Hash. (ID + Pair)");
        sizeLabel.setText("Size: " + (retriever != null ? retriever.size() : 0)
                + " (Pairs: " + (retriever != null ? retriever.pairCount() : 0) + ")");
        idLabel.setText("max ID: " + maxId);
    }
}
