package com.smartcampus.campusIntellect.campus.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/**
 * Where a teaching load sits: too much, about right, or room for more.
 *
 * <p>One place for the rule, because it is asked in two: a department's workload view compares
 * everybody in the department, and a teacher's own page shows the same judgement for one
 * person. Two copies of the thresholds would eventually give the same teacher two different
 * answers on two screens.
 *
 * <p>The thresholds are configuration, not constants. What counts as a full load differs
 * between a university and a school, and an institution that disagrees should be able to say
 * so without a release.
 */
@Component("campusWorkloadBands")
public class WorkloadBands {

    /** Carrying more than the contract allows for. */
    public static final String OVERLOADED = "OVERLOADED";

    /** Within the expected range. */
    public static final String BALANCED = "BALANCED";

    /** Below the expected range, so there is room for more. */
    public static final String LIGHT = "LIGHT";

    /** Teaching nothing at all this term. */
    public static final String UNASSIGNED = "UNASSIGNED";

    /** Teaching, but with no contracted load recorded to compare against. */
    public static final String NO_CONTRACT = "NO_CONTRACT";

    private final double overloadedPercentage;
    private final double lightPercentage;

    /**
     * @param overloadedPercentage above this share of the contracted load, too much
     * @param lightPercentage      at or below this share, room for more
     */
    public WorkloadBands(
            @Value("${campus.workload.overloaded-percentage:100}") double overloadedPercentage,
            @Value("${campus.workload.light-percentage:60}") double lightPercentage) {
        // Constructor injection, not fields, so a band built with `new` in a test behaves the
        // same as the one Spring builds rather than silently treating every load as overloaded.
        this.overloadedPercentage = overloadedPercentage;
        this.lightPercentage = lightPercentage;
    }

    /**
     * Assigned hours as a percentage of contracted hours.
     *
     * @param assignedHours   what the current offerings add up to
     * @param contractedHours what the post is contracted for; null or zero has no answer
     * @return the percentage to one decimal place, or null when there is nothing to compare
     */
    public Double utilisation(double assignedHours, Integer contractedHours) {
        if (contractedHours == null || contractedHours <= 0) {
            return null;
        }
        return round(assignedHours * 100.0 / contractedHours);
    }

    /**
     * The band one teacher falls into.
     *
     * <p>Teaching nothing is reported before anything else: that is a fact rather than a ratio,
     * and it is true whether or not a contracted load was ever recorded. Without a contracted
     * load nothing else can be judged, and saying so is better than inventing a denominator.
     *
     * @param offerings       how many offerings they are attached to
     * @param contractedHours what the post is contracted for, or null when none is recorded
     * @param utilisation     the figure from {@link #utilisation}, or null
     * @return one of the five bands on this class
     */
    public String bandFor(long offerings, Integer contractedHours, Double utilisation) {
        if (offerings == 0) {
            return UNASSIGNED;
        }
        if (contractedHours == null || contractedHours <= 0 || utilisation == null) {
            return NO_CONTRACT;
        }
        if (utilisation > overloadedPercentage) {
            return OVERLOADED;
        }
        return utilisation <= lightPercentage ? LIGHT : BALANCED;
    }

    /** One decimal place: these are read, not calculated with. */
    public double round(double value) {
        return Math.round(value * 10.0) / 10.0;
    }
}
