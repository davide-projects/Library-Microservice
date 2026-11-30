package com.apulia.bookservice.client;

public interface LoanServiceClient {

    boolean hasActiveLoan(Integer bookId);
}
