package com.program.career;

import com.program.season.SeasonEntity;
import com.program.user.UserEntity;
import com.program.web.ApiException;
import jakarta.persistence.EntityManager;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import java.util.Optional;
import java.util.UUID;

@Service
public class CareerHandler {

    private final CareerRepository careers;
    private final EntityManager em;

    public CareerHandler(CareerRepository careers, EntityManager em) {
        this.careers = careers;
        this.em = em;
    }

    public CareerEntity requireOwned(String sub, UUID careerId) {
        CareerEntity career = careers.findById(careerId).orElseThrow(this::notFound);
        if (!career.user.cognitoSub.equals(sub)) {
            throw notFound();
        }
        return career;
    }

    public Optional<CareerEntity> findByUserId(UUID userId) {
        return careers.findByUser_Id(userId);
    }

    public Optional<CareerEntity> findBySub(String sub) {
        return careers.findByUser_CognitoSub(sub);
    }

    public CareerEntity create(UserEntity user) {
        CareerEntity career = new CareerEntity();
        career.id = UUID.randomUUID();
        career.user = user;
        career.version = 0;
        em.persist(career);
        return career;
    }

    public void attachSeason(CareerEntity career, SeasonEntity season) {
        career.currentSeason = season;
    }

    public int bumpVersion(UUID careerId, long version) {
        return careers.bumpVersion(careerId, version);
    }

    public CareerEntity reload(UUID careerId) {
        return careers.findById(careerId).orElseThrow(this::notFound);
    }

    private ApiException notFound() {
        return new ApiException(HttpStatus.NOT_FOUND, "not_found", "No career with that id.");
    }
}
