package com.yourorg.portfolio.dto;

import java.math.BigDecimal;

/** Stocks vs Cash allocation for pie chart. */
public class AssetAllocationDTO {

    private BigDecimal stocksValue;
    private BigDecimal cashValue;
    private Double stocksPercent;
    private Double cashPercent;

    public BigDecimal getStocksValue() { return stocksValue; }
    public void setStocksValue(BigDecimal stocksValue) { this.stocksValue = stocksValue; }
    public BigDecimal getCashValue() { return cashValue; }
    public void setCashValue(BigDecimal cashValue) { this.cashValue = cashValue; }
    public Double getStocksPercent() { return stocksPercent; }
    public void setStocksPercent(Double stocksPercent) { this.stocksPercent = stocksPercent; }
    public Double getCashPercent() { return cashPercent; }
    public void setCashPercent(Double cashPercent) { this.cashPercent = cashPercent; }
}
