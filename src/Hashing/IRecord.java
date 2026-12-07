package Hashing;

/**
 * Interface for a data class T to be a record inside the hash file
 */
public interface IRecord<T> {

    /**
     * returns the byte representation of the class
     */
    public byte[] toByteArray();

    /**
     * Recreates the class from byte representation
     */
    public void fromByteArray (byte[] paArray);

    /**
     * returns the size of the class
     */
    public int getSize();



}
