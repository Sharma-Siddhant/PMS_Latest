package com.yourorg.portfolio.controller;

import com.yourorg.portfolio.dto.StockNewsItemDTO;
import com.yourorg.portfolio.dto.StockPriceDTO;
import com.yourorg.portfolio.service.StockService;
import com.yourorg.portfolio.util.Constants;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping(Constants.API_V1)
public class StockController {

    private final StockService stockService;

    public StockController(StockService stockService) {
        this.stockService = stockService;
    }

    @GetMapping("/stocks/price/{symbol}")
    public ResponseEntity<StockPriceDTO> getPrice(@PathVariable String symbol) {
        return stockService.getPrice(symbol)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @GetMapping("/stocks/price/{symbol}/refresh")
    public ResponseEntity<StockPriceDTO> refreshPrice(@PathVariable String symbol) {
        return stockService.getPrice(symbol, true)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @GetMapping("/stocks/search")
    public ResponseEntity<List<StockPriceDTO>> search(@RequestParam String q) {
        List<StockPriceDTO> results = stockService.search(q);
        return ResponseEntity.ok(results);
    }

    @GetMapping("/stocks/trending")
    public ResponseEntity<List<StockPriceDTO>> getTrending() {
        return ResponseEntity.ok(stockService.getTrending());
    }

    @GetMapping("/stocks/news")
    public ResponseEntity<List<StockNewsItemDTO>> getNews(
            @RequestParam(required = false) String tickers,
            @RequestParam(defaultValue = "10") int limit) {
        return ResponseEntity.ok(stockService.getNews(tickers, limit));
    }
}
