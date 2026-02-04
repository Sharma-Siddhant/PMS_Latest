package com.yourorg.portfolio.service;

import com.yourorg.portfolio.dto.StockNewsItemDTO;
import com.yourorg.portfolio.dto.StockPriceDTO;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.web.client.RestTemplateBuilder;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestTemplate;

import java.math.BigDecimal;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;

/**
 * Alpha Vantage API client. Configurable API key via application.yml.
 * GLOBAL_QUOTE, SYMBOL_SEARCH, TOP_GAINERS_LOSERS.
 */
@Component
public class AlphaVantageClient {

    private static final Logger log = LoggerFactory.getLogger(AlphaVantageClient.class);
    private static final String BASE_URL = "https://www.alphavantage.co/query";

    private final RestTemplate restTemplate;
    private final String apiKey;

    // Simple in-memory caches to reduce rate limits
    private final ConcurrentHashMap<String, CachedPrice> priceCache = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<String, CachedNews> newsCache = new ConcurrentHashMap<>();
    private final long priceTtlMs = 30 * 1000L; // 30 seconds
    private final long newsTtlMs = 60 * 1000L; // 60 seconds

    public AlphaVantageClient(RestTemplateBuilder builder,
                              @Value("${app.stock-api.alpha-vantage.api-key:demo}") String apiKey) {
        this.restTemplate = builder.build();
        this.apiKey = apiKey != null && !apiKey.isBlank() ? apiKey : "demo";
    }

    /** Fetch live price and daily change for one symbol. Uses cache when available. */
    public Optional<StockPriceDTO> getGlobalQuote(String symbol) {
        return getGlobalQuote(symbol, false);
    }

    /** Fetch live price and daily change for one symbol. If force==true, bypass cache and refresh from remote. */
    public Optional<StockPriceDTO> getGlobalQuote(String symbol, boolean force) {
        if (symbol == null || symbol.isBlank()) return Optional.empty();
        String sym = symbol.trim();
        long now = System.currentTimeMillis();
        CachedPrice cp = priceCache.get(sym.toUpperCase());
        if (!force && cp != null && cp.expiresAt >= now) {
            return Optional.of(cp.price);
        }

        String url = BASE_URL + "?function=GLOBAL_QUOTE&symbol=" + sym + "&apikey=" + apiKey;
        try {
            @SuppressWarnings("unchecked")
            ResponseEntity<Map> resp = restTemplate.getForEntity(url, Map.class);
            if (resp.getBody() == null) return Optional.empty();
            Object quote = resp.getBody().get("Global Quote");
            if (quote == null || !(quote instanceof Map)) return Optional.empty();
            @SuppressWarnings("unchecked")
            Map<String, String> q = (Map<String, String>) quote;
            if (q.isEmpty()) return Optional.empty();
            StockPriceDTO dto = new StockPriceDTO();
            dto.setSymbol(safeStr(q.get("01. symbol")));
            dto.setPrice(parseDecimal(q.get("05. price")));
            dto.setChange(parseDecimal(q.get("09. change")));
            dto.setChangePercent(parseDecimal(q.get("10. change percent")));
            dto.setExchange(safeStr(q.get("04. exchange")));
            if (dto.getSymbol() == null || dto.getSymbol().isEmpty()) dto.setSymbol(sym);
            // cache successful price
            if (dto.getPrice() != null) {
                priceCache.put(sym.toUpperCase(), new CachedPrice(dto, now + priceTtlMs));
            }
            return Optional.of(dto);
        } catch (Exception e) {
            log.warn("Alpha Vantage GLOBAL_QUOTE failed for symbol={}: {}", symbol, e.getMessage());
            // return stale cached price if available
            if (cp != null) return Optional.of(cp.price);
            return Optional.empty();
        }
    }

    /** Search by symbol or company name. Returns list of matches as StockPriceDTO (price may be null). */
    public List<StockPriceDTO> search(String keywords) {
        if (keywords == null || keywords.isBlank()) return List.of();
        String url = BASE_URL + "?function=SYMBOL_SEARCH&keywords=" + keywords.trim().replace(" ", "%20") + "&apikey=" + apiKey;
        try {
            @SuppressWarnings("unchecked")
            ResponseEntity<Map> resp = restTemplate.getForEntity(url, Map.class);
            if (resp.getBody() == null) return List.of();
            Object matches = resp.getBody().get("bestMatches");
            if (matches == null || !(matches instanceof List)) return List.of();
            @SuppressWarnings("unchecked")
            List<Map<String, String>> list = (List<Map<String, String>>) matches;
            return list.stream().limit(15).map(m -> {
                StockPriceDTO dto = new StockPriceDTO();
                dto.setSymbol(safeStr(m.get("1. symbol")));
                dto.setCompanyName(safeStr(m.get("2. name")));
                dto.setExchange(safeStr(m.get("4. exchange")));
                return dto;
            }).filter(d -> d.getSymbol() != null && !d.getSymbol().isEmpty()).collect(Collectors.toList());
        } catch (Exception e) {
            log.warn("Alpha Vantage SYMBOL_SEARCH failed: {}", e.getMessage());
            return List.of();
        }
    }

