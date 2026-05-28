package com.example.attendancesystem.service;

import com.example.attendancesystem.dto.request.LoginRequest;
import com.example.attendancesystem.dto.response.LoginResponse;
import com.example.attendancesystem.dto.response.LogoutResponse;
import com.example.attendancesystem.entity.Accounts;
import com.example.attendancesystem.exception.BadRequestException;
import com.example.attendancesystem.exception.UnauthorizedException;
import com.example.attendancesystem.repository.AccountsRepository;
import com.example.attendancesystem.security.JwtClaims;
import com.example.attendancesystem.security.JwtService;
import com.example.attendancesystem.security.JwtTokenBlacklistService;
import jakarta.transaction.Transactional;
import java.util.Date;
import java.util.List;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

@Service
public class AuthService {

    private static final String BEARER_PREFIX = "Bearer ";

    private final AccountsRepository accountsRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final JwtTokenBlacklistService tokenBlacklistService;

    public AuthService(AccountsRepository accountsRepository, PasswordEncoder passwordEncoder, JwtService jwtService,
            JwtTokenBlacklistService tokenBlacklistService) {
        this.accountsRepository = accountsRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.tokenBlacklistService = tokenBlacklistService;
    }

    @Transactional
    public LoginResponse login(LoginRequest request) {
        String username = trim(request.getUsername());
        String password = request.getPassword();

        Accounts account = accountsRepository.findByUsername(username)
                .orElseThrow(() -> new UnauthorizedException("Username hoac password khong dung"));
        if (!Boolean.TRUE.equals(account.getIsActive())) {
            throw new UnauthorizedException("Account da bi khoa");
        }
        if (!passwordEncoder.matches(password, account.getPasswordHash())) {
            throw new UnauthorizedException("Username hoac password khong dung");
        }

        List<String> roleNames = account.getAccountRoleses().stream()
                .map(accountRole -> accountRole.getRoles().getRoleName())
                .sorted(String.CASE_INSENSITIVE_ORDER)
                .toList();
        String accessToken = jwtService.generateToken(
                account.getAccountId(),
                account.getEmployees().getEmployeeId(),
                account.getUsername(),
                roleNames
        );
        JwtClaims claims = jwtService.verifyToken(accessToken);

        return new LoginResponse(
                accessToken,
                "Bearer",
                Date.from(claims.getExpiresAt()),
                account.getAccountId(),
                account.getEmployees().getEmployeeId(),
                account.getUsername(),
                roleNames
        );
    }

    public LogoutResponse logout(String authorizationHeader) {
        String token = extractBearerToken(authorizationHeader);
        JwtClaims claims = jwtService.verifyToken(token);
        tokenBlacklistService.blacklist(token, claims.getExpiresAt());
        return new LogoutResponse("Dang xuat thanh cong");
    }

    private String extractBearerToken(String authorizationHeader) {
        if (authorizationHeader == null || !authorizationHeader.startsWith(BEARER_PREFIX)) {
            throw new BadRequestException("Authorization header phai co dang Bearer token");
        }
        String token = authorizationHeader.substring(BEARER_PREFIX.length()).trim();
        if (token.isBlank()) {
            throw new BadRequestException("Token khong duoc rong");
        }
        return token;
    }

    private String trim(String value) {
        return value == null ? null : value.trim();
    }
}
