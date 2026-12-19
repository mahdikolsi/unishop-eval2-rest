package tn.unishop.api.dto;

import java.time.Instant;

/** Format d'erreur uniforme de l'API. Le champ {@code code} est stable et exploitable par les clients (ex. BPMN). */
public record ErreurDTO(int status, String code, String message, String path, Instant timestamp) {
    public static ErreurDTO of(int status, String code, String message, String path) {
        return new ErreurDTO(status, code, message, path, Instant.now());
    }
}
