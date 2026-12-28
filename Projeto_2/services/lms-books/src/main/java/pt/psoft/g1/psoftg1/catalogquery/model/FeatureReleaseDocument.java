package pt.psoft.g1.psoftg1.catalogquery.model;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * The release of a feature as the query replicas see it (ISSUE-22 / #51), projected from FeatureReleaseChanged. One
 * shared document per feature, so every replica decides the same once the event is applied.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Document(FeatureReleaseDocument.COLLECTION)
public class FeatureReleaseDocument {

    public static final String COLLECTION = "feature_releases";

    @Id
    private String feature;
    private String stage;
    private List<String> internalUsers = new ArrayList<>();
    private List<String> betaUsers = new ArrayList<>();
    private String changedBy;
    private Instant changedAt;
    private String reason;
    private Long version;
    private Instant updatedAt;
}
