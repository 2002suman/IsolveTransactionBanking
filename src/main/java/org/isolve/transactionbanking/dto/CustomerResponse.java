package org.isolve.transactionbanking.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class CustomerResponse {
    
    private Long customerId;
    private String customerName;
    private String accountNumber;
    private BigDecimal balance;
    private String kycStatus;
    private LocalDateTime createdDate;
    private LocalDateTime updatedDate;
}
