package me.nikunjdoke.nidofy.controllers.priv;

import java.util.Optional;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import io.jsonwebtoken.Claims;
import me.nikunjdoke.nidofy.dtos.JWTInfoDto;
import me.nikunjdoke.nidofy.dtos.LoginUserDto;
import me.nikunjdoke.nidofy.dtos.LogoutDto;
import me.nikunjdoke.nidofy.dtos.RefreshDto;
import me.nikunjdoke.nidofy.dtos.RegisterUserDto;
import me.nikunjdoke.nidofy.dtos.ResetPasswordDto;
import me.nikunjdoke.nidofy.exceptions.InvalidRefreshTokenException;
import me.nikunjdoke.nidofy.exceptions.LogoutJWTTokenMismatchException;
import me.nikunjdoke.nidofy.exceptions.LogoutRefreshTokenMismatchException;
import me.nikunjdoke.nidofy.models.AuditAction;
import me.nikunjdoke.nidofy.models.RefreshToken;
import me.nikunjdoke.nidofy.models.User;
import me.nikunjdoke.nidofy.repositories.RefreshTokenRepository;
import me.nikunjdoke.nidofy.repositories.UserRepository;
import me.nikunjdoke.nidofy.responses.JWTInfoResponse;
import me.nikunjdoke.nidofy.responses.LoginResponse;
import me.nikunjdoke.nidofy.responses.LogoutResponse;
import me.nikunjdoke.nidofy.responses.OkResponse;
import me.nikunjdoke.nidofy.services.AuditService;
import me.nikunjdoke.nidofy.services.EmailService;
import me.nikunjdoke.nidofy.services.InvalidatedJWTService;
import me.nikunjdoke.nidofy.services.JwtService;
import me.nikunjdoke.nidofy.services.PasswordResetService;
import me.nikunjdoke.nidofy.services.RefreshTokenService;
import me.nikunjdoke.nidofy.services.UserAuthenticationService;

@RequestMapping("/userauth")
@RestController
public class UserAuthenticationController {
	private final JwtService jwtService;
    private final RefreshTokenService refreshTokenService;
    private final UserAuthenticationService authenticationService;
    private final UserRepository userRepository;
    private final EmailService emailService;
    private final PasswordResetService otpService;
    private final InvalidatedJWTService jwtInvalidationService;
    
    @Autowired
    private RefreshTokenRepository refreshTokenRepository;
    @Autowired
    private AuditService auditService;

    public UserAuthenticationController(JwtService jwtService, UserAuthenticationService authenticationService, RefreshTokenService refreshTokenService, UserRepository userRepository, EmailService emailService, PasswordResetService otpService, InvalidatedJWTService jwtInvalidationService) {
        this.jwtService = jwtService;
        this.authenticationService = authenticationService;
        this.refreshTokenService = refreshTokenService;
        this.userRepository = userRepository;
        this.emailService = emailService;
        this.otpService = otpService;
        this.jwtInvalidationService = jwtInvalidationService;
    }
    
    @PostMapping("/signup")
    public ResponseEntity<User> register(@RequestBody RegisterUserDto registerUserDto) {
    	User registeredUser = authenticationService.signup(registerUserDto);
    	auditService.logAs(registeredUser, AuditAction.USER_SIGNUP, "User", registeredUser.getId(), "username=%s email=%s".formatted(registeredUser.getUsername(), registeredUser.getEmail()));
    	emailService.sendSimpleEmail(registerUserDto.getEmail(), "Registration complete!", EmailService.SIGNUP_BODY.formatted(registerUserDto.getFullname()));
        return ResponseEntity.ok(registeredUser);
    }

