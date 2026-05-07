package com.ratelimiter.service;

import com.ratelimiter.dto.*;
import com.ratelimiter.model.Client;
import com.ratelimiter.model.RateLimitRule;
import com.ratelimiter.repository.ClientRepository;
import com.ratelimiter.repository.RateLimitRuleRepository;
import com.ratelimiter.security.JwtUtil;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;
import java.util.Optional;
import java.util.UUID;

@Service
public class ClientService {

    private final ClientRepository clientRepository;
    private final RateLimitRuleRepository ruleRepository;
    private final BCryptPasswordEncoder passwordEncoder;
    private final JwtUtil jwtUtil;
    public ClientService(
            ClientRepository clientRepository,
            RateLimitRuleRepository ruleRepository,
            JwtUtil jwtUtil) {
        this.clientRepository = clientRepository;
        this.ruleRepository = ruleRepository;
        this.passwordEncoder = new BCryptPasswordEncoder();
        this.jwtUtil = jwtUtil;
    }

    // Register a new client
    public RegisterClientResponse register(
            RegisterClientRequest request) {

        // check if email already exists
        if (clientRepository.existsByEmail(
                request.getEmail())) {
            throw new RuntimeException(
                    "Email already registered");
        }

        // generate unique api key
        String apiKey = UUID.randomUUID().toString()
                .replace("-", "");

        // create client
        Client client = new Client();
        client.setName(request.getName());
        client.setEmail(request.getEmail());
        client.setPassword(passwordEncoder.encode(
                request.getPassword()));
        client.setApiKey(apiKey);
        client.setIsActive(true);

        clientRepository.save(client);

        String token = jwtUtil.generateToken(
                client.getEmail(), apiKey);

        return RegisterClientResponse.builder()
                .name(client.getName())
                .email(client.getEmail())
                .apiKey(apiKey)
                .jwtToken(token)
                .message("Client registered successfully! " +
                        "Save your API key and JWT token safely.")
                .build();
    }

    // Create a rate limit rule for a client
    public RuleResponse createRule(
            CreateRuleRequest request) {

        // find client by api key
        Client client = clientRepository
                .findByApiKey(request.getApiKey())
                .orElseThrow(() -> new RuntimeException(
                        "Invalid API key"));

        // check if rule already exists for this endpoint
        Optional<RateLimitRule> existing = ruleRepository
                .findByClientIdAndEndpoint(
                        client.getId(),
                        request.getEndpoint());

        RateLimitRule rule;

        if (existing.isPresent()) {
            // update existing rule
            rule = existing.get();
        } else {
            // create new rule
            rule = new RateLimitRule();
            rule.setClient(client);
        }

        rule.setEndpoint(request.getEndpoint());
        rule.setMaxRequests(request.getMaxRequests());
        rule.setWindowSeconds(request.getWindowSeconds());
        rule.setAlgorithmType(request.getAlgorithmType());
        rule.setIsActive(true);

        ruleRepository.save(rule);

        return RuleResponse.builder()
                .id(rule.getId())
                .endpoint(rule.getEndpoint())
                .maxRequests(rule.getMaxRequests())
                .windowSeconds(rule.getWindowSeconds())
                .algorithmType(rule.getAlgorithmType())
                .isActive(rule.getIsActive())
                .message("Rule created successfully!")
                .build();
    }
}