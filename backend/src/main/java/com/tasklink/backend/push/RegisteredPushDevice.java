package com.tasklink.backend.push;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Entity
@Table(name = "tasklink_push_device")
class RegisteredPushDevice {
    @Id
    @JdbcTypeCode(SqlTypes.CHAR)
    @Column(name = "token_hash", length = 64)
    private String tokenHash;

    @Column(name = "token_value", nullable = false, length = 2048)
    private String tokenValue;

    @Column(nullable = false, length = 128)
    private String uid;

    protected RegisteredPushDevice() {}
}
