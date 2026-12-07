package Hashing;

import java.util.BitSet;

/**
 * Interface for Data T to be stored into the hash file
 */
public interface IData<T> extends IRecord<T>{

    /**
     * Returns the hash of the data class
     */
    public BitSet getHash();

    /**
     * Returns the bit size of the hash key.
     */
    public int getHashSize();

    /**
     * Returns if data T is equal with the class
     */
    public boolean myEquals(T data);


}
