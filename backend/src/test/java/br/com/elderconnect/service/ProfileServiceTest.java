package br.com.elderconnect.service;

import br.com.elderconnect.dto.InterestUpdateRequest;
import br.com.elderconnect.dto.ProfileUpdateRequest;
import br.com.elderconnect.exception.ApiException;
import br.com.elderconnect.model.Role;
import br.com.elderconnect.model.User;
import br.com.elderconnect.repository.InterestRepository;
import br.com.elderconnect.repository.UserRepository;
import java.util.List;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import javax.imageio.ImageIO;
import org.springframework.mock.web.MockMultipartFile;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class ProfileServiceTest {
    private final UserRepository users = mock(UserRepository.class);
    private final InterestRepository interests = mock(InterestRepository.class);
    private final ProfileService service = new ProfileService(users, interests);
    private User principal() {
        User user = new User("Ana Silva", "ana@example.test", "hash", Role.USER);
        ReflectionTestUtils.setField(user, "id", UUID.randomUUID());
        when(users.findById(user.getId())).thenReturn(Optional.of(user));
        return user;
    }
    @Test void perfilPreservaPapelEmailEId() {
        User user=principal();
        UUID id=user.getId();String email=user.getEmail();
        var result=service.update(user, new ProfileUpdateRequest("Ana Maria",60,"Aracaju","SE",null,null,null));
        assertEquals(60, result.age());assertEquals("Aracaju",result.city());
        assertEquals("Ana Maria",result.name());assertEquals(email,result.email());assertEquals(id,result.id());
        assertEquals(Role.USER,result.role());
    }
    @Test void idadeInvalidaEEstadoDeForaSaoRejeitados() {
        User user=principal();
        assertThrows(ApiException.class,()->service.update(user,new ProfileUpdateRequest(null,121,null,null,null,null,null)));
        assertThrows(ApiException.class,()->service.update(user,new ProfileUpdateRequest(null,null,null,"RJ",null,null,null)));
    }
    @Test void interessesSaoValidadosEPersistidosNaEntidade() {
        User user=principal();
        when(interests.countByIdIn(anyCollection())).thenReturn(2L);
        var result=service.updateInterests(user,new InterestUpdateRequest(List.of("musica","caminhada")));
        assertEquals(2,result.interests().size());
        assertTrue(result.interests().contains("musica"));
    }
    @Test void fotoValidaEReencodificadaSemAceitarArquivoArbitrario() throws Exception {
        User user = principal();
        BufferedImage image = new BufferedImage(32, 32, BufferedImage.TYPE_INT_RGB);
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        ImageIO.write(image, "png", bytes);
        var file = new MockMultipartFile("file", "foto.png", "image/png", bytes.toByteArray());
        String result = service.saveAvatar(user, file);
        assertTrue(result.startsWith("data:image/jpeg;base64,"));
        assertEquals(result, user.getAvatarUrl());
        assertThrows(ApiException.class, () -> service.saveAvatar(user,
                new MockMultipartFile("file", "script.svg", "image/svg+xml", "<svg/>".getBytes())));
    }
    @Test void interesseInexistenteERejeitado() {
        User user=principal();
        when(interests.countByIdIn(anyCollection())).thenReturn(0L);
        assertThrows(ApiException.class,()->service.updateInterests(user,new InterestUpdateRequest(List.of("inexistente"))));
    }
}
