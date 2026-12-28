package io.github.mertcnkksy.appointment;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

@Service
public class UserService {

    private final UserAccountRepository users;
    private final PasswordEncoder passwordEncoder;

    public UserService(UserAccountRepository users, PasswordEncoder passwordEncoder) {
        this.users = users;
        this.passwordEncoder = passwordEncoder;
    }

    public UserAccount register(String username, String password) {
        return users.save(new UserAccount(username, passwordEncoder.encode(password)));
    }

    public Page<UserAccount> list(int page, int size) {
        return users.findAll(PageRequest.of(page, size, Sort.by("username")));
    }
}
