package pt.psoft.g1.psoftg1.inventorymanagement.model;

/** Inventory state of a physical copy of a book. A LOST copy is unavailable for lending (RF3). */
public enum BookCopyStatus {
    AVAILABLE,
    LENT,
    LOST
}
