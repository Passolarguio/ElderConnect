package br.com.elderconnect.service;

import br.com.elderconnect.dto.InterestUpdateRequest;
import br.com.elderconnect.dto.ProfileUpdateRequest;
import br.com.elderconnect.dto.UserResponse;
import br.com.elderconnect.exception.ApiException;
import br.com.elderconnect.model.User;
import br.com.elderconnect.repository.InterestRepository;
import br.com.elderconnect.repository.UserRepository;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.Base64;
import java.util.Iterator;
import java.util.LinkedHashSet;
import java.util.Locale;
import javax.imageio.ImageIO;
import javax.imageio.ImageReader;
import javax.imageio.stream.ImageInputStream;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

@Service
public class ProfileService {
    private final UserRepository users;
    private final InterestRepository interests;

    public ProfileService(UserRepository users, InterestRepository interests) {
        this.users = users;
        this.interests = interests;
    }

    @Transactional
    public UserResponse update(User principal, ProfileUpdateRequest input) {
        User user = current(principal);
        if (input == null) throw invalid("Informe os dados do perfil.");
        if (input.name() != null) {
            String name = input.name().trim();
            if (name.length() < 2 || name.length() > 120) throw invalid("O nome deve ter de 2 a 120 caracteres.");
            user.setName(name);
        }
        if (input.age() != null) {
            if (input.age() < 18 || input.age() > 120) throw invalid("Informe uma idade de 18 a 120 anos.");
            user.setAge(input.age());
        }
        if (input.city() != null) {
            String city = input.city().trim();
            if (city.length() < 2 || city.length() > 100) throw invalid("Informe sua cidade em Sergipe.");
            user.setCity(city);
        }
        if (input.state() != null) {
            if (!"SE".equals(input.state().trim().toUpperCase(Locale.ROOT)))
                throw invalid("Nesta etapa, atendemos apenas cidades de Sergipe.");
            user.setState("SE");
        }
        if (input.latitude() != null) {
            double value = input.latitude();
            if (!Double.isFinite(value) || value < -90 || value > 90) throw invalid("Latitude invalida.");
            user.setLatitude(value);
        }
        if (input.longitude() != null) {
            double value = input.longitude();
            if (!Double.isFinite(value) || value < -180 || value > 180) throw invalid("Longitude invalida.");
            user.setLongitude(value);
        }
        // avatarUrl recebido no PUT e ignorado: apenas upload validado pode altera-lo.
        return UserResponse.from(user);
    }

    @Transactional
    public UserResponse updateInterests(User principal, InterestUpdateRequest input) {
        User user = current(principal);
        if (input == null || input.interestIds() == null || input.interestIds().isEmpty()
                || input.interestIds().size() > 12)
            throw invalid("Escolha pelo menos um interesse valido.");
        var ids = new LinkedHashSet<String>();
        for (String id : input.interestIds()) {
            if (id == null || !id.matches("[a-z0-9-]{1,64}")) throw invalid("Interesse invalido.");
            ids.add(id);
        }
        if (interests.countByIdIn(ids) != ids.size()) throw invalid("Selecione interesses existentes.");
        user.getInterests().clear();
        user.getInterests().addAll(ids);
        return UserResponse.from(user);
    }

    @Transactional
    public String saveAvatar(User principal, MultipartFile file) {
        User user = current(principal);
        if (file == null || file.isEmpty() || file.getSize() > 2L * 1024 * 1024)
            throw invalid("Escolha uma foto JPG ou PNG de ate 2 MB.");
        String type = file.getContentType();
        if (!"image/jpeg".equals(type) && !"image/png".equals(type))
            throw invalid("Use uma foto JPG ou PNG.");
        try {
            byte[] bytes = file.getBytes();
            BufferedImage original;
            String actualFormat;
            try (ImageInputStream input = ImageIO.createImageInputStream(new ByteArrayInputStream(bytes))) {
                if (input == null) throw invalid("Nao foi possivel ler a foto.");
                Iterator<ImageReader> readers = ImageIO.getImageReaders(input);
                if (!readers.hasNext()) throw invalid("Arquivo de imagem invalido.");
                ImageReader reader = readers.next();
                try {
                    reader.setInput(input, true, true);
                    actualFormat = reader.getFormatName().toLowerCase(Locale.ROOT);
                    int width = reader.getWidth(0), height = reader.getHeight(0);
                    if (width < 1 || height < 1 || width > 4096 || height > 4096)
                        throw invalid("Escolha uma foto de tamanho menor.");
                    original = reader.read(0);
                } finally { reader.dispose(); }
            }
            if (!("jpeg".equals(actualFormat) || "jpg".equals(actualFormat) || "png".equals(actualFormat)))
                throw invalid("Use uma foto JPG ou PNG.");
            if ("image/png".equals(type) && !"png".equals(actualFormat)) throw invalid("Arquivo de foto invalido.");
            if ("image/jpeg".equals(type) && !"jpeg".equals(actualFormat) && !"jpg".equals(actualFormat))
                throw invalid("Arquivo de foto invalido.");
            int maxSide = Math.max(original.getWidth(), original.getHeight());
            double factor = Math.min(1.0, 256.0 / maxSide);
            int width = Math.max(1, (int)Math.round(original.getWidth() * factor));
            int height = Math.max(1, (int)Math.round(original.getHeight() * factor));
            // Re-encode em JPEG. Removemos metadados, incluindo dados de localizacao EXIF.
            BufferedImage resized = new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);
            Graphics2D canvas = resized.createGraphics();
            try {
                canvas.setColor(Color.WHITE);canvas.fillRect(0, 0, width, height);
                canvas.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
                canvas.drawImage(original, 0, 0, width, height, null);
            } finally { canvas.dispose(); }
            ByteArrayOutputStream output = new ByteArrayOutputStream();
            if (!ImageIO.write(resized, "jpeg", output)) throw invalid("Nao foi possivel salvar a foto.");
            String avatar = "data:image/jpeg;base64," + Base64.getEncoder().encodeToString(output.toByteArray());
            user.setAvatarUrl(avatar);
            return avatar;
        } catch (IOException exception) {
            throw invalid("Nao foi possivel ler a foto. Tente outra imagem.");
        }
    }

    private User current(User principal) {
        if (principal == null || principal.getId() == null) throw new ApiException(
                HttpStatus.UNAUTHORIZED, "UNAUTHORIZED", "Sua sessao terminou. Entre novamente.");
        return users.findById(principal.getId()).orElseThrow(() -> new ApiException(
                HttpStatus.UNAUTHORIZED, "UNAUTHORIZED", "Sua sessao terminou. Entre novamente."));
    }
    private static ApiException invalid(String message) {
        return new ApiException(HttpStatus.BAD_REQUEST, "VALIDATION_ERROR", message);
    }
}
