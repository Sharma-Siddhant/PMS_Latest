package com.yourorg.portfolio.service;

import com.yourorg.portfolio.dto.AddHoldingRequestDTO;
import com.yourorg.portfolio.dto.BuySellRequestDTO;
import com.yourorg.portfolio.dto.InvestmentDTO;
import com.yourorg.portfolio.dto.StockPriceDTO;
import com.yourorg.portfolio.exception.BadRequestException;
import com.yourorg.portfolio.exception.ResourceNotFoundException;
import com.yourorg.portfolio.model.BankAccount;
import com.yourorg.portfolio.model.Investment;
import com.yourorg.portfolio.model.Portfolio;
import com.yourorg.portfolio.model.Stock;
import com.yourorg.portfolio.repository.BankAccountRepository;
import com.yourorg.portfolio.repository.InvestmentRepository;
import com.yourorg.portfolio.repository.PortfolioRepository;
import com.yourorg.portfolio.repository.StockRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

@Service
public class InvestmentService {

    private final InvestmentRepository investmentRepository;
    private final PortfolioRepository portfolioRepository;
    private final StockRepository stockRepository;
    private final BankAccountRepository bankAccountRepository;
    private final StockService stockService;

    public InvestmentService(InvestmentRepository investmentRepository,
                             PortfolioRepository portfolioRepository,
                             StockRepository stockRepository,
                             BankAccountRepository bankAccountRepository,
                             StockService stockService) {
        this.investmentRepository = investmentRepository;
        this.portfolioRepository = portfolioRepository;
        this.stockRepository = stockRepository;
        this.bankAccountRepository = bankAccountRepository;
        this.stockService = stockService;
    }

    public List<InvestmentDTO> getByPortfolioId(Long portfolioId) {
        List<Investment> list = investmentRepository.findByPortfolioIdWithStock(portfolioId);
        return list.stream().map(this::toDTOWithPrice).collect(Collectors.toList());
    }

    public InvestmentDTO getById(Long id) {
        Investment inv = investmentRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Investment", "id", id));
        return toDTOWithPrice(inv);
    }

