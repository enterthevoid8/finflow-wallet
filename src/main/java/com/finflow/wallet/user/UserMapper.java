package com.finflow.wallet.user;

import org.mapstruct.Mapper;

/** MapStruct mapper between {@link User} and its API projection. */
@Mapper(componentModel = "spring")
public interface UserMapper {

    UserResponse toResponse(User user);
}
