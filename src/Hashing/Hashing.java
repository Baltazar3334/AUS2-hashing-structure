package Hashing;

import java.io.*;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.BitSet;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Core class to save data into a hashed bit file.
 *
 * Represents a trie tree structure with splitting according to a bit at the
 * depth position of the hash
 *
 * @param <T> the type of data stored in the database
 */
public class Hashing<T extends IData<T>> {

    private final int blockFactor;
    private final Class<T> classType;
    private final RandomAccessFile file;
    private final int blockSize;
    private final int maxHashSize;
    private final File dataFile;

    private int size;

    private TreeNode root;
    private long blockCount;

    /**
     * Constructors for string, file and randomAccessFile file formats.
     */
    public Hashing(String fileName, int blockFactor, Class<T> classType) throws FileNotFoundException {
        this(new File(fileName), blockFactor, classType);
    }

    public Hashing(File file, int blockFactor, Class<T> classType) throws FileNotFoundException {
        this(new RandomAccessFile(file, "rw"), blockFactor, classType, file);
    }

    public Hashing(RandomAccessFile file, int blockFactor, Class<T> classType) {
        this(file, blockFactor, classType, null);
    }

    public Hashing(RandomAccessFile file, int blockFactor, Class<T> classType, File dataFile) {
        this.blockFactor = blockFactor;
        this.classType = classType;
        this.file = file;
        this.dataFile = dataFile;

        Block<T> dummy = new Block<T>(blockFactor, classType, 0);
        this.blockSize = dummy.getSize();

        try {
            T sample = classType.getDeclaredConstructor().newInstance();
            this.maxHashSize = sample.getHashSize();
        } catch (Exception e) {
            throw new RuntimeException("Nepodarilo sa ziskat velkost hashu z triedy " + classType.getName(), e);
        }
        if (this.maxHashSize <= 0) {
            throw new IllegalArgumentException("Velkost hashu musi byt kladna: " + this.maxHashSize);
        }

        this.root = new TreeNode(0L, 0, null);
        this.blockCount = 1L;

        size = 0;

        // Iba ak je subor novy/prazdny inicializujem nulty blok na disku.
        // Ak uz subor existoval a obsahuje data neprepisujem nulty blok prazdnym blokom
        try {
            if (file.length() == 0L) {
                writeBlock(dummy, 0L);
            }
        } catch (IOException e) {
            writeBlock(dummy, 0L);
        }
    }

    /**
     * Finds the parameter data in the tree and returns it if it exists
     */
    public T Find(T data) {
        if (root == null || data == null) {
            return null;
        }

        BitSet hash = data.getHash();
        TreeNode current = root;

        while (!current.isLeaf()) {
            boolean bit = hash.get(current.getDepth());
            current = current.getChild(bit);
            if (current == null) {
                return null;
            }
        }

        // Ak list zatial nema alokovany blok na disku, zaznam sa v subore urcite
        // nenachadza
        if (current.getBlockOffset() == -1L) {
            return null;
        }

        Block<T> block = readBlock(current.getBlockOffset());
        return block.findRecord(data);
    }

    /**
     * Updates an existing record matching data (by hash and myEquals) in-place on
     * its block index on disk.
     * Returns true if the record was found and updated, false otherwise.
     */
    public boolean update(T data) {
        if (root == null || data == null) {
            return false;
        }

        BitSet hash = data.getHash();
        TreeNode current = root;

        while (!current.isLeaf()) {
            boolean bit = hash.get(current.getDepth());
            current = current.getChild(bit);
            if (current == null) {
                return false;
            }
        }

        if (current.getBlockOffset() == -1L) {
            return false;
        }

        Block<T> block = readBlock(current.getBlockOffset());
        if (!block.updateRecord(data)) {
            return false;
        }

        writeBlock(block, current.getBlockOffset());
        return true;
    }

    /**
     * Inserts the parameter data into the hash file
     */
    public boolean insert(T data) {
        if (data == null) {
            return false;
        }

        BitSet hash = data.getHash();
        TreeNode leaf = root;

        while (!leaf.isLeaf()) {
            leaf = leaf.getChild(hash.get(leaf.getDepth()));
        }

        // Ak sme narazili na list ktory zatial nema blok na disku alokujeme ho az
        // teraz
        if (leaf.getBlockOffset() == -1L) {
            long newOffset = blockCount * (long) blockSize;
            blockCount++;
            leaf.setBlockOffset(newOffset);

            Block<T> newBlock = new Block<T>(blockFactor, classType, leaf.getDepth());
            newBlock.insertRecord(data);
            writeBlock(newBlock, newOffset);
            size++;
            return true;
        }

        Block<T> block = readBlock(leaf.getBlockOffset());

        // Kontrola duplicity
        if (block.findRecord(data) != null) {
            return false;
        }

        if (!block.isFull()) {
            block.insertRecord(data);
            writeBlock(block, leaf.getBlockOffset());
            size++;
            return true;
        }

        splitAndInsert(leaf, block, data);
        size++;
        return true;
    }

