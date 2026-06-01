package com.finflow.wallet.wallet;

import com.finflow.wallet.common.MoneyUtil;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.Named;

@Mapper(componentModel = "spring")
public interface WalletMapper {

    @Mapping(target = "balance", source = "balanceMinor", qualifiedByName = "minorToMajor")
    WalletResponse toResponse(Wallet wallet);

    @Named("minorToMajor")
    default java.math.BigDecimal minorToMajor(long balanceMinor) {
        return MoneyUtil.toMajor(balanceMinor);
    }
}
