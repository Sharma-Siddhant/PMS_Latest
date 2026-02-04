package com.yourorg.portfolio.service;

import com.yourorg.portfolio.dto.BankAccountDTO;
import com.yourorg.portfolio.exception.ResourceNotFoundException;
import com.yourorg.portfolio.model.BankAccount;
import com.yourorg.portfolio.repository.BankAccountRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;

@Service
public class BankAccountService {

    private final BankAccountRepository bankAccountRepository;

    public BankAccountService(BankAccountRepository bankAccountRepository) {
        this.bankAccountRepository = bankAccountRepository;
    }

    public BankAccountDTO getByUserId(Long userId) {
        BankAccount acc = bankAccountRepository.findByUserId(userId)
                .orElseThrow(() -> new ResourceNotFoundException("BankAccount", "userId", userId));
        return toDTO(acc);
    }

    @Transactional
    public BankAccountDTO addMoney(Long userId, BigDecimal amount) {
        BankAccount acc = bankAccountRepository.findByUserId(userId)
                .orElseThrow(() -> new ResourceNotFoundException("BankAccount", "userId", userId));
        acc.setBalance(acc.getBalance().add(amount));
        bankAccountRepository.save(acc);
        return toDTO(acc);
    }

    private BankAccountDTO toDTO(BankAccount acc) {
        BankAccountDTO d = new BankAccountDTO();
        d.setId(acc.getId());
        d.setUserId(acc.getUser().getId());
        d.setAccountNumber(acc.getAccountNumber());
        d.setBankName(acc.getBankName());
        d.setBalance(acc.getBalance());
        d.setCurrency(acc.getCurrency());
        return d;
    }
}
