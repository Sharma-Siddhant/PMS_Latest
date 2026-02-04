package com.yourorg.portfolio.service;

import com.yourorg.portfolio.dto.*;
import com.yourorg.portfolio.exception.ResourceNotFoundException;
import com.yourorg.portfolio.model.Investment;
import com.yourorg.portfolio.model.Portfolio;
import com.yourorg.portfolio.repository.BankAccountRepository;
import com.yourorg.portfolio.repository.InvestmentRepository;
import com.yourorg.portfolio.repository.PortfolioRepository;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

@Service
public class PortfolioService {

    private final PortfolioRepository portfolioRepository;
    private final InvestmentRepository investmentRepository;
    private final BankAccountRepository bankAccountRepository;
    private final StockService stockService;

    public PortfolioService(PortfolioRepository portfolioRepository,
                            InvestmentRepository investmentRepository,
                            BankAccountRepository bankAccountRepository,
                            StockService stockService) {
        this.portfolioRepository = portfolioRepository;
        this.investmentRepository = investmentRepository;
        this.bankAccountRepository = bankAccountRepository;
        this.stockService = stockService;
    }

    public PortfolioDTO getByUserId(Long userId) {
        Portfolio p = portfolioRepository.findByUserId(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Portfolio", "userId", userId));
        List<Investment> invs = investmentRepository.findByPortfolioIdWithStock(p.getId());
        PortfolioDTO dto = toPortfolioDTO(p);
        dto.setInvestments(invs.stream().map(this::toInvestmentDTO).collect(Collectors.toList()));
        return dto;
    }

    /** Full analytics: total value, P/L, allocation. Current prices from API. */
    public PortfolioAnalyticsDTO getAnalytics(Long userId) {
        Portfolio p = portfolioRepository.findByUserId(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Portfolio", "userId", userId));
        List<Investment> invs = investmentRepository.findByPortfolioIdWithStock(p.getId());
        BigDecimal cashBalance = bankAccountRepository.findByUserId(userId)
                .map(acc -> acc.getBalance()).orElse(BigDecimal.ZERO);

        List<InvestmentDTO> dtos = new ArrayList<>();
        BigDecimal totalCost = BigDecimal.ZERO;
        BigDecimal totalValue = BigDecimal.ZERO;
        for (Investment inv : invs) {
            InvestmentDTO dto = toInvestmentDTOWithPrice(inv);
            dtos.add(dto);
            totalCost = totalCost.add(inv.getBuyPrice().multiply(inv.getQuantity()));
            if (dto.getMarketValue() != null) totalValue = totalValue.add(dto.getMarketValue());
        }

        PortfolioAnalyticsDTO analytics = new PortfolioAnalyticsDTO();
        analytics.setUserId(userId);
        analytics.setPortfolioId(p.getId());
        analytics.setPortfolioName(p.getName());
        analytics.setTotalPortfolioValue(totalValue);
        analytics.setCashBalance(cashBalance);
        analytics.setTotalAssets(totalValue.add(cashBalance));
        analytics.setTotalCostBasis(totalCost);
        BigDecimal unrealized = totalValue.subtract(totalCost);
        analytics.setUnrealizedPnL(unrealized);
        analytics.setInvestments(dtos);
        if (totalCost.compareTo(BigDecimal.ZERO) > 0) {
            analytics.setUnrealizedPnLPercent(totalCost.compareTo(BigDecimal.ZERO) != 0
                    ? unrealized.divide(totalCost, 4, RoundingMode.HALF_UP).doubleValue() * 100 : null);
        }
        AssetAllocationDTO alloc = new AssetAllocationDTO();
        alloc.setStocksValue(totalValue);
        alloc.setCashValue(cashBalance);
        BigDecimal total = totalValue.add(cashBalance);
        if (total.compareTo(BigDecimal.ZERO) > 0) {
            alloc.setStocksPercent(totalValue.divide(total, 4, RoundingMode.HALF_UP).doubleValue() * 100);
            alloc.setCashPercent(cashBalance.divide(total, 4, RoundingMode.HALF_UP).doubleValue() * 100);
        }
        analytics.setAllocation(alloc);
        return analytics;
    }

    private PortfolioDTO toPortfolioDTO(Portfolio p) {
        PortfolioDTO d = new PortfolioDTO();
        d.setId(p.getId());
        d.setUserId(p.getUser().getId());
        d.setName(p.getName());
        d.setCreatedAt(p.getCreatedAt());
        d.setUpdatedAt(p.getUpdatedAt());
        return d;
    }

    private InvestmentDTO toInvestmentDTO(Investment inv) {
        InvestmentDTO d = new InvestmentDTO();
        d.setId(inv.getId());
        d.setPortfolioId(inv.getPortfolio().getId());
        d.setStockId(inv.getStock().getId());
        d.setStockSymbol(inv.getStock().getSymbol());
        d.setCompanyName(inv.getStock().getCompanyName());
        d.setQuantity(inv.getQuantity());
        d.setBuyPrice(inv.getBuyPrice());
        d.setBuyDate(inv.getBuyDate());
        return d;
    }

    private InvestmentDTO toInvestmentDTOWithPrice(Investment inv) {
        InvestmentDTO d = toInvestmentDTO(inv);
        BigDecimal cost = inv.getBuyPrice().multiply(inv.getQuantity());
        Optional<StockPriceDTO> priceOpt = stockService.getPrice(inv.getStock().getSymbol());
        if (priceOpt.isPresent() && priceOpt.get().getPrice() != null && priceOpt.get().getPrice().compareTo(BigDecimal.ZERO) > 0) {
            StockPriceDTO price = priceOpt.get();
            d.setCurrentPrice(price.getPrice());
            d.setMarketValue(price.getPrice().multiply(inv.getQuantity()).setScale(4, RoundingMode.HALF_UP));
            d.setUnrealizedPnL(d.getMarketValue().subtract(cost));
            d.setPriceFromApi(true);
            if (cost.compareTo(BigDecimal.ZERO) > 0)
                d.setUnrealizedPnLPercent(d.getUnrealizedPnL().divide(cost, 4, RoundingMode.HALF_UP).doubleValue() * 100);
            if (price.getCompanyName() != null && !price.getCompanyName().isBlank()) {
                d.setCompanyName(price.getCompanyName().trim());
                stockService.updateCompanyNameIfEmpty(inv.getStock().getId(), price.getCompanyName().trim());
            }
            if (price.getChangePercent() != null) d.setDayChangePercent(price.getChangePercent());
        } else {
            d.setCurrentPrice(inv.getBuyPrice());
            d.setMarketValue(cost.setScale(4, RoundingMode.HALF_UP));
            d.setUnrealizedPnL(BigDecimal.ZERO);
            d.setUnrealizedPnLPercent(0.0);
            d.setPriceFromApi(false);
        }
        return d;
    }
}
