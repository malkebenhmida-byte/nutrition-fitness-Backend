package com.example.appsuivienutritionnelfitness.Entity;

import jakarta.persistence.*;

@Entity
@Table(name = "plat_image")
public class PlatImage {
    @EmbeddedId
    private PlatImageId id = new PlatImageId();

    @ManyToOne(fetch = FetchType.LAZY)
    @MapsId("platId")
    @JoinColumn(name = "plat_id")
    private Plat plat;

    @ManyToOne(fetch = FetchType.LAZY)
    @MapsId("mediaId")
    @JoinColumn(name = "media_id")
    private Media media;

    @Column(name = "est_principale", nullable = false)
    private boolean estPrincipale;

    @Column(nullable = false)
    private int ordre;

    // ----------------------------------------------------------------
    //  Getters / Setters
    // ----------------------------------------------------------------

    public PlatImageId getId() { return id; }
    public void setId(PlatImageId id) { this.id = id; }

    public Plat getPlat() { return plat; }
    public void setPlat(Plat plat) { this.plat = plat; }

    public Media getMedia() { return media; }
    public void setMedia(Media media) { this.media = media; }

    public boolean isEstPrincipale() { return estPrincipale; }
    public void setEstPrincipale(boolean estPrincipale) { this.estPrincipale = estPrincipale; }

    public int getOrdre() { return ordre; }
    public void setOrdre(int ordre) { this.ordre = ordre; }
}
