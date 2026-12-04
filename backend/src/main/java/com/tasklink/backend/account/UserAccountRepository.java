package com.tasklink.backend.account;

import java.util.Optional;

import jakarta.persistence.LockModeType;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface UserAccountRepository
        extends JpaRepository<UserAccount, String> {

    long countByRoleAndActiveTrue(AccountRole role);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select account from UserAccount account where account.uid = :uid")
    Optional<UserAccount> findByUidForUpdate(
            @Param("uid") String uid
    );
}
