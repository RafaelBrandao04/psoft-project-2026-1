/*
 * Copyright (c) 2022-2024 the original author or authors.
 *
 * MIT License
 *
 * Permission is hereby granted, free of charge, to any person obtaining a copy of this software and
 * associated documentation files (the "Software"), to deal in the Software without restriction,
 * including without limitation the rights to use, copy, modify, merge, publish, distribute,
 * sublicense, and/or sell copies of the Software, and to permit persons to whom the Software is
 * furnished to do so, subject to the following conditions:
 *
 * The above copyright notice and this permission notice shall be included in all copies or
 * substantial portions of the Software.
 *
 * THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR IMPLIED, INCLUDING BUT
 * NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY, FITNESS FOR A PARTICULAR PURPOSE AND
 * NONINFRINGEMENT. IN NO EVENT SHALL THE AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM,
 * DAMAGES OR OTHER LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM,
 * OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN THE SOFTWARE.
 */
package pt.psoft.g1.psoftg1.usermanagement.services;

import lombok.RequiredArgsConstructor;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pt.psoft.g1.psoftg1.configuration.RabbitmqProperties;
import pt.psoft.g1.psoftg1.exceptions.ConflictException;
import pt.psoft.g1.psoftg1.exceptions.NotFoundException;
import pt.psoft.g1.psoftg1.shared.outbox.OutboxWriter;
import pt.psoft.g1.psoftg1.shared.repositories.ForbiddenNameRepository;
import pt.psoft.g1.psoftg1.shared.services.Page;
import pt.psoft.g1.psoftg1.usermanagement.model.Librarian;
import pt.psoft.g1.psoftg1.usermanagement.model.Reader;
import pt.psoft.g1.psoftg1.usermanagement.model.Role;
import pt.psoft.g1.psoftg1.usermanagement.model.User;
import pt.psoft.g1.psoftg1.usermanagement.repositories.UserRepository;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/**
 * Based on https://github.com/Yoh0xFF/java-spring-security-example
 *
 */
@Service
@RequiredArgsConstructor
public class UserService implements UserDetailsService {

    private final UserRepository userRepo;
    private final EditUserMapper userEditMapper;

    private final ForbiddenNameRepository forbiddenNameRepository;

    private final PasswordEncoder passwordEncoder;

    private final OutboxWriter outboxWriter;

    private final RabbitmqProperties rabbitmqProperties;

    public List<User> findByName(String name) {
        return this.userRepo.findByNameName(name);
    }

    public List<User> findByNameLike(String name) {
        return this.userRepo.findByNameNameContains(name);
    }

    @Transactional
    public User create(final CreateUserRequest request) {
        if (userRepo.findByUsername(request.getUsername()).isPresent()) {
            throw new ConflictException("Username already exists!");
        }

        Iterable<String> words = List.of(request.getName().split("\\s+"));
        for (String word : words) {
            if (!forbiddenNameRepository.findByForbiddenNameIsContained(word).isEmpty()) {
                throw new IllegalArgumentException("Name contains a forbidden word");
            }
        }

        User user;
        switch (request.getRole()) {
        case Role.READER: {
            user = Reader.newReader(request.getUsername(), request.getPassword(), request.getName());
            break;
        }
        case Role.LIBRARIAN: {
            user = Librarian.newLibrarian(request.getUsername(), request.getPassword(), request.getName());
            break;
        }
        default: {
            return null;
        }
        }

        // final User user = userEditMapper.create(request);
        user.setPassword(passwordEncoder.encode(request.getPassword()));
        // user.addAuthority(new Role(request.getRole()));

        return userRepo.save(user);
    }

    @Transactional
    public User update(final Long id, final EditUserRequest request) {
        final User user = userRepo.getById(id);
        userEditMapper.update(request, user);

        User saved = userRepo.save(user);
        enqueueUserUpdatedEvent(saved);
        return saved;
    }

    @Transactional
    public User delete(final Long id) {
        final User user = userRepo.getById(id);

        // Preserve historical user record (username and row kept intact)
        user.setEnabled(false);
        User saved = userRepo.save(user);
        enqueueUserUpdatedEvent(saved);
        return saved;
    }

    /**
     * Disables a user account logically by business key (username) preserving historical record (RF2 / ISSUE-08).
     */
    @Transactional
    public User disableAccountByUsername(final String username, final UUID sagaId) {
        User user = userRepo.findByUsername(username)
                .orElseThrow(() -> new NotFoundException(User.class, username));

        if (user.disableForSaga(sagaId)) {
            user = userRepo.save(user);
            enqueueUserUpdatedEvent(user);
        }
        return user;
    }

    /**
     * RF2 semantic compensation: reactivates account only if it was disabled by the same sagaId (Saga Rule #5).
     */
    @Transactional
    public boolean reactivateAccountIfDisabledBySaga(final String username, final UUID sagaId) {
        Optional<User> opt = userRepo.findByUsername(username);
        if (opt.isEmpty()) {
            return false;
        }
        User user = opt.get();
        if (user.reactivateIfDisabledBySaga(sagaId)) {
            User saved = userRepo.save(user);
            enqueueUserUpdatedEvent(saved);
            return true;
        }
        return false;
    }

    private void enqueueUserUpdatedEvent(User user) {
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("username", user.getUsername());
        payload.put("fullName", user.getName() != null ? user.getName().toString() : null);
        payload.put("enabled", user.isEnabled());

        outboxWriter.enqueue(
                "User",
                user.getUsername(),
                "UserUpdated",
                rabbitmqProperties.getRoutingKeys().getUserUpdated(),
                null,
                payload);
    }

    @Override
    public UserDetails loadUserByUsername(final String username) throws UsernameNotFoundException {
        return userRepo.findByUsername(username).orElseThrow(
                () -> new UsernameNotFoundException(String.format("User with username - %s, not found", username)));
    }

    public boolean usernameExists(final String username) {
        return userRepo.findByUsername(username).isPresent();
    }

    public User getUser(final Long id) {
        return userRepo.getById(id);
    }

    public Optional<User> findByUsername(final String username) {
        return userRepo.findByUsername(username);
    }

    public List<User> searchUsers(Page page, SearchUsersQuery query) {
        if (page == null) {
            page = new Page(1, 10);
        }
        if (query == null) {
            query = new SearchUsersQuery("", "");
        }
        return userRepo.searchUsers(page, query);
    }

    public User getAuthenticatedUser(Authentication authentication) {
        if (authentication == null || !(authentication.getPrincipal()instanceof Jwt jwt)) {
            throw new AccessDeniedException("User is not logged in");
        }

        // split is present because jwt is storing the id before the username, separated by a comma
        String loggedUsername = jwt.getClaimAsString("sub").split(",")[1];

        Optional<User> loggedUser = findByUsername(loggedUsername);
        if (loggedUser.isEmpty()) {
            throw new AccessDeniedException("User is not logged in");
        }

        return loggedUser.get();
    }
}
