package com.jpoparchive.back.concert.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "concert_artists")
@Getter
@Setter
@NoArgsConstructor
public class ConcertArtist {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "concert_artist_id")
    private Integer concertArtistId;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "concert_id", nullable = false)
    private Concert concert;

    @Column(name = "artist_id", columnDefinition = "CHAR(36)")
    private String artistId;

    @Column(name = "artist_name", length = 255)
    private String artistName;

    @Column(name = "link_status", nullable = false, length = 20)
    private String linkStatus;
}