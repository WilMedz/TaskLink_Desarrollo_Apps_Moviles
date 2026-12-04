package com.tasklink.backend.push;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "tasklink_push_device")
class RegisteredPushDevice {
    @Id
    @Column(name = "token_hash", length = 64, columnDefinition = "char(64)")
    private String tokenHash;

    @Column(name = "token_value", nullable = false, length = 2048)
    private String tokenValue;

    @Column(nullable = false, length = 128)
    private String uid;

    protected RegisteredPushDevice() {}
}
