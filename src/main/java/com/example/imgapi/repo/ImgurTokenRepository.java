package com.example.imgapi.repo;

import com.example.imgapi.domain.ImgurToken;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;

public interface ImgurTokenRepository extends JpaRepository<ImgurToken, Long> {
  Optional<ImgurToken> findByAccountUsername(String accountUsername);
}
