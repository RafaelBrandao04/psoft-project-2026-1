package pt.psoft.g1.psoftg1.genremanagement.services;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Body of POST /api/genres/consolidations: move everything in {@code sourceGenre} into {@code targetGenre}. */
public record ConsolidateGenreRequest(
        @NotBlank @Size(max = 100) String sourceGenre,
        @NotBlank @Size(max = 100) String targetGenre) {
}
