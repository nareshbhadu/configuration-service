package com.dev.configuration.adapter.out.persistence.entity;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "configuration_version_field")
@Getter
@Setter
@NoArgsConstructor
public class ConfigurationVersionFieldEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "configuration_version_id", nullable = false)
    private ConfigurationVersionEntity configurationVersion;

    @OneToMany(
            mappedBy = "field",
            cascade = CascadeType.ALL,
            orphanRemoval = true,
            fetch = FetchType.LAZY
    )
    @OrderBy("pathOrder ASC")
    private List<FieldPathSegmentEntity> pathSegments = new ArrayList<>();

    @OneToMany(
            mappedBy = "field",
            cascade = CascadeType.ALL,
            orphanRemoval = true,
            fetch = FetchType.LAZY
    )
    @OrderBy("ruleOrder ASC")
    private List<ConfigurationVersionRuleEntity> rules = new ArrayList<>();

    public void addPathSegment(FieldPathSegmentEntity segment) {
        segment.setField(this);
        this.pathSegments.add(segment);
    }

    public void addRule(ConfigurationVersionRuleEntity rule) {
        rule.setField(this);
        this.rules.add(rule);
    }
}
