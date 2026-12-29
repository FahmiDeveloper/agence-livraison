package com.colisflow.entity.enums;

public enum ParcelStatus {
    EN_ATTENTE("En attente"),
    RAMASSE("Ramassé"),
    AU_DEPOT("Au dépôt"),
    EN_COURS_LIVRAISON("En cours de livraison"),
    REPORTE("Reporté"),
    INJOIGNABLE("Injoignable"),
    LIVRE("Livré"),
    RETOUR_EN_COURS("Retour en cours"),
    RETOURNE_EXPEDITEUR("Retourné à l'expéditeur"),
    PAYE("Payé");

    private final String label;

    ParcelStatus(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}