    /**
     * Divides a leaf node and distributes the data into new nodes until all the
     * data is distributed.
     */
    public void splitAndInsert(TreeNode leaf, Block<T> block, T data) {
        ArrayList<T> toDistribute = block.getValidRecords();
        toDistribute.add(data);

        TreeNode currentLeaf = leaf;

        while (true) {
            int depth = currentLeaf.getDepth();

            // Ochrana proti nekonecnej slucke pri kolizii hashu alebo viacerych rovnakych
            // klucoch
            if (depth >= maxHashSize) {
                throw new IllegalStateException("Hlbka stromu dosiahla maximalnu velkost hashu (" + maxHashSize
                        + " bitov). Nastala kolizia hashu alebo data nie je mozne dalej rozdelit.");
            }

            ArrayList<T> leftRecords = new ArrayList<>();
            ArrayList<T> rightRecords = new ArrayList<>();

            // Rozdelime data podla bitu na danej hlbke
            for (T record : toDistribute) {
                boolean bit = record.getHash().get(depth);
                if (!bit) {
                    leftRecords.add(record); // bit 0 = lava strana
                } else {
                    rightRecords.add(record); // bit 1 = prava strana
                }
            }

            long currentOffset = currentLeaf.getBlockOffset();

            // 1. Pripad: Vsetky data spadli dolava
            if (rightRecords.isEmpty()) {
                TreeNode leftChild = new TreeNode(currentOffset, depth + 1, currentLeaf);
                TreeNode rightChild = new TreeNode(-1L, depth + 1, currentLeaf); // nealokovany

                currentLeaf.setLeft(leftChild);
                currentLeaf.setRight(rightChild);
                currentLeaf.setBlockOffset(-1L); // node uz nie je listova

                if (leftRecords.size() > blockFactor) {
                    currentLeaf = leftChild;
                    toDistribute = leftRecords;
                    continue; // lava strana sa deli dalej
                } else {
                    Block<T> leftBlock = new Block<T>(blockFactor, classType, depth + 1);
                    for (T r : leftRecords) {
                        leftBlock.insertRecord(r);
                    }
                    writeBlock(leftBlock, currentOffset);
                    break;
                }
            }

            // 2. Pripad: Vsetky dáta spadli doprava
            if (leftRecords.isEmpty()) {
                TreeNode leftChild = new TreeNode(-1L, depth + 1, currentLeaf); // nealokovany
                TreeNode rightChild = new TreeNode(currentOffset, depth + 1, currentLeaf);

                currentLeaf.setLeft(leftChild);
                currentLeaf.setRight(rightChild);
                currentLeaf.setBlockOffset(-1L); // node uz nie je listova

                if (rightRecords.size() > blockFactor) {
                    currentLeaf = rightChild;
                    toDistribute = rightRecords;
                    continue; // prava strana sa deli dalej
                } else {
                    Block<T> rightBlock = new Block<T>(blockFactor, classType, depth + 1);
                    for (T r : rightRecords) {
                        rightBlock.insertRecord(r);
                    }
                    writeBlock(rightBlock, currentOffset);
                    break;
                }
            }

            // 3. Pripad: Data sa rozdelili do oboch stran
            long rightOffset = blockCount * (long) blockSize;
            blockCount++;

            TreeNode leftChild = new TreeNode(currentOffset, depth + 1, currentLeaf);
            TreeNode rightChild = new TreeNode(rightOffset, depth + 1, currentLeaf);

            currentLeaf.setLeft(leftChild);
            currentLeaf.setRight(rightChild);
            currentLeaf.setBlockOffset(-1L); // node uz nie je listova

            // obe strany sa musia zmestit lebo jeden list delime do dvoch ktore spolu maju
            // vacsiu velkost ako ten list
            Block<T> leftBlock = new Block<T>(blockFactor, classType, depth + 1);
            for (T r : leftRecords) {
                leftBlock.insertRecord(r);
            }
            writeBlock(leftBlock, currentOffset);

            Block<T> rightBlock = new Block<T>(blockFactor, classType, depth + 1);
            for (T r : rightRecords) {
                rightBlock.insertRecord(r);
            }
            writeBlock(rightBlock, rightOffset);

            break;
        }
    }



