package io.github.mertcnkksy.appointment;

import org.springframework.data.domain.Page;

import java.util.List;

public record UserPage(List<Item> items, int page, int size, long totalItems) {

    public record Item(String username, Role role) {
    }

    static UserPage from(Page<UserAccount> result) {
        return new UserPage(
                result.getContent().stream()
                        .map(account -> new Item(account.getUsername(), account.getRole()))
                        .toList(),
                result.getNumber(), result.getSize(), result.getTotalElements());
    }
}
