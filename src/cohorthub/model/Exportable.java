package cohorthub.model;

/**
 * Anything that can be saved to a CSV file and exported to the Cohort Hub website (JSON).
 */
public interface Exportable {

    /** One line for the CSV file. */
    String toCsv();

    /** One JSON object for the Cohort Hub website. */
    String toJson();
}