    /**
     * Deletes the parameter data from the hash if it exists and merges sibling
     * nodes if possible.
     */
    public T delete(T data) {
        if (root == null || data == null) {
            return null;
        }

        BitSet hash = data.getHash();
        TreeNode current = root;

        // hladanie prislusneho listu v strome
        while (!current.isLeaf()) {
            boolean bit = hash.get(current.getDepth());
            current = current.getChild(bit);
            if (current == null) {
                // ak nenajdem dany bit tak vratime null
                return null;
            }
        }

        // ak najdem list ale nema alokovany blok vratime null
        if (current.getBlockOffset() == -1L) {
            return null;
        }

        // nacitam blok z disku a pokusim sa record vymazat
        Block<T> currentBlock = readBlock(current.getBlockOffset());
        T removed = currentBlock.removeRecord(data);

        if (removed == null) {
            return null;
        }

        // zapisem upraveny blok spat na disk a znizim pocet zaznamov
        writeBlock(currentBlock, current.getBlockOffset());
        size--;

        // zlucovanie surodeneckych listov smerom hore ku korenu
        while (current != root) {
            TreeNode parent = current.getParent();
            if (parent == null) {
                break;
            }

            TreeNode sibling = (parent.getLeft() == current) ? parent.getRight() : parent.getLeft();
            if (sibling == null || !sibling.isLeaf()) {
                // surodenec je vnutorny uzol neda sa zlucit
                break;
            }

            long currentOffset = current.getBlockOffset();
            long siblingOffset = sibling.getBlockOffset();

            ArrayList<T> currentRecords = (currentOffset != -1L)
                    ? currentBlock.getValidRecords()
                    : new ArrayList<>();

            Block<T> siblingBlock = (siblingOffset != -1L) ? readBlock(siblingOffset) : null;
            ArrayList<T> siblingRecords = (siblingBlock != null)
                    ? siblingBlock.getValidRecords()
                    : new ArrayList<>();

            if (currentRecords.size() + siblingRecords.size() > blockFactor) {
                // spolu sa nezmestia do jedneho bloku
                break;
            }

            // urcim zachovany a uvolneny offset (zachovam mensi offset)
            long keptOffset;
            long freedOffset;
            if (currentOffset != -1L && siblingOffset != -1L) {
                keptOffset = Math.min(currentOffset, siblingOffset);
                freedOffset = Math.max(currentOffset, siblingOffset);
            } else if (currentOffset != -1L) {
                keptOffset = currentOffset;
                freedOffset = -1L;
            } else {
                keptOffset = siblingOffset;
                freedOffset = -1L;
            }

            Block<T> mergedBlock = new Block<T>(blockFactor, classType, parent.getDepth());
            for (T rec : currentRecords) {
                mergedBlock.insertRecord(rec);
            }
            for (T rec : siblingRecords) {
                mergedBlock.insertRecord(rec);
            }

            if (keptOffset != -1L) {
                writeBlock(mergedBlock, keptOffset);
            }

            // rodic sa stava listom a odpojim oba listy
            parent.setLeft(null);
            parent.setRight(null);
            parent.setBlockOffset(keptOffset);

            // uvolnim nepotrebny druhy blok a skratime subor
            if (freedOffset != -1L) {
                freeBlock(freedOffset);
            }

            current = parent;
            currentBlock = mergedBlock;
        }

        // Ak list (ktory nie je koren) zostal prazdny a nemohol sa zlucit (surodenec je
        // vnutorny uzol)
        // uvolnim jeho blok a nastavim offset na -1L, aby kazdy alokovany blok na
        // disku mal aspon 1 zaznam.
        if (current != root && currentBlock.isEmpty() && current.getBlockOffset() != -1L) {
            long emptyOffset = current.getBlockOffset();
            current.setBlockOffset(-1L);
            freeBlock(emptyOffset);
        }

        return removed;
    }