    @PostMapping("/login")
    public ResponseEntity<LoginResponse> authenticate(@RequestBody LoginUserDto loginUserDto) {
        User authenticatedUser;
        try {
            authenticatedUser = authenticationService.authenticate(loginUserDto);
        } catch (RuntimeException e) {
            auditService.logIsolated(null, loginUserDto.getLogin(), AuditAction.USER_LOGIN_FAILED, "User", null, "reason=" + e.getClass().getSimpleName());
            throw e;
        }

        String jwtToken = jwtService.generateToken(authenticatedUser);
        String jwtRefreshToken = refreshTokenService.createRefreshToken(authenticatedUser.getUsername()).getToken();

        auditService.logAs(authenticatedUser, AuditAction.USER_LOGIN, "User", authenticatedUser.getId(), null);

        LoginResponse loginResponse = new LoginResponse().setToken(jwtToken).setExpiresIn(jwtService.getExpirationTime()).setRefreshToken(jwtRefreshToken);

        if (authenticatedUser.getEmail() != null)
            emailService.sendSimpleEmail(authenticatedUser.getEmail(), "Someone has logged in into your account.", EmailService.LOGGEDIN_BODY.formatted(authenticatedUser.getFullname()));
        
        return ResponseEntity.ok(loginResponse);
    }
    
    @PostMapping("/jwtInfo")
    public ResponseEntity<JWTInfoResponse> checkJWTToken(@RequestBody JWTInfoDto jwtInfoDto) {
    	String token = jwtInfoDto.getToken();
        return ResponseEntity.ok(new JWTInfoResponse(token, jwtService.isTokenExpired(token), jwtService.extractUsername(token), jwtService.extractClaim(token, Claims::getIssuedAt).toString()));
    }
    
    @PostMapping("/refresh")
    public ResponseEntity<?> refreshToken(@RequestBody RefreshDto request) {
        String refreshTokenStr = request.getRefreshToken();
        
        Optional<RefreshToken> optionalToken = refreshTokenService.verifyToken(refreshTokenStr);

        if (optionalToken.isPresent()) {
            RefreshToken rt = optionalToken.get();
            User user = userRepository.findByUsername(rt.getUsername()).orElseThrow();
            String newAccessToken = jwtService.generateToken(user);
            auditService.logAs(user, AuditAction.TOKEN_REFRESHED, "User", user.getId(), null);
            return ResponseEntity.ok(new LoginResponse().setToken(newAccessToken).setRefreshToken(rt.getToken()).setExpiresIn(jwtService.getExpirationTime()));
        }
        throw new InvalidRefreshTokenException("Invalid refresh token!");    
    }
    
    @PostMapping("/logout")
    public ResponseEntity<?> logout(@RequestBody LogoutDto logoutDto) {
    	RefreshToken refreshToken = refreshTokenRepository.findByToken(logoutDto.getRefreshToken()).orElseThrow();
    	String currentUserUsername = SecurityContextHolder.getContext().getAuthentication().getName();
    	
    	if(!refreshToken.getUsername().equals(currentUserUsername))
    		throw new LogoutRefreshTokenMismatchException("The refresh token doesn't belong to this user!");
    	if(!jwtService.extractUsername(logoutDto.getJwtToken()).equals(currentUserUsername))
    		throw new LogoutJWTTokenMismatchException("The JWT Token doesn't belong to this user!");
        
    	refreshTokenService.deleteByToken(refreshToken.getToken());
    	jwtInvalidationService.invalidateJwtToken(logoutDto.getJwtToken());
    	userRepository.findByUsername(currentUserUsername).ifPresent(u -> auditService.logAs(u, AuditAction.USER_LOGOUT, "User", u.getId(), null));
    	
        return ResponseEntity.ok(new LogoutResponse().setStatus(0));
    }
    
    @GetMapping("/resetPassword")
    public ResponseEntity<OkResponse> resetPasswordRequestOTP(@RequestParam String email) {
    	otpService.generateOTP(email);
    	userRepository.findByEmail(email).ifPresent(u -> auditService.logAs(u, AuditAction.PASSWORD_RESET_REQUESTED, "User", u.getId(), null));
        return ResponseEntity.ok(new OkResponse("OTP Sent to your email"));
    }
    
    @PostMapping("/resetPassword")
    public ResponseEntity<User> resetPassword(@RequestBody ResetPasswordDto resetPasswordDto) {
        User user = otpService.validateOTP(resetPasswordDto.getEmail(), resetPasswordDto.getOtp(), resetPasswordDto.getNewpassword());
        auditService.logAs(user, AuditAction.PASSWORD_RESET_COMPLETED, "User", user.getId(), null);
        return ResponseEntity.ok(user);
    }
}
