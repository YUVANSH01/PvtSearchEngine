package com.privasearch.indexing;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * An individual posting in an inverted list representing the occurrence of a term
 * within a specific document. Tracks positions for phrase queries and per-field counts
 * for field-weighted ranking.
 */
public class Posting {
    private final long docId;
    private int termFrequency;
    private final List<Integer> positions;
    private int titleFrequency;
    private int headingFrequency;
    private int descriptionFrequency;
    private int bodyFrequency;

    public Posting(long docId) {
        this.docId = docId;
        this.termFrequency = 0;
        this.positions = new ArrayList<>();
        this.titleFrequency = 0;
        this.headingFrequency = 0;
        this.descriptionFrequency = 0;
        this.bodyFrequency = 0;
    }

    public synchronized void addOccurrence(int position, FieldType field) {
        this.termFrequency++;
        if (position >= 0) {
            this.positions.add(position);
        }
        if (field != null) {
            switch (field) {
                case TITLE -> this.titleFrequency++;
                case HEADING -> this.headingFrequency++;
                case DESCRIPTION -> this.descriptionFrequency++;
                case BODY -> this.bodyFrequency++;
            }
        }
    }

    public long getDocId() {
        return docId;
    }

    public int getTermFrequency() {
        return termFrequency;
    }

    public List<Integer> getPositions() {
        return Collections.unmodifiableList(positions);
    }

    public int getTitleFrequency() {
        return titleFrequency;
    }

    public int getHeadingFrequency() {
        return headingFrequency;
    }

    public int getDescriptionFrequency() {
        return descriptionFrequency;
    }

    public int getBodyFrequency() {
        return bodyFrequency;
    }

    @Override
    public String toString() {
        return "Posting{" +
                "docId=" + docId +
                ", tf=" + termFrequency +
                ", title=" + titleFrequency +
                ", heading=" + headingFrequency +
                ", body=" + bodyFrequency +
                ", pos=" + positions +
                '}';
    }
}
