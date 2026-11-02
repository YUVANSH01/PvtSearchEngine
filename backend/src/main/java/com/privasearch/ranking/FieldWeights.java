package com.privasearch.ranking;

/**
 * Configurable weights assigned to different document fields during relevance scoring.
 */
public class FieldWeights {
    private final double titleWeight;
    private final double headingWeight;
    private final double descriptionWeight;
    private final double bodyWeight;

    public FieldWeights() {
        this(3.0, 2.0, 1.5, 1.0);
    }

    public FieldWeights(double titleWeight, double headingWeight, double descriptionWeight, double bodyWeight) {
        this.titleWeight = titleWeight;
        this.headingWeight = headingWeight;
        this.descriptionWeight = descriptionWeight;
        this.bodyWeight = bodyWeight;
    }

    public double getTitleWeight() {
        return titleWeight;
    }

    public double getHeadingWeight() {
        return headingWeight;
    }

    public double getDescriptionWeight() {
        return descriptionWeight;
    }

    public double getBodyWeight() {
        return bodyWeight;
    }

    @Override
    public String toString() {
        return "FieldWeights{" +
                "title=" + titleWeight +
                ", heading=" + headingWeight +
                ", desc=" + descriptionWeight +
                ", body=" + bodyWeight +
                '}';
    }
}
