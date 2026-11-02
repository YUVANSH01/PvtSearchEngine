package com.privasearch.model;

import java.util.Objects;

/**
 * In-memory and index representation of a searchable document.
 */
public class IndexedDocument {
    private final long id;
    private final String url;
    private final String title;
    private final String description;
    private final String headings;
    private final String content;
    private final String domain;
    private int docLength;
    private final long indexedAt;

    public IndexedDocument(long id, String url, String title, String description,
                           String headings, String content, String domain, int docLength, long indexedAt) {
        this.id = id;
        this.url = url != null ? url : "";
        this.title = title != null ? title : "";
        this.description = description != null ? description : "";
        this.headings = headings != null ? headings : "";
        this.content = content != null ? content : "";
        this.domain = domain != null ? domain : "";
        this.docLength = docLength;
        this.indexedAt = indexedAt > 0 ? indexedAt : System.currentTimeMillis();
    }

    public IndexedDocument(long id, String url, String title, String description,
                           String headings, String content, String domain) {
        this(id, url, title, description, headings, content, domain, 0, System.currentTimeMillis());
    }

    public long getId() {
        return id;
    }

    public String getUrl() {
        return url;
    }

    public String getTitle() {
        return title;
    }

    public String getDescription() {
        return description;
    }

    public String getHeadings() {
        return headings;
    }

    public String getContent() {
        return content;
    }

    public String getDomain() {
        return domain;
    }

    public int getDocLength() {
        return docLength;
    }

    public void setDocLength(int docLength) {
        this.docLength = docLength;
    }

    public long getIndexedAt() {
        return indexedAt;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        IndexedDocument that = (IndexedDocument) o;
        return id == that.id;
    }

    @Override
    public int hashCode() {
        return Objects.hash(id);
    }
}
