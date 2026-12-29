package pt.psoft.g1.psoftg1.shared.events;

/** Events of other services (and of RF1) that feed the statistics and the suggestions of the query side. */
public final class LibraryActivityEvents {

    public static final String LENDING_CREATED = "LendingCreated";
    public static final String LENDING_RETURNED = "LendingReturned";
    /** One page of all the lendings of lms-lendings, sent in answer to {@link #LIBRARY_SNAPSHOT_REQUESTED}. */
    public static final String LENDING_HISTORY_SNAPSHOT = "LendingHistorySnapshot";
    public static final String READER_REGISTERED = "ReaderRegistered";
    public static final String READER_UPDATED = "ReaderUpdated";
    public static final String GENRE_CONSOLIDATED = "GenreConsolidated";
    /** Sent by the query side: lms-lendings and lms-readers publish what they already have. */
    public static final String LIBRARY_SNAPSHOT_REQUESTED = "LibrarySnapshotRequested";

    private LibraryActivityEvents() {
    }
}
