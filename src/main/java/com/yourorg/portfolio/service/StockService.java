package com.yourorg.portfolio.service;

import com.yourorg.portfolio.dto.StockNewsItemDTO;
import com.yourorg.portfolio.dto.StockPriceDTO;
import com.yourorg.portfolio.model.Stock;
import com.yourorg.portfolio.repository.StockRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

@Service
public class StockService {

    private final AlphaVantageClient alphaVantageClient;
    private final StockRepository stockRepository;

    public StockService(AlphaVantageClient alphaVantageClient, StockRepository stockRepository) {
        this.alphaVantageClient = alphaVantageClient;
        this.stockRepository = stockRepository;
    }

    /** Live price by symbol (external API). Enriches company name from search when missing. Fallback: DB. */
    public Optional<StockPriceDTO> getPrice(String symbol) {
        return getPrice(symbol, false);
    }

    /** Live price by symbol with option to force refresh from external API. */
    public Optional<StockPriceDTO> getPrice(String symbol, boolean force) {
        if (symbol == null || symbol.isBlank()) return Optional.empty();
        String sym = symbol.trim();
        Optional<StockPriceDTO> fromApi = alphaVantageClient.getGlobalQuote(sym, force);
        if (fromApi.isPresent()) {
            StockPriceDTO d = fromApi.get();
            if ((d.getCompanyName() == null || d.getCompanyName().isBlank()) && d.getSymbol() != null) {
                List<StockPriceDTO> searchResults = alphaVantageClient.search(d.getSymbol());
                searchResults.stream().filter(s -> s.getSymbol() != null && s.getSymbol().equalsIgnoreCase(d.getSymbol())).findFirst()
                        .ifPresent(m -> d.setCompanyName(m.getCompanyName()));
            }
            if (d.getCompanyName() == null || d.getCompanyName().isBlank())
                stockRepository.findBySymbolIgnoreCase(sym).ifPresent(s -> d.setCompanyName(s.getCompanyName()));
            return Optional.of(d);
        }
        return stockRepository.findBySymbolIgnoreCase(sym)
                .map(s -> {
                    StockPriceDTO d = new StockPriceDTO();
                    d.setSymbol(s.getSymbol());
                    d.setCompanyName(s.getCompanyName());
                    d.setExchange(s.getExchange());
                    return d;
                });
    }

    /** Search by symbol or company name (external API + DB). */
    public List<StockPriceDTO> search(String keywords) {
        if (keywords == null || keywords.isBlank()) return List.of();
        List<StockPriceDTO> fromApi = alphaVantageClient.search(keywords.trim());
        if (!fromApi.isEmpty()) return fromApi;
        List<Stock> fromDb = stockRepository.findBySymbolContainingIgnoreCaseOrCompanyNameContainingIgnoreCase(keywords.trim(), keywords.trim());
        return fromDb.stream().map(s -> {
            StockPriceDTO d = new StockPriceDTO();
            d.setSymbol(s.getSymbol());
            d.setCompanyName(s.getCompanyName());
            d.setExchange(s.getExchange());
            return d;
        }).toList();
    }

    /** Top 10 trending (external API). */
    public List<StockPriceDTO> getTrending() {
        return alphaVantageClient.getTrending();
    }

    /** Stock news (external API). Optional tickers comma-separated; limit default 10. */
    public List<StockNewsItemDTO> getNews(String tickers, int limit) {
        return alphaVantageClient.getNews(tickers, limit <= 0 ? 10 : limit);
    }

    /** Update stock company name in DB if currently null/empty (e.g. from API). */
    @Transactional
    public void updateCompanyNameIfEmpty(Long stockId, String companyName) {
        if (stockId == null || companyName == null || companyName.isBlank()) return;
        stockRepository.findById(stockId).ifPresent(s -> {
            if (s.getCompanyName() == null || s.getCompanyName().isBlank()) {
                s.setCompanyName(companyName.trim());
                stockRepository.save(s);
            }
        });
    }
}
