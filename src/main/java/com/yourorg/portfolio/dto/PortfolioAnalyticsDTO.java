package com.yourorg.portfolio.dto;

import java.math.BigDecimal;
import java.util.List;

/**
 * Portfolio value, P/L, allocation. Current prices fetched at runtime.
 */
public class PortfolioAnalyticsDTO {

    private Long userId;
    private Long portfolioId;
    private String portfolioName;
    private BigDecimal totalPortfolioValue;   // sum of (quantity * currentPrice) for all investments
    private BigDecimal cashBalance;          // bank account balance
    private BigDecimal totalAssets;          // totalPortfolioValue + cashBalance
    private BigDecimal totalCostBasis;        // sum of (quantity * buyPrice)
    private BigDecimal unrealizedPnL;
    private Double unrealizedPnLPercent;
    private List<InvestmentDTO> investments;
    private AssetAllocationDTO allocation;

    public Long getUserId() { return userId; }
    public void setUserId(Long userId) { this.userId = userId; }
    public Long getPortfolioId() { return portfolioId; }
    public void setPortfolioId(Long portfolioId) { this.portfolioId = portfolioId; }
    public String getPortfolioName() { return portfolioName; }
    public void setPortfolioName(String portfolioName) { this.portfolioName = portfolioName; }
    public BigDecimal getTotalPortfolioValue() { return totalPortfolioValue; }
    public void setTotalPortfolioValue(BigDecimal totalPortfolioValue) { this.totalPortfolioValue = totalPortfolioValue; }
    public BigDecimal getCashBalance() { return cashBalance; }
    public void setCashBalance(BigDecimal cashBalance) { this.cashBalance = cashBalance; }
    public BigDecimal getTotalAssets() { return totalAssets; }
    public void setTotalAssets(BigDecimal totalAssets) { this.totalAssets = totalAssets; }
    public BigDecimal getTotalCostBasis() { return totalCostBasis; }
    public void setTotalCostBasis(BigDecimal totalCostBasis) { this.totalCostBasis = totalCostBasis; }
    public BigDecimal getUnrealizedPnL() { return unrealizedPnL; }
    public void setUnrealizedPnL(BigDecimal unrealizedPnL) { this.unrealizedPnL = unrealizedPnL; }
    public Double getUnrealizedPnLPercent() { return unrealizedPnLPercent; }
    public void setUnrealizedPnLPercent(Double unrealizedPnLPercent) { this.unrealizedPnLPercent = unrealizedPnLPercent; }
    public List<InvestmentDTO> getInvestments() { return investments; }
    public void setInvestments(List<InvestmentDTO> investments) { this.investments = investments; }
    public AssetAllocationDTO getAllocation() { return allocation; }
    public void setAllocation(AssetAllocationDTO allocation) { this.allocation = allocation; }
}
