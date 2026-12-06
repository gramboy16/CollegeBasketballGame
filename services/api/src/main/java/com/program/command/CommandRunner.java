package com.program.command;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.program.career.CareerEntity;
import com.program.user.UserEntity;
import com.program.user.UserHandler;
import com.program.web.ApiException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Lazy;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;
import java.util.UUID;
import java.util.function.Function;
import java.util.function.Supplier;

@Service
public class CommandRunner {

    public static final String PENDING = "pending";

    private static final Logger log = LoggerFactory.getLogger(CommandRunner.class);

    private final CommandRepository commands;
    private final UserHandler userHandler;
    private final ObjectMapper mapper;
    private final CommandRunner self;

    public CommandRunner(
            CommandRepository commands,
            UserHandler userHandler,
            ObjectMapper mapper,
            @Lazy CommandRunner self
    ) {
        this.commands = commands;
        this.userHandler = userHandler;
        this.mapper = mapper;
        this.self = self;
    }

    public <T> T once(String key, String command, UUID careerId, Function<String, T> work, Function<String, T> replay) {
        String trimmed = requireKey(key);
        long started = System.nanoTime();
        try {
            return self.write(() -> work.apply(trimmed));
        } catch (DataIntegrityViolationException ex) {
            return self.read(() -> replay.apply(trimmed));
        } finally {
            long elapsed = (System.nanoTime() - started) / 1_000_000L;
            if (careerId == null) {
                log.info("command={} durationMs={}", command, elapsed);
            } else {
                log.info("careerId={} command={} durationMs={}", careerId, command, elapsed);
            }
        }
    }

    @Transactional
    public <T> T write(Supplier<T> work) {
        return work.get();
    }

    @Transactional(readOnly = true)
    public <T> T read(Supplier<T> work) {
        return work.get();
    }

    public Optional<CommandEntity> findByUser(UUID userId, String key) {
        return commands.findByUser_IdAndIdempotencyKey(userId, key);
    }

    public Optional<CommandEntity> findByCareer(UUID careerId, String key) {
        return commands.findByCareer_IdAndIdempotencyKey(careerId, key);
    }

    public boolean isDone(CommandEntity command) {
        return !PENDING.equals(command.responseBody);
    }

    public <T> T body(CommandEntity command, Class<T> type) {
        return json(command.responseBody, type);
    }

    public void store(UserEntity user, CareerEntity career, String key, Object body) {
        CommandEntity command = newCommand(user, career, key, json(body));
        commands.save(command);
    }

    public void claim(UserEntity user, CareerEntity career, String key) {
        commands.saveAndFlush(newCommand(user, career, key, PENDING));
    }

    public void complete(UUID careerId, String key, Object body) {
        CommandEntity stored = commands.findByCareer_IdAndIdempotencyKey(careerId, key).orElseThrow();
        stored.responseBody = json(body);
    }

    public <T> T loadForUser(String sub, String key, Class<T> type) {
        UserEntity user = userHandler.requireBySub(sub);
        CommandEntity command = commands.findByUser_IdAndIdempotencyKey(user.id, key)
                .orElseThrow(() -> new IllegalStateException("missing stored command"));
        return json(command.responseBody, type);
    }

    public <T> T loadForCareer(UUID careerId, String key, Class<T> type) {
        CommandEntity command = commands.findByCareer_IdAndIdempotencyKey(careerId, key)
                .orElseThrow(() -> new IllegalStateException("missing stored command"));
        return json(command.responseBody, type);
    }

    private CommandEntity newCommand(UserEntity user, CareerEntity career, String key, String body) {
        CommandEntity command = new CommandEntity();
        command.id = UUID.randomUUID();
        command.user = user;
        command.career = career;
        command.idempotencyKey = key;
        command.responseBody = body;
        return command;
    }

    private String requireKey(String key) {
        if (key == null || key.isBlank() || key.trim().length() > 200) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "idempotency_key_required", "Mutations require an Idempotency-Key header.");
        }
        return key.trim();
    }

    private String json(Object value) {
        try {
            return mapper.writeValueAsString(value);
        } catch (JsonProcessingException exception) {
            throw new IllegalStateException(exception);
        }
    }

    private <T> T json(String value, Class<T> type) {
        try {
            return mapper.readValue(value, type);
        } catch (JsonProcessingException exception) {
            throw new IllegalStateException(exception);
        }
    }
}
