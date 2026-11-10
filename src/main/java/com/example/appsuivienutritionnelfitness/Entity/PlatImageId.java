package com.example.appsuivienutritionnelfitness.Entity;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;

import java.io.Serializable;

@Embeddable
public class PlatImageId implements Serializable {
    @Column(name = "plat_id") private Integer platId;
    @Column(name = "media_id") private Integer mediaId;

    // ----------------------------------------------------------------
    //  Getters / Setters
    // ----------------------------------------------------------------

    public Integer getPlatId() { return platId; }
    public void setPlatId(Integer platId) { this.platId = platId; }

    public Integer getMediaId() { return mediaId; }
    public void setMediaId(Integer mediaId) { this.mediaId = mediaId; }
}