    /** Buy: deduct balance, add investment (or add to existing position). */
    @Transactional
    public InvestmentDTO buy(BuySellRequestDTO request) {
        Long userId = request.getUserId();
        Portfolio portfolio = portfolioRepository.findByUserId(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Portfolio", "userId", userId));
        BankAccount bank = portfolio.getUser().getBankAccount();
        if (bank == null) throw new BadRequestException("User has no bank account");
        Stock stock = resolveOrCreateStock(request.getSymbol());
        BigDecimal quantity = request.getQuantity();
        Optional<StockPriceDTO> quote = stockService.getPrice(stock.getSymbol());
        BigDecimal price = quote.map(StockPriceDTO::getPrice).orElse(null);
        if (price == null || price.compareTo(BigDecimal.ZERO) <= 0)
            throw new BadRequestException("Could not get current price for " + request.getSymbol());
        BigDecimal cost = price.multiply(quantity).setScale(4, RoundingMode.HALF_UP);
        if (bank.getBalance().compareTo(cost) < 0)
            throw new BadRequestException("Insufficient balance. Required: " + cost + ", available: " + bank.getBalance());
        bank.setBalance(bank.getBalance().subtract(cost));
        bankAccountRepository.save(bank);
        Optional<Investment> existing = investmentRepository.findByPortfolioId(portfolio.getId()).stream()
                .filter(i -> i.getStock().getId().equals(stock.getId())).findFirst();
        Investment inv;
        if (existing.isPresent()) {
            inv = existing.get();
            BigDecimal avgPrice = inv.getBuyPrice().multiply(inv.getQuantity()).add(price.multiply(quantity))
                    .divide(inv.getQuantity().add(quantity), 4, RoundingMode.HALF_UP);
            inv.setQuantity(inv.getQuantity().add(quantity));
            inv.setBuyPrice(avgPrice);
        } else {
            inv = new Investment();
            inv.setPortfolio(portfolio);
            inv.setStock(stock);
            inv.setQuantity(quantity);
            inv.setBuyPrice(price);
            inv.setBuyDate(LocalDate.now());
            investmentRepository.save(inv);
        }
        InvestmentDTO dto = toDTOWithPrice(inv);
        dto.setNewBalance(bank.getBalance());
        return dto;
    }

    /** Add holding (symbol, quantity, buy price). Deducts cost from bank account in real time. */
    @Transactional
    public InvestmentDTO addHolding(AddHoldingRequestDTO request) {
        Long userId = request.getUserId();
        Portfolio portfolio = portfolioRepository.findByUserId(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Portfolio", "userId", userId));
        BankAccount bank = portfolio.getUser().getBankAccount();
        if (bank == null) throw new BadRequestException("User has no bank account");
        Stock stock = resolveOrCreateStock(request.getSymbol());
        BigDecimal quantity = request.getQuantity();
        BigDecimal buyPrice = request.getBuyPrice();
        LocalDate buyDate = request.getBuyDate() != null ? request.getBuyDate() : LocalDate.now();
        BigDecimal cost = buyPrice.multiply(quantity).setScale(4, RoundingMode.HALF_UP);
        if (bank.getBalance().compareTo(cost) < 0)
            throw new BadRequestException("Insufficient balance. Required: " + cost + ", available: " + bank.getBalance());
        bank.setBalance(bank.getBalance().subtract(cost));
        bankAccountRepository.save(bank);

        Optional<Investment> existing = investmentRepository.findByPortfolioId(portfolio.getId()).stream()
                .filter(i -> i.getStock().getId().equals(stock.getId())).findFirst();
        Investment inv;
        if (existing.isPresent()) {
            inv = existing.get();
            BigDecimal avgPrice = inv.getBuyPrice().multiply(inv.getQuantity()).add(buyPrice.multiply(quantity))
                    .divide(inv.getQuantity().add(quantity), 4, RoundingMode.HALF_UP);
            inv.setQuantity(inv.getQuantity().add(quantity));
            inv.setBuyPrice(avgPrice);
        } else {
            inv = new Investment();
            inv.setPortfolio(portfolio);
            inv.setStock(stock);
            inv.setQuantity(quantity);
            inv.setBuyPrice(buyPrice);
            inv.setBuyDate(buyDate);
            investmentRepository.save(inv);
        }
        InvestmentDTO dto = toDTOWithPrice(inv);
        dto.setNewBalance(bank.getBalance());
        return dto;
    }

    /** Sell: reduce position, add to balance. */
    @Transactional
    public InvestmentDTO sell(BuySellRequestDTO request) {
        Long userId = request.getUserId();
        Portfolio portfolio = portfolioRepository.findByUserId(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Portfolio", "userId", userId));
        BankAccount bank = portfolio.getUser().getBankAccount();
        if (bank == null) throw new BadRequestException("User has no bank account");
        Stock stock = stockRepository.findBySymbolIgnoreCase(request.getSymbol())
                .orElseThrow(() -> new ResourceNotFoundException("Stock", "symbol", request.getSymbol()));
        Investment inv = investmentRepository.findByPortfolioId(portfolio.getId()).stream()
                .filter(i -> i.getStock().getId().equals(stock.getId())).findFirst()
                .orElseThrow(() -> new BadRequestException("No holding for symbol " + request.getSymbol()));
        BigDecimal quantity = request.getQuantity();
        if (inv.getQuantity().compareTo(quantity) < 0)
            throw new BadRequestException("Insufficient shares. Holding: " + inv.getQuantity());
        Optional<StockPriceDTO> quote = stockService.getPrice(stock.getSymbol());
        BigDecimal price = quote.map(StockPriceDTO::getPrice).orElse(inv.getBuyPrice());
        BigDecimal proceeds = price.multiply(quantity).setScale(4, RoundingMode.HALF_UP);
        bank.setBalance(bank.getBalance().add(proceeds));
        bankAccountRepository.save(bank);
        inv.setQuantity(inv.getQuantity().subtract(quantity));
        if (inv.getQuantity().compareTo(BigDecimal.ZERO) <= 0) investmentRepository.delete(inv);
        else investmentRepository.save(inv);
        InvestmentDTO dto = new InvestmentDTO();
        dto.setId(inv.getId());
        dto.setStockSymbol(stock.getSymbol());
        dto.setQuantity(inv.getQuantity());
        dto.setMarketValue(proceeds);
        dto.setNewBalance(bank.getBalance());
        return dto;
    }

    private Stock resolveOrCreateStock(String symbol) {
        return stockRepository.findBySymbolIgnoreCase(symbol).orElseGet(() -> {
            Stock s = new Stock();
            s.setSymbol(symbol.toUpperCase());
            return stockRepository.save(s);
        });
    }

    private InvestmentDTO toDTOWithPrice(Investment inv) {
        InvestmentDTO d = new InvestmentDTO();
        d.setId(inv.getId());
        d.setPortfolioId(inv.getPortfolio().getId());
        d.setStockId(inv.getStock().getId());
        d.setStockSymbol(inv.getStock().getSymbol());
        d.setCompanyName(inv.getStock().getCompanyName());
        d.setQuantity(inv.getQuantity());
        d.setBuyPrice(inv.getBuyPrice());
        d.setBuyDate(inv.getBuyDate());
        BigDecimal cost = inv.getBuyPrice().multiply(inv.getQuantity());
        java.util.Optional<StockPriceDTO> priceOpt = stockService.getPrice(inv.getStock().getSymbol());
        if (priceOpt.isPresent() && priceOpt.get().getPrice() != null && priceOpt.get().getPrice().compareTo(BigDecimal.ZERO) > 0) {
            StockPriceDTO q = priceOpt.get();
            d.setCurrentPrice(q.getPrice());
            d.setMarketValue(q.getPrice().multiply(inv.getQuantity()).setScale(4, RoundingMode.HALF_UP));
            d.setUnrealizedPnL(d.getMarketValue().subtract(cost));
            if (cost.compareTo(BigDecimal.ZERO) > 0)
                d.setUnrealizedPnLPercent(d.getUnrealizedPnL().divide(cost, 4, RoundingMode.HALF_UP).doubleValue() * 100);
            if (q.getChangePercent() != null) d.setDayChangePercent(q.getChangePercent());
            if (q.getCompanyName() != null && !q.getCompanyName().isBlank()) d.setCompanyName(q.getCompanyName().trim());
        } else {
            d.setCurrentPrice(inv.getBuyPrice());
            d.setMarketValue(cost.setScale(4, RoundingMode.HALF_UP));
            d.setUnrealizedPnL(BigDecimal.ZERO);
            d.setUnrealizedPnLPercent(0.0);
        }
        return d;
    }
}
