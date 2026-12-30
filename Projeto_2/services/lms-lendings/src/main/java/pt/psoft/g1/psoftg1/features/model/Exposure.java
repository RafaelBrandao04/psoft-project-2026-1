package pt.psoft.g1.psoftg1.features.model;

/** Who sees a feature that is switched on. */
public enum Exposure {
    /** Dark launch: in production, but only who asks for the preview sees it. It also runs in shadow. */
    DARK,
    /** Everyone with permission for the endpoint. */
    PUBLIC
}
