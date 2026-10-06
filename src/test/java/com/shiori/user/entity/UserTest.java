package com.shiori.user.entity;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class UserTest {

    @Test
    void keepsLocalAccountRoleUnchanged() {
        User user = User.createLocal(
                "user@example.com",
                "encoded-password",
                "reader",
                (short) 2000,
                Gender.NONE,
                1
        );

        assertThat(user.getRole()).isEqualTo(UserRole.USER);
    }
}
