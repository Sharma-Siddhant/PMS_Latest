package com.yourorg.portfolio.controller;

import com.yourorg.portfolio.dto.AddHoldingRequestDTO;
import com.yourorg.portfolio.dto.BuySellRequestDTO;
import com.yourorg.portfolio.dto.InvestmentDTO;
import com.yourorg.portfolio.service.InvestmentService;
import com.yourorg.portfolio.util.Constants;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping(Constants.API_V1)
public class InvestmentController {

    private final InvestmentService investmentService;

    public InvestmentController(InvestmentService investmentService) {
        this.investmentService = investmentService;
    }

    @GetMapping("/portfolios/{portfolioId}/investments")
    public ResponseEntity<List<InvestmentDTO>> getByPortfolio(@PathVariable Long portfolioId) {
        return ResponseEntity.ok(investmentService.getByPortfolioId(portfolioId));
    }

    @GetMapping("/investments/{id}")
    public ResponseEntity<InvestmentDTO> getById(@PathVariable Long id) {
        return ResponseEntity.ok(investmentService.getById(id));
    }

    @PostMapping("/investments/buy")
    public ResponseEntity<InvestmentDTO> buy(@Valid @RequestBody BuySellRequestDTO request) {
        InvestmentDTO dto = investmentService.buy(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(dto);
    }

    @PostMapping("/investments/add")
    public ResponseEntity<InvestmentDTO> addHolding(@Valid @RequestBody AddHoldingRequestDTO request) {
        InvestmentDTO dto = investmentService.addHolding(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(dto);
    }

    @PostMapping("/investments/sell")
    public ResponseEntity<InvestmentDTO> sell(@Valid @RequestBody BuySellRequestDTO request) {
        return ResponseEntity.ok(investmentService.sell(request));
    }
}
