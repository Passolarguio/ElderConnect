package br.com.elderconnect.dto;

import br.com.elderconnect.model.Role;
import br.com.elderconnect.model.User;
import java.util.List;
import java.util.UUID;

/** Resposta sem senha nem hash. */
public record UserResponse(
        UUID id, String name, String email, Role role,
        Integer age, String city, String state, String avatarUrl, List<String> interests) {
    public static UserResponse from(User user) {
        return new UserResponse(user.getId(), user.getName(), user.getEmail(), user.getRole(),
                user.getAge(), user.getCity() == null ? "" : user.getCity(),
                user.getState() == null ? "SE" : user.getState(),
                user.getAvatarUrl() == null ? "" : user.getAvatarUrl(),
                List.copyOf(user.getInterests()));
    }
}