    /** Stock news (NEWS_SENTIMENT). Optional tickers e.g. AAPL,MSFT. Limit default 10. Uses cache. */
    public List<StockNewsItemDTO> getNews(String tickers, int limit) {
        String cacheKey = (tickers == null || tickers.isBlank()) ? "_MARKET_" : tickers.trim().replace(" ", "").toUpperCase();
        long now = System.currentTimeMillis();
        CachedNews cn = newsCache.get(cacheKey);
        if (cn != null && cn.expiresAt >= now) return cn.items;

        String url = BASE_URL + "?function=NEWS_SENTIMENT&limit=" + Math.min(Math.max(limit, 1), 50) + "&apikey=" + apiKey;
        if (tickers != null && !tickers.isBlank())
            url += "&tickers=" + tickers.trim().replace(" ", "").replace(",", "%2C");
        try {
            @SuppressWarnings("unchecked")
            ResponseEntity<Map> resp = restTemplate.getForEntity(url, Map.class);
            if (resp.getBody() == null) return List.of();
            Object feed = resp.getBody().get("feed");
            if (feed == null || !(feed instanceof List)) return List.of();
            List<Map<String, Object>> list = (List<Map<String, Object>>) feed;
            List<StockNewsItemDTO> items = list.stream().limit(limit).map(this::mapNewsItem).filter(d -> d.getTitle() != null).collect(Collectors.toList());
            // cache the news
            newsCache.put(cacheKey, new CachedNews(items, now + newsTtlMs));
            return items;
        } catch (Exception e) {
            log.warn("Alpha Vantage NEWS_SENTIMENT failed: {}", e.getMessage());
            // fallback to cache if available
            if (cn != null) return cn.items;
            return List.of();
        }
    }

    @SuppressWarnings("unchecked")
    private StockNewsItemDTO mapNewsItem(Map<String, Object> m) {
        StockNewsItemDTO d = new StockNewsItemDTO();
        d.setTitle(safeStr((String) m.get("title")));
        d.setSummary(safeStr((String) m.get("summary")));
        d.setUrl(safeStr((String) m.get("url")));
        d.setTimePublished(safeStr((String) m.get("time_published")));
        Object src = m.get("source");
        if (src instanceof String) d.setSource((String) src);
        else if (src instanceof Map) d.setSource(safeStr((String) ((Map<String, Object>) src).get("name")));
        return d;
    }

    /** Top 10 trending: use TOP_GAINERS_LOSERS and merge top gainers + most active (up to 10). */
    public List<StockPriceDTO> getTrending() {
        String url = BASE_URL + "?function=TOP_GAINERS_LOSERS&apikey=" + apiKey;
        try {
            @SuppressWarnings("unchecked")
            ResponseEntity<Map> resp = restTemplate.getForEntity(url, Map.class);
            if (resp.getBody() == null) return List.of();
            Map<String, Object> body = resp.getBody();
            List<StockPriceDTO> out = new ArrayList<>();
            addFromList(body, "top_gainers", out, 4);
            addFromList(body, "most_actively_traded", out, 4);
            addFromList(body, "top_losers", out, 2);
            return out.stream().limit(10).collect(Collectors.toList());
        } catch (Exception e) {
            log.warn("Alpha Vantage TOP_GAINERS_LOSERS failed: {}", e.getMessage());
            return fallbackTrendingSymbols();
        }
    }

    private void addFromList(Map<String, Object> body, String key, List<StockPriceDTO> out, int limit) {
        Object list = body.get(key);
        if (list instanceof List) {
            ((List<?>) list).stream().limit(limit).forEach(item -> {
                if (item instanceof Map) {
                    @SuppressWarnings("unchecked")
                    Map<String, String> m = (Map<String, String>) item;
                    StockPriceDTO dto = new StockPriceDTO();
                    dto.setSymbol(safeStr(m.get("ticker")));
                    dto.setPrice(parseDecimal(m.get("price")));
                    dto.setChange(parseDecimal(m.get("change_amount")));
                    dto.setChangePercent(parseDecimal(m.get("change_percentage")));
                    dto.setCompanyName(safeStr(m.get("title")));
                    if (dto.getSymbol() != null && !dto.getSymbol().isEmpty()) out.add(dto);
                }
            });
        }
    }

    private List<StockPriceDTO> fallbackTrendingSymbols() {
        return Arrays.asList("AAPL", "GOOGL", "MSFT", "AMZN", "META", "TSLA", "NVDA", "JPM", "V", "JNJ")
                .stream().map(s -> {
                    StockPriceDTO d = new StockPriceDTO();
                    d.setSymbol(s);
                    return d;
                }).limit(10).collect(Collectors.toList());
    }

    private static String safeStr(String s) {
        return s == null ? null : s.trim();
    }

    private static BigDecimal parseDecimal(String s) {
        if (s == null || s.isBlank()) return null;
        try {
            return new BigDecimal(s.replace("%", "").trim());
        } catch (Exception e) {
            return null;
        }
    }

    // --- Simple cache holder classes ---
    private static class CachedPrice {
        final StockPriceDTO price;
        final long expiresAt;
        CachedPrice(StockPriceDTO price, long expiresAt) { this.price = price; this.expiresAt = expiresAt; }
    }
    private static class CachedNews {
        final List<StockNewsItemDTO> items;
        final long expiresAt;
        CachedNews(List<StockNewsItemDTO> items, long expiresAt) { this.items = items; this.expiresAt = expiresAt; }
    }
}
