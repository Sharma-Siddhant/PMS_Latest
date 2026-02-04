package com.yourorg.portfolio.util;

/**
 * Application-wide constants. Future-ready for auth, analytics, etc.
 */
public final class Constants {

    private Constants() {}

    public static final String API_PREFIX = "/api";
    public static final String API_V1 = API_PREFIX + "/v1";

    // User
    public static final String USERS = API_V1 + "/users";
    public static final String USER_BY_ID = USERS + "/{id}";
    public static final String USER_PROFILE = USERS + "/{id}/profile";
    public static final String USER_REGISTER = USERS + "/register";
    public static final String USER_LOGIN = USERS + "/login";

    // Bank
    public static final String BANK_ACCOUNTS = API_V1 + "/bank-accounts";
    public static final String BANK_ACCOUNT_BY_USER = BANK_ACCOUNTS + "/user/{userId}";

    // Portfolio
    public static final String PORTFOLIOS = API_V1 + "/portfolios";
    public static final String PORTFOLIO_BY_USER = PORTFOLIOS + "/user/{userId}";
    public static final String PORTFOLIO_ANALYTICS = PORTFOLIOS + "/user/{userId}/analytics";
    public static final String PORTFOLIO_INVESTMENTS = PORTFOLIOS + "/{portfolioId}/investments";

    // Investments
    public static final String INVESTMENTS = API_V1 + "/investments";
    public static final String INVESTMENT_BY_ID = INVESTMENTS + "/{id}";
    public static final String INVEST_BUY = INVESTMENTS + "/buy";
    public static final String INVEST_SELL = INVESTMENTS + "/sell";

    // Stocks (external API + search)
    public static final String STOCKS = API_V1 + "/stocks";
    public static final String STOCK_PRICE = STOCKS + "/price/{symbol}";
    public static final String STOCK_SEARCH = STOCKS + "/search";
    public static final String STOCK_TRENDING = STOCKS + "/trending";
}
