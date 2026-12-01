package br.com.elderconnect.controller;

import br.com.elderconnect.model.Role;
import br.com.elderconnect.model.User;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class MeControllerTest {
    @Test
    void devolvePerfilSemExporSenha() {
        var user=new User("Ana", "ana@example.test", "hash-secreto", Role.USER);
        UUID id=UUID.randomUUID();
        ReflectionTestUtils.setField(user, "id", id);
        var response=new MeController().me(user);
        assertEquals(id,response.id());
        assertEquals(Role.USER,response.role());
        assertEquals("Ana",response.name());
        assertTrue(java.util.Arrays.stream(response.getClass().getRecordComponents())
                .noneMatch(c->c.getName().toLowerCase().contains("password")));
    }
}
