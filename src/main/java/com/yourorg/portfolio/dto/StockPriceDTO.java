package com.yourorg.portfolio.dto;

import java.math.BigDecimal;

/**
 * Live stock data from external API. Green/red indicator derived from changePercent.
 */
public class StockPriceDTO {

    private String symbol;
    private String companyName;
    private BigDecimal price;
    private BigDecimal change;
    private BigDecimal changePercent;
    private String exchange;

    public String getSymbol() { return symbol; }
    public void setSymbol(String symbol) { this.symbol = symbol; }
    public String getCompanyName() { return companyName; }
    public void setCompanyName(String companyName) { this.companyName = companyName; }
    public BigDecimal getPrice() { return price; }
    public void setPrice(BigDecimal price) { this.price = price; }
    public BigDecimal getChange() { return change; }
    public void setChange(BigDecimal change) { this.change = change; }
    public BigDecimal getChangePercent() { return changePercent; }
    public void setChangePercent(BigDecimal changePercent) { this.changePercent = changePercent; }
    public String getExchange() { return exchange; }
    public void setExchange(String exchange) { this.exchange = exchange; }

    /** True if price increased (green), false if decreased (red). */
    public boolean isPositiveChange() {
        return changePercent != null && changePercent.compareTo(BigDecimal.ZERO) >= 0;
    }
}
