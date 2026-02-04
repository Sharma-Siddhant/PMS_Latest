package com.yourorg.portfolio.controller;

import com.yourorg.portfolio.dto.PortfolioAnalyticsDTO;
import com.yourorg.portfolio.dto.PortfolioDTO;
import com.yourorg.portfolio.service.PortfolioService;
import com.yourorg.portfolio.util.Constants;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping(Constants.API_V1)
public class PortfolioController {

    private final PortfolioService portfolioService;

    public PortfolioController(PortfolioService portfolioService) {
        this.portfolioService = portfolioService;
    }

    @GetMapping("/portfolios/user/{userId}")
    public ResponseEntity<PortfolioDTO> getByUser(@PathVariable Long userId) {
        return ResponseEntity.ok(portfolioService.getByUserId(userId));
    }

    @GetMapping("/portfolios/user/{userId}/analytics")
    public ResponseEntity<PortfolioAnalyticsDTO> getAnalytics(@PathVariable Long userId) {
        return ResponseEntity.ok(portfolioService.getAnalytics(userId));
    }
}
