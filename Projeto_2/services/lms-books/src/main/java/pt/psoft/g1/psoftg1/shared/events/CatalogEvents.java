package pt.psoft.g1.psoftg1.shared.events;

/**
 * Names of the catalogue events published by the command side (events catalogue, section 2). BOOK_* keep the names of
 * the supplied code; the new events use PascalCase.
 */
public final class CatalogEvents {

    public static final String BOOK_CREATED = "BOOK_CREATED";
    public static final String BOOK_UPDATED = "BOOK_UPDATED";
    public static final String AUTHOR_CREATED = "AuthorCreated";
    public static final String AUTHOR_UPDATED = "AuthorUpdated";
    public static final String BOOK_COPY_ADDED = "BookCopyAdded";
    public static final String BOOK_COPY_STATUS_CHANGED = "BookCopyStatusChanged";
    public static final String BOOK_COPY_MARKED_LOST = "BookCopyMarkedLost";
    public static final String BOOK_COPY_MARK_LOST_FAILED = "BookCopyMarkLostFailed";
    /** Sent by a query replica that starts with an empty read model; the command side answers with a snapshot. */
    public static final String CATALOG_SNAPSHOT_REQUESTED = "CatalogSnapshotRequested";
    /** Release of a feature changed (ISSUE-22 / #51): the query side changes who sees it. */
    public static final String FEATURE_RELEASE_CHANGED = "FeatureReleaseChanged";

    private CatalogEvents() {
    }
}
