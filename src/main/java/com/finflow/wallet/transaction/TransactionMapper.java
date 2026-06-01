package com.finflow.wallet.transaction;

import com.finflow.wallet.common.MoneyUtil;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.Named;

import java.math.BigDecimal;

@Mapper(componentModel = "spring")
public interface TransactionMapper {

    @Mapping(target = "amount", source = "amountMinor", qualifiedByName = "minorToMajor")
    TransactionResponse toResponse(WalletTransaction transaction);

    @Named("minorToMajor")
    default BigDecimal minorToMajor(long amountMinor) {
        return MoneyUtil.toMajor(amountMinor);
    }
}
