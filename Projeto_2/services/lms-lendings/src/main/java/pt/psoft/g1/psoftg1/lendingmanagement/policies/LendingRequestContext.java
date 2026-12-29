package pt.psoft.g1.psoftg1.lendingmanagement.policies;

/** Who asks for the lending (or renewal) and of what genre: what the criteria of the dynamic policies look at. */
public record LendingRequestContext(String username, String readerName, String bookGenre) {
}
