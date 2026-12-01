package br.com.elderconnect.service;

import br.com.elderconnect.dto.InterestUpdateRequest;
import br.com.elderconnect.dto.ProfileUpdateRequest;
import br.com.elderconnect.dto.RegisterRequest;
import br.com.elderconnect.model.Role;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.MOCK)
@ActiveProfiles("postgres")
@EnabledIfEnvironmentVariable(named="DB_PASSWORD",matches=".+")
@Transactional
class ProfileIntegrationTest {
    @Autowired RegistrationService registration;
    @Autowired ProfileService profiles;
    @Autowired br.com.elderconnect.repository.UserRepository users;

    @Test void cadastraSalvaPerfilEInteressesEmBancoReal() {
        var user=registration.register(new RegisterRequest("Ana", "perfil-"+UUID.randomUUID()+"@example.test", "SenhaTeste123!", Role.USER));
        var saved=profiles.update(user,new ProfileUpdateRequest(null,60,"Aracaju","SE",null,null,null));
        assertEquals(60,saved.age());assertEquals("Aracaju",saved.city());
        var interested=profiles.updateInterests(user,new InterestUpdateRequest(List.of("musica","caminhada")));
        assertEquals(2,interested.interests().size());
        var stored = users.findById(user.getId()).orElseThrow();
        assertEquals(60, stored.getAge());
        assertEquals("Aracaju", stored.getCity());
        assertEquals(2, stored.getInterests().size());
    }
}
