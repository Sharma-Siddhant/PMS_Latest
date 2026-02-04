package com.yourorg.portfolio.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;
import java.time.LocalDate;

public class InvestmentDTO {

    private Long id;
    private Long portfolioId;
    private Long stockId;
    private String stockSymbol;   // for API response
    private String companyName;   // for API response
    @NotNull
    @DecimalMin("0.000001")
    private BigDecimal quantity;
    @NotNull
    @DecimalMin("0")
    private BigDecimal buyPrice;
    @NotNull
    private LocalDate buyDate;
    private BigDecimal currentPrice;  // runtime only, not stored in DB
    private BigDecimal marketValue;  // quantity * currentPrice
    private BigDecimal unrealizedPnL;
    private Double unrealizedPnLPercent;
    /** Day change from API (e.g. +1.5%). */
    private BigDecimal dayChangePercent;
    /** Set only on buy/sell API responses: user's bank account balance after the transaction. */
    private BigDecimal newBalance;
    // Indicates whether currentPrice was provided by external API (true) or a fallback (false/null)
    private Boolean priceFromApi;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Long getPortfolioId() { return portfolioId; }
    public void setPortfolioId(Long portfolioId) { this.portfolioId = portfolioId; }
    public Long getStockId() { return stockId; }
    public void setStockId(Long stockId) { this.stockId = stockId; }
    public String getStockSymbol() { return stockSymbol; }
    public void setStockSymbol(String stockSymbol) { this.stockSymbol = stockSymbol; }
    public String getCompanyName() { return companyName; }
    public void setCompanyName(String companyName) { this.companyName = companyName; }
    public BigDecimal getQuantity() { return quantity; }
    public void setQuantity(BigDecimal quantity) { this.quantity = quantity; }
    public BigDecimal getBuyPrice() { return buyPrice; }
    public void setBuyPrice(BigDecimal buyPrice) { this.buyPrice = buyPrice; }
    public LocalDate getBuyDate() { return buyDate; }
    public void setBuyDate(LocalDate buyDate) { this.buyDate = buyDate; }
    public BigDecimal getCurrentPrice() { return currentPrice; }
    public void setCurrentPrice(BigDecimal currentPrice) { this.currentPrice = currentPrice; }
    public BigDecimal getMarketValue() { return marketValue; }
    public void setMarketValue(BigDecimal marketValue) { this.marketValue = marketValue; }
    public BigDecimal getUnrealizedPnL() { return unrealizedPnL; }
    public void setUnrealizedPnL(BigDecimal unrealizedPnL) { this.unrealizedPnL = unrealizedPnL; }
    public Double getUnrealizedPnLPercent() { return unrealizedPnLPercent; }
    public void setUnrealizedPnLPercent(Double unrealizedPnLPercent) { this.unrealizedPnLPercent = unrealizedPnLPercent; }
    public BigDecimal getDayChangePercent() { return dayChangePercent; }
    public void setDayChangePercent(BigDecimal dayChangePercent) { this.dayChangePercent = dayChangePercent; }
    public BigDecimal getNewBalance() { return newBalance; }
    public void setNewBalance(BigDecimal newBalance) { this.newBalance = newBalance; }
    public Boolean getPriceFromApi() { return priceFromApi; }
    public void setPriceFromApi(Boolean priceFromApi) { this.priceFromApi = priceFromApi; }
}
