package com.yourorg.portfolio.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;

public class BuySellRequestDTO {

    @NotNull
    private Long userId;
    @NotNull
    @Size(min = 1, max = 20)
    private String symbol;
    @NotNull
    @DecimalMin("0.000001")
    private BigDecimal quantity;
    /** For buy: max price willing to pay (optional). For sell: min price (optional). */
    private BigDecimal limitPrice;

    public Long getUserId() { return userId; }
    public void setUserId(Long userId) { this.userId = userId; }
    public String getSymbol() { return symbol; }
    public void setSymbol(String symbol) { this.symbol = symbol; }
    public BigDecimal getQuantity() { return quantity; }
    public void setQuantity(BigDecimal quantity) { this.quantity = quantity; }
    public BigDecimal getLimitPrice() { return limitPrice; }
    public void setLimitPrice(BigDecimal limitPrice) { this.limitPrice = limitPrice; }
}
