package tn.unishop.domain;

import java.math.BigDecimal;

public class LigneCommande {
    private int produitId;
    private String produitNom;
    private int quantite;
    private BigDecimal prixUnitaire;

    public LigneCommande() { }
    public LigneCommande(int produitId, String produitNom, int quantite, BigDecimal prixUnitaire) {
        this.produitId = produitId; this.produitNom = produitNom; this.quantite = quantite; this.prixUnitaire = prixUnitaire;
    }

    public BigDecimal getSousTotal() { return prixUnitaire.multiply(BigDecimal.valueOf(quantite)); }

    public int getProduitId() { return produitId; }
    public void setProduitId(int produitId) { this.produitId = produitId; }
    public String getProduitNom() { return produitNom; }
    public void setProduitNom(String produitNom) { this.produitNom = produitNom; }
    public int getQuantite() { return quantite; }
    public void setQuantite(int quantite) { this.quantite = quantite; }
    public BigDecimal getPrixUnitaire() { return prixUnitaire; }
    public void setPrixUnitaire(BigDecimal prixUnitaire) { this.prixUnitaire = prixUnitaire; }
}
