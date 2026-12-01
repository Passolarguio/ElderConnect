package br.com.elderconnect.controller;

import br.com.elderconnect.dto.InterestUpdateRequest;
import br.com.elderconnect.dto.ProfileUpdateRequest;
import br.com.elderconnect.dto.UserResponse;
import br.com.elderconnect.model.User;
import br.com.elderconnect.service.ProfileService;
import java.util.Map;
import org.springframework.http.MediaType;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/users/me")
public class ProfileController {
    private final ProfileService profiles;
    public ProfileController(ProfileService profiles) { this.profiles = profiles; }

    @PutMapping
    public UserResponse update(@AuthenticationPrincipal User user, @RequestBody ProfileUpdateRequest input) {
        return profiles.update(user, input);
    }
    @PutMapping("/interests")
    public UserResponse interests(@AuthenticationPrincipal User user, @RequestBody InterestUpdateRequest input) {
        return profiles.updateInterests(user, input);
    }
    @PostMapping(path = "/avatar", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public Map<String,String> avatar(@AuthenticationPrincipal User user, @RequestParam("file") MultipartFile file) {
        return Map.of("avatarUrl", profiles.saveAvatar(user, file));
    }
}
