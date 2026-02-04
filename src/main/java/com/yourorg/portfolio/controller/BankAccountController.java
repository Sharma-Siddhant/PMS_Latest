package com.yourorg.portfolio.controller;

import com.yourorg.portfolio.dto.AddMoneyRequestDTO;
import com.yourorg.portfolio.dto.BankAccountDTO;
import com.yourorg.portfolio.service.BankAccountService;
import com.yourorg.portfolio.util.Constants;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping(Constants.API_V1)
public class BankAccountController {

    private final BankAccountService bankAccountService;

    public BankAccountController(BankAccountService bankAccountService) {
        this.bankAccountService = bankAccountService;
    }

    @GetMapping("/bank-accounts/user/{userId}")
    public ResponseEntity<BankAccountDTO> getByUser(@PathVariable Long userId) {
        return ResponseEntity.ok(bankAccountService.getByUserId(userId));
    }

    @PostMapping("/bank-accounts/user/{userId}/add-money")
    public ResponseEntity<BankAccountDTO> addMoney(@PathVariable Long userId, @Valid @RequestBody AddMoneyRequestDTO request) {
        return ResponseEntity.ok(bankAccountService.addMoney(userId, request.getAmount()));
    }
}
