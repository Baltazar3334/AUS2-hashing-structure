package Hashing;

import java.io.*;
import java.lang.reflect.InvocationTargetException;
import java.util.ArrayList;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * A class representing a singular block storing records of data T.
 * The class uses the blockFactor variable to define the amount of records that can be stored inside a block.
 *
 * @param <T> The type of data stored inside the block
 */
public class Block<T extends IData<T>> implements IRecord<T> {

    private final int blockFactor;
    private int validCount;
    private int localDepth;
    private final ArrayList<T> records;
    private final Class<T> classType;

    public Block(int paBlockFactor, Class<T> paClassType) {
        this(paBlockFactor, paClassType, 0);
    }

    public Block(int paBlockFactor, Class<T> paClassType, int paLocalDepth) {
        if (paBlockFactor <= 0) {
            throw new IllegalArgumentException("Block factor must be > 0, got: " + paBlockFactor);
        }
        this.blockFactor = paBlockFactor;
        this.classType = paClassType;
        this.localDepth = paLocalDepth;
        this.validCount = 0;

        this.records = new ArrayList<T>(paBlockFactor);
        for (int i = 0; i < blockFactor; i++) {
            try {
                this.records.add(classType.getDeclaredConstructor().newInstance());
            } catch (InstantiationException | IllegalAccessException ex) {
                Logger.getLogger(Block.class.getName()).log(Level.SEVERE, null, ex);
            } catch (InvocationTargetException | NoSuchMethodException e) {
                throw new RuntimeException(e);
            }
        }
    }

    public boolean isFull() {
        return validCount >= blockFactor;
    }

    public boolean isEmpty() {
        return validCount == 0;
    }


    /**
     * methods for record manipulation
     */
    public boolean insertRecord(T paNew) {
        if (isFull()) {
            return false;
        }
        records.set(validCount, paNew);
        validCount++;
        return true;
    }

    public T findRecord(T data) {
        for (int i = 0; i < validCount; i++) {
            if (records.get(i).myEquals(data)) {
                return records.get(i);
            }
        }
        return null;
    }

    public boolean updateRecord(T data) {
        if (data == null) {
            return false;
        }
        for (int i = 0; i < validCount; i++) {
            if (records.get(i).myEquals(data)) {
                records.set(i, data);
                return true;
            }
        }
        return false;
    }

    public T removeRecord(T data) {
        for (int i = 0; i < validCount; i++) {
            if (records.get(i).myEquals(data)) {
                T removed = records.get(i);
                // na miesto vymazaneho prvku premiestnime posledny prvok v bloku
                records.set(i, records.get(validCount - 1));
                // na volne miesto na konci dame prazdnu instanciu
                try {
                    records.set(validCount - 1, classType.getDeclaredConstructor().newInstance());
                } catch (Exception ignored) {}
                validCount--;
                return removed;
            }
        }
        return null;
    }


    public ArrayList<T> getValidRecords() {
        ArrayList<T> valid = new ArrayList<>(validCount);
        for (int i = 0; i < validCount; i++) {
            valid.add(records.get(i));
        }
        return valid;
    }





    /**
     * switching between byte and data class representation
     */
    @Override
    public byte[] toByteArray() {
        ByteArrayOutputStream hlpByteArrayOutputStream = new ByteArrayOutputStream(getSize());
        DataOutputStream hlpOutStream = new DataOutputStream(hlpByteArrayOutputStream);

        try {
            hlpOutStream.writeInt(validCount);
            hlpOutStream.writeInt(localDepth);

            for (int i = 0; i < blockFactor; i++) {
                byte[] recordBytes = records.get(i).toByteArray();
                hlpOutStream.write(recordBytes);
            }
            hlpOutStream.flush();
            return hlpByteArrayOutputStream.toByteArray();
        } catch (IOException ex) {
            Logger.getLogger(Block.class.getName()).log(Level.SEVERE, null, ex);
            return new byte[getSize()];
        }
    }

    @Override
    public void fromByteArray(byte[] paArray) {
        ByteArrayInputStream hlpByteArrayInputStream = new ByteArrayInputStream(paArray);
        DataInputStream hlpInStream = new DataInputStream(hlpByteArrayInputStream);

        try {
            int loadedValidCount = hlpInStream.readInt();
            this.localDepth = hlpInStream.readInt();

            if (loadedValidCount < 0 || loadedValidCount > blockFactor) {
                throw new IllegalStateException("Neplatny pocet zaznamov v bloku (" + loadedValidCount
                        + ") pre blockFactor = " + blockFactor + ". Subor mohol byt vytvoreny s inym blockFactor.");
            }
            this.validCount = loadedValidCount;

            int recordSize = records.get(0).getSize();
            byte[] recordBuffer = new byte[recordSize];

            for (int i = 0; i < blockFactor; i++) {
                hlpInStream.readFully(recordBuffer);
                records.get(i).fromByteArray(recordBuffer);
            }
        } catch (IOException ex) {
            Logger.getLogger(Block.class.getName()).log(Level.SEVERE, null, ex);
        }
    }


    /**
     * getters and setters
     */
    @Override
    public int getSize() {
        int recordSize = records.get(0).getSize();
        return (recordSize * blockFactor) + (2 * Integer.BYTES);
    }

    public int getValidCount() {
        return validCount;
    }

    public int getLocalDepth() {
        return localDepth;
    }
}