    /**
     * Frees a block at freedOffset by transferring the last block of the file to that position
     */
    private void freeBlock(long freedOffset) {
        if (freedOffset < 0 || blockCount <= 0) {
            return;
        }
        long lastOffset = (blockCount - 1) * (long) blockSize;
        if (freedOffset != lastOffset) {
            Block<T> lastBlock = readBlock(lastOffset);
            TreeNode lastLeaf = findLeafByOffset(lastBlock, lastOffset);
            if (lastLeaf != null) {
                writeBlock(lastBlock, freedOffset);
                lastLeaf.setBlockOffset(freedOffset);
            }
        }
        blockCount--;
        try {
            file.setLength(blockCount * (long) blockSize);
        } catch (IOException ex) {
            Logger.getLogger(Hashing.class.getName()).log(Level.SEVERE, null, ex);
        }
    }

    /**
     * Finds the leaf TreeNode owning targetOffset through the hash of the
     * first record in the block.
     */
    private TreeNode findLeafByOffset(Block<T> block, long targetOffset) {
        if (root == null || block.getValidCount() == 0) {
            return null;
        }
        BitSet hash = block.getValidRecords().get(0).getHash();
        TreeNode current = root;
        while (current != null && !current.isLeaf()) {
            current = current.getChild(hash.get(current.getDepth()));
        }
        if (current != null && current.getBlockOffset() == targetOffset) {
            return current;
        }
        return null;
    }



    /**
     * Saves the tree structure and metadata into a CSV file.
     * If dataFile was provided saves alongside it as name.csv, or uses metaCsvFile.
     */
    public void saveMetadata(File metaCsvFile) throws IOException {
        try (BufferedWriter writer = new BufferedWriter(new FileWriter(metaCsvFile))) {
            // konfiguracia stromu
            writer.write(blockCount + ";" + blockSize + ";" + blockFactor + ";" + size);
            writer.newLine();

            // ulozenie nodes stromu cez pre-order
            saveTreeNode(root, writer);
        }
    }

    public void saveMetadata(String metaCsvPath) throws IOException {
        saveMetadata(new File(metaCsvPath));
    }

    private void saveTreeNode(TreeNode rootNode, BufferedWriter writer) throws IOException {
        if (rootNode == null) {
            writer.write("NULL");
            writer.newLine();
            return;
        }

        ArrayDeque<TreeNode> stack = new ArrayDeque<>();
        stack.push(rootNode);

        while (!stack.isEmpty()) {
            TreeNode node = stack.pop();
            if (node.isLeaf()) {
                writer.write("LEAF;" + node.getDepth() + ";" + node.getBlockOffset());
                writer.newLine();
            } else {
                writer.write("INTERNAL;" + node.getDepth() + ";" + node.getBlockOffset());
                writer.newLine();
                // najprv praveho potom laveho na zasobnik aby sa lavy spracoval ako prvy
                if (node.getRight() != null) {
                    stack.push(node.getRight());
                }
                if (node.getLeft() != null) {
                    stack.push(node.getLeft());
                }
            }
        }
    }

    /**
     * Reconstructs the Trie tree from a metadata CSV file
     */
    public void loadMetadata(File metaCsvFile) throws IOException {
        try (BufferedReader reader = new BufferedReader(new FileReader(metaCsvFile))) {

            // nacitanie hlavicky
            String header = reader.readLine();
            if (header == null) {
                throw new IOException("Metadata CSV file is empty.");
            }
            String[] parts = header.split(";");
            this.blockCount = Long.parseLong(parts[0]);

            // Obnovenie poctu zaznamov z hlavicky
            if (parts.length > 3) {
                this.size = Integer.parseInt(parts[3].trim());
            } else {
                this.size = 0;
            }

            String firstLine = reader.readLine();
            if (firstLine == null || "NULL".equals(firstLine)) {
                this.root = null;
                return;
            }

            String[] rootParts = firstLine.split(";");
            String rootType = rootParts[0];
            int rootDepth = Integer.parseInt(rootParts[1]);
            long rootOffset = Long.parseLong(rootParts[2]);

            this.root = new TreeNode(rootOffset, rootDepth, null);
            if ("LEAF".equals(rootType)) {
                return;
            }

            // zasobnik pre vnutorne nodes cakajuce na priradenie potomkov
            ArrayDeque<TreeNode> stack = new ArrayDeque<>();
            stack.push(this.root);

            String line;
            while ((line = reader.readLine()) != null && !stack.isEmpty()) {
                if ("NULL".equals(line)) {
                    continue;
                }
                String[] nodeParts = line.split(";");
                String type = nodeParts[0];
                int depth = Integer.parseInt(nodeParts[1]);
                long offset = Long.parseLong(nodeParts[2]);

                TreeNode node = new TreeNode(offset, depth, null);
                TreeNode parent = stack.peek();

                // najprv laveho potom praveho syna
                if (parent.getLeft() == null) {
                    parent.setLeft(node);
                } else {
                    parent.setRight(node);
                    stack.pop(); // rodic ma synov nastavenych
                }

                // ak je novy uzol vnutorny ocakava dvoch synov
                if ("INTERNAL".equals(type)) {
                    stack.push(node);
                }
            }
        }
    }

