package com.yourorg.portfolio.repository;

import com.yourorg.portfolio.model.Investment;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface InvestmentRepository extends JpaRepository<Investment, Long> {

    List<Investment> findByPortfolioId(Long portfolioId);

    @Query("SELECT i FROM Investment i JOIN FETCH i.stock WHERE i.portfolio.id = :portfolioId")
    List<Investment> findByPortfolioIdWithStock(@Param("portfolioId") Long portfolioId);
}
