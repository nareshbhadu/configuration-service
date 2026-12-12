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
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Entity
@Table(name = "configuration_version_rule")
@Getter
@Setter
@NoArgsConstructor
public class ConfigurationVersionRuleEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "configuration_version_field_id", nullable = false)
    private ConfigurationVersionFieldEntity field;

    @Column(name = "rule_order", nullable = false)
    private int ruleOrder;

    @JdbcTypeCode(SqlTypes.LONGVARCHAR)
    @Column(name = "value", nullable = false, columnDefinition = "LONGTEXT")
    private String value;

    @JdbcTypeCode(SqlTypes.LONGVARCHAR)
    @Column(name = "comparison_json", nullable = false, columnDefinition = "LONGTEXT")
    private String comparisonJson;
}
