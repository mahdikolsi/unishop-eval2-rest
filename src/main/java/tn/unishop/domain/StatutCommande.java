package tn.unishop.domain;

import java.util.EnumSet;
import java.util.Set;

/** Cycle de vie d'une commande. Les transitions autorisées sont portées par le domaine. */
public enum StatutCommande {
    EN_ATTENTE, VALIDEE, EXPEDIEE, ANNULEE;

    public Set<StatutCommande> suivantsPossibles() {
        return switch (this) {
            case EN_ATTENTE -> EnumSet.of(VALIDEE, ANNULEE);
            case VALIDEE -> EnumSet.of(EXPEDIEE, ANNULEE);
            case EXPEDIEE, ANNULEE -> EnumSet.noneOf(StatutCommande.class);
        };
    }

    public boolean peutPasserA(StatutCommande cible) { return suivantsPossibles().contains(cible); }
}
