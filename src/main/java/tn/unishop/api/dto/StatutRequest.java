package tn.unishop.api.dto;

/** Corps de PUT /api/commandes/{id}/statut : {"statut": "VALIDEE"} */
public record StatutRequest(String statut) { }
