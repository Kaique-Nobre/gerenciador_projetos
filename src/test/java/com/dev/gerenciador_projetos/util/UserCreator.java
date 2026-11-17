package com.dev.gerenciador_projetos.util;

import com.dev.gerenciador_projetos.user.entity.User;

public class UserCreator {
    public static User createUser() {
        return User.create("user@email.com", "password");
    }
}