    public void loadMetadata(String metaCsvPath) throws IOException {
        loadMetadata(new File(metaCsvPath));
    }

    /**
     * Reads a block of bytes from the parameter offset in the file and transforms
     * it into a Block object
     */
    private Block<T> readBlock(long offset) {
        Block<T> block = new Block<T>(blockFactor, classType);
        byte[] buffer = new byte[blockSize];
        try {
            file.seek(offset);
            file.readFully(buffer);
            block.fromByteArray(buffer);
        } catch (IOException ex) {
            Logger.getLogger(Hashing.class.getName()).log(Level.SEVERE, null, ex);
        }
        return block;
    }

    /**
     * Writes a Block object into the offset in the file
     */
    private void writeBlock(Block<T> block, long offset) {
        try {
            file.seek(offset);
            file.write(block.toByteArray());
        } catch (IOException ex) {
            Logger.getLogger(Hashing.class.getName()).log(Level.SEVERE, null, ex);
        }
    }

    /**
     * closes the file
     */
    public void close() throws IOException {
        if (file != null) {
            file.close();
        }
    }

    /**
     * Sequential print of all data
     * Kod Vygenerovany AI a nasledne upraveny mnou podla kapitoly 1.2
     */
    public String getSequentialReport() {
        StringBuilder sb = new StringBuilder();
        sb.append("==================================================================\n");
        sb.append(String.format("File: %s%n", dataFile != null ? dataFile.getName() : "N/A"));
        sb.append(String.format("Total records: %d | Allocated blocks: %d | Block size: %d B | Block factor: %d%n",
                size, blockCount, blockSize, blockFactor));
        sb.append("==================================================================\n\n");

        for (long i = 0; i < blockCount; i++) {
            long offset = i * (long) blockSize;
            Block<T> b = readBlock(offset);
            sb.append(String.format("--- BLOCK %d [offset: %d B | valid: %d/%d | localDepth: %d] ---%n", i, offset,
                    b.getValidCount(), blockFactor, b.getLocalDepth()));

            ArrayList<T> validRecords = b.getValidRecords();
            if (validRecords.isEmpty()) {
                sb.append("   (empty block)\n");
            } else {
                for (int r = 0; r < validRecords.size(); r++) {
                    sb.append(String.format("   [%d] %s%n", r, validRecords.get(r)));
                }
            }
            sb.append("\n");
        }
        return sb.toString();
    }

    /**
     * Returns a list of all valid data in sequential order from the file
     */
    public ArrayList<T> getAllRecords() {
        ArrayList<T> all = new ArrayList<>();
        for (long i = 0; i < blockCount; i++) {
            long offset = i * (long) blockSize;
            Block<T> b = readBlock(offset);
            all.addAll(b.getValidRecords());
        }
        return all;
    }

    /**
     * Returns a list of all valid data in sequential order from the file limited by
     * parameter maxRecords used mainly for storing only limited amount of data in ram in UI
     */
    public ArrayList<T> getRecords(int maxRecords) {
        ArrayList<T> result = new ArrayList<>(Math.min(size, maxRecords));
        for (long i = 0; i < blockCount && result.size() < maxRecords; i++) {
            long offset = i * (long) blockSize;
            Block<T> b = readBlock(offset);
            for (T rec : b.getValidRecords()) {
                result.add(rec);
                if (result.size() >= maxRecords) {
                    break;
                }
            }
        }
        return result;
    }

    /**
     * Getters for different properties
     */
    public TreeNode getRoot() {
        return root;
    }

    public long getBlockCount() {
        return blockCount;
    }

    public int getBlockSize() {
        return blockSize;
    }

    public File getDataFile() {
        return dataFile;
    }

    public int getBlockFactor() {
        return blockFactor;
    }

    public int getMaxHashSize() {
        return maxHashSize;
    }

    public int getSize() {
        return size;
    }
}
