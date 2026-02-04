package com.yourorg.portfolio.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.LocalDate;

/** Manual add holding: symbol, quantity, buy price. No balance deduction. */
public class AddHoldingRequestDTO {

    @NotNull
    private Long userId;
    @NotNull
    @Size(min = 1, max = 20)
    private String symbol;
    @NotNull
    @DecimalMin("0.000001")
    private BigDecimal quantity;
    @NotNull
    @DecimalMin("0")
    private BigDecimal buyPrice;
    private LocalDate buyDate;

    public Long getUserId() { return userId; }
    public void setUserId(Long userId) { this.userId = userId; }
    public String getSymbol() { return symbol; }
    public void setSymbol(String symbol) { this.symbol = symbol; }
    public BigDecimal getQuantity() { return quantity; }
    public void setQuantity(BigDecimal quantity) { this.quantity = quantity; }
    public BigDecimal getBuyPrice() { return buyPrice; }
    public void setBuyPrice(BigDecimal buyPrice) { this.buyPrice = buyPrice; }
    public LocalDate getBuyDate() { return buyDate; }
    public void setBuyDate(LocalDate buyDate) { this.buyDate = buyDate; }
}
