package dev.jcasaslopez.classroom.shared.security;

import java.util.Base64;
import java.util.List;

import javax.crypto.SecretKey;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import dev.jcasaslopez.classroom.shared.dto.AuthResponse;
import dev.jcasaslopez.classroom.shared.dto.UserInfo;
import dev.jcasaslopez.classroom.shared.enums.AuthStatus;
import dev.jcasaslopez.classroom.shared.enums.RoleName;
import dev.jcasaslopez.classroom.shared.exception.UnauthorizedRoleException;
import dev.jcasaslopez.classroom.shared.exception.InvalidTokenException;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.ExpiredJwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.MalformedJwtException;
import io.jsonwebtoken.security.Keys;

public final class JwtService {

	private static final Logger logger = LoggerFactory.getLogger(JwtService.class);

	private final SecretKey key;

	public JwtService(String base64SecretKey) {
		this.key = decodeBase64SecretKey(base64SecretKey);
	}

	// validateJwt() is overloaded: HEADER and TOKEN TYPE are always necessary, whereas USER ROLES 
	// are only to access Classroom micro-service (only admins are allowed), hence the overloaded validateJwt().

	public AuthResponse validateJwt(String header) {
		try {
			Claims claims = parseAndValidateToken(header);

			logger.info("Token validated for user: {}", claims.get("email", String.class));
			return new AuthResponse(AuthStatus.AUTHENTICATED, toUserInfo(claims));

		} catch (InvalidTokenException ex) {
			logger.warn("Validation failed: {}", ex.getMessage());
			return new AuthResponse(AuthStatus.UNAUTHORIZED);
		} catch (ExpiredJwtException ex) {
			logger.warn("Token expired: {}", ex.getMessage());
			return new AuthResponse(AuthStatus.TOKEN_EXPIRED);
		}
	}

	public AuthResponse validateJwt(String header, List<RoleName> validRoles) {
		try {
			Claims claims = parseAndValidateToken(header);

			hasAnyValidRole(validRoles, extractRoles(claims));

			logger.info("Token validated for user: {}", claims.get("email", String.class));
			return new AuthResponse(AuthStatus.AUTHENTICATED, toUserInfo(claims));

		} catch (InvalidTokenException ex) {
			logger.warn("Validation failed: {}", ex.getMessage());
			return new AuthResponse(AuthStatus.UNAUTHORIZED);
		} catch (UnauthorizedRoleException ex) {
			logger.warn("Access denied: {}", ex.getMessage());
			return new AuthResponse(AuthStatus.FORBIDDEN);
		} catch (ExpiredJwtException ex) {
			logger.warn("Token expired: {}", ex.getMessage());
			return new AuthResponse(AuthStatus.TOKEN_EXPIRED);
		}
	}

	private UserInfo toUserInfo(Claims claims) {
		try {
			int idUser = Integer.parseInt(claims.getSubject());
			return new UserInfo(claims.get("email", String.class), idUser, extractRoles(claims));
		} catch (NumberFormatException ex) {
			throw new InvalidTokenException("Invalid subject claim");
		}
	}

	@SuppressWarnings("unchecked")
	private List<String> extractRoles(Claims claims) {
		List<String> roles = claims.get("roles", List.class);
		if (roles == null) {
			throw new InvalidTokenException("Missing roles claim");
		}
		return roles;
	}

	private Claims parseAndValidateToken(String header) {
		String token = extractJwt(header);
		return parseJwt(token);
	}

	private static SecretKey decodeBase64SecretKey(String base64SecretKey) {
		// Convert the Base64 encoded string back into a raw byte array.
		byte[] keyBytes = Base64.getDecoder().decode(base64SecretKey);

		// Create a secure HMAC signing key from the bytes and validate its length.
		return Keys.hmacShaKeyFor(keyBytes);
	}

	private String extractJwt(String authHeader) {
		if (authHeader == null || !authHeader.startsWith("Bearer ")) {
			throw new InvalidTokenException("Token is missing or does not start with 'Bearer '");
		}
		return authHeader.substring(7);
	}

	private Claims parseJwt(String token) {
		try {
			return Jwts.parser()

					// Sets the key that will be used to verify the signature.
					.verifyWith(key)

					// Builds the JWT parser with the specified configuration.
					.build()

					// This is where all verifications happen.
					.parseSignedClaims(token)
					.getPayload();

		} catch (ExpiredJwtException ex) {
			throw ex;

		} catch (MalformedJwtException | io.jsonwebtoken.security.SecurityException ex) {
			throw new InvalidTokenException("Malformed or invalid signature token");

		} catch (Exception ex) {
			throw new InvalidTokenException("Invalid token format or claims");
		}
	}

	private void hasAnyValidRole(List<RoleName> validRoles, List<String> rolesFoundInJwt) {
		boolean hasValidRole = validRoles.stream()
				.anyMatch(role -> rolesFoundInJwt.contains(role.name()));
		if (!hasValidRole) {
			throw new UnauthorizedRoleException(String.format("Access denied. User roles %s do not match any allowed roles: %s", rolesFoundInJwt, validRoles));
		}
	}
}