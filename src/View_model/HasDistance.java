package View_model;
/**
 * Interface for general support of the Retriever class.
 * GetId returns the int id of the node.
 * toCSV returns the string representation of the class to be stored in a CSV file
 */
public interface HasDistance<T>  {

    /**
     * Returns the string value of the class to be used in CSV parser
     */
    String toCSV();

    /**
     * Returns the integer type of the node ID.
     */
    int getId();
}
