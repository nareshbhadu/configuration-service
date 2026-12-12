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

@Entity
@Table(name = "configuration_version_field_path_entry")
@Getter
@Setter
@NoArgsConstructor
public class FieldPathSegmentEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "field_id", nullable = false)
    private ConfigurationVersionFieldEntity field;

    @Column(name = "path_order", nullable = false)
    private int pathOrder;

    @Column(name = "value", nullable = false, length = 255)
    private String value;

    public FieldPathSegmentEntity(int pathOrder, String value) {
        this.pathOrder = pathOrder;
        this.value = value;
    }
}
