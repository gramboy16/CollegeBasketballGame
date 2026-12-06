package com.program.user;

import com.program.web.ApiException;
import jakarta.persistence.EntityManager;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
public class UserHandler {

    private final UserRepository users;
    private final EntityManager em;

    public UserHandler(UserRepository users, EntityManager em) {
        this.users = users;
        this.em = em;
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public UserEntity findOrCreate(String sub) {
        return users.findByCognitoSub(sub).orElseGet(() -> {
            UserEntity user = new UserEntity();
            user.id = UUID.randomUUID();
            user.cognitoSub = sub;
            user.displayName = sub;
            em.persist(user);
            em.flush();
            return user;
        });
    }

    public UserEntity lock(UUID id) {
        return users.lockById(id).orElseThrow();
    }

    public UserEntity requireBySub(String sub) {
        return users.findByCognitoSub(sub).orElseThrow(() ->
                new ApiException(HttpStatus.UNAUTHORIZED, "unauthenticated", "Sign in is required."));
    }
}
