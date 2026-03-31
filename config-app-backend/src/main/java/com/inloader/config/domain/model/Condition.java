package com.inloader.config.domain.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import java.util.List;

import io.hypersistence.utils.hibernate.type.json.JsonType;
import org.hibernate.annotations.Type;

@Entity
@Table(name = "condition")
public class Condition {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "rule_id", nullable = false)
    private Rule rule;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "parameter_id", nullable = false)
    private Parameter parameter;

    @Column(name = "condition_type", nullable = false, length = 20)
    private String conditionType;

    @Column(name = "exact_value", length = 500)
    private String exactValue;

    @Column(name = "range_min", length = 500)
    private String rangeMin;

    @Column(name = "range_max", length = 500)
    private String rangeMax;

    @Column(name = "range_min_inclusive")
    private Boolean rangeMinInclusive;

    @Column(name = "range_max_inclusive")
    private Boolean rangeMaxInclusive;

    @Type(JsonType.class)
    @Column(name = "value_list", columnDefinition = "jsonb")
    private List<String> valueList;

    @Column(name = "boolean_value")
    private Boolean booleanValue;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Rule getRule() {
        return rule;
    }

    public void setRule(Rule rule) {
        this.rule = rule;
    }

    public Parameter getParameter() {
        return parameter;
    }

    public void setParameter(Parameter parameter) {
        this.parameter = parameter;
    }

    public String getConditionType() {
        return conditionType;
    }

    public void setConditionType(String conditionType) {
        this.conditionType = conditionType;
    }

    public String getExactValue() {
        return exactValue;
    }

    public void setExactValue(String exactValue) {
        this.exactValue = exactValue;
    }

    public String getRangeMin() {
        return rangeMin;
    }

    public void setRangeMin(String rangeMin) {
        this.rangeMin = rangeMin;
    }

    public String getRangeMax() {
        return rangeMax;
    }

    public void setRangeMax(String rangeMax) {
        this.rangeMax = rangeMax;
    }

    public Boolean getRangeMinInclusive() {
        return rangeMinInclusive;
    }

    public void setRangeMinInclusive(Boolean rangeMinInclusive) {
        this.rangeMinInclusive = rangeMinInclusive;
    }

    public Boolean getRangeMaxInclusive() {
        return rangeMaxInclusive;
    }

    public void setRangeMaxInclusive(Boolean rangeMaxInclusive) {
        this.rangeMaxInclusive = rangeMaxInclusive;
    }

    public List<String> getValueList() {
        return valueList;
    }

    public void setValueList(List<String> valueList) {
        this.valueList = valueList;
    }

    public Boolean getBooleanValue() {
        return booleanValue;
    }

    public void setBooleanValue(Boolean booleanValue) {
        this.booleanValue = booleanValue;
    }
}
