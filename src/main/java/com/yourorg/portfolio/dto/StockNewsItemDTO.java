package com.yourorg.portfolio.dto;

/**
 * Single news item for Stock News section (e.g. from Alpha Vantage NEWS_SENTIMENT).
 */
public class StockNewsItemDTO {

    private String title;
    private String summary;
    private String url;
    private String source;
    private String timePublished;

    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public String getSummary() { return summary; }
    public void setSummary(String summary) { this.summary = summary; }
    public String getUrl() { return url; }
    public void setUrl(String url) { this.url = url; }
    public String getSource() { return source; }
    public void setSource(String source) { this.source = source; }
    public String getTimePublished() { return timePublished; }
    public void setTimePublished(String timePublished) { this.timePublished = timePublished; }
}
