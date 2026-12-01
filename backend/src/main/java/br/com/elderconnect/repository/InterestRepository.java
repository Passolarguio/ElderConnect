package br.com.elderconnect.repository;

import br.com.elderconnect.model.Interest;
import java.util.Collection;
import org.springframework.data.jpa.repository.JpaRepository;

public interface InterestRepository extends JpaRepository<Interest, String> {
    long countByIdIn(Collection<String> ids);
}
