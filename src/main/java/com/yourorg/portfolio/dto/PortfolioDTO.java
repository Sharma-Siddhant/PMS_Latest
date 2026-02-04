package com.yourorg.portfolio.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

public class PortfolioDTO {

    private Long id;
    private Long userId;
    @NotBlank
    @Size(max = 100)
    private String name;
    private Instant createdAt;
    private Instant updatedAt;
    private List<InvestmentDTO> investments = new ArrayList<>();

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Long getUserId() { return userId; }
    public void setUserId(Long userId) { this.userId = userId; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(Instant updatedAt) { this.updatedAt = updatedAt; }
    public List<InvestmentDTO> getInvestments() { return investments; }
    public void setInvestments(List<InvestmentDTO> investments) { this.investments = investments; }
}
