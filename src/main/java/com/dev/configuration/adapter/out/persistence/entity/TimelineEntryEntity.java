package com.dev.configuration.adapter.out.persistence.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;

@Entity
@Table(name = "timeline_entry")
@Getter
@Setter
@NoArgsConstructor
public class TimelineEntryEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "configuration_id", nullable = false)
    private ConfigurationEntity configuration;

    @Column(name = "applied_at", nullable = false)
    private Instant appliedAt;

    @Column(name = "promoter", nullable = false, length = 255)
    private String promoter;

    @Column(name = "version", nullable = false, length = 255)
    private String version;
}
