
package com.jobtrack.security;

import java.util.Date;

import javax.crypto.SecretKey;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;

@Service
public class JwtService {

	@Value("${app.jwt.secret}")
	private String jwtSecret;

	@Value("${app.jwt.access-expiration}")
	private long accessExpiration;

	private SecretKey getSigningKey() {
		byte[] keyBytes = Decoders.BASE64.decode(jwtSecret);
		return Keys.hmacShaKeyFor(keyBytes);
	}

	public String generateAccessToken(String email) {

		Date now = new Date();
		Date expiry = new Date(now.getTime() + accessExpiration);

		return Jwts.builder().subject(email).issuedAt(now).expiration(expiry).signWith(getSigningKey()).compact();
	}

	public String extractEmail(String token) {
		return Jwts.parser().verifyWith(getSigningKey()).build().parseSignedClaims(token).getPayload().getSubject();
	}

	public boolean isTokenValid(String token, String email) {
		try {
			String tokenEmail = extractEmail(token);
			return tokenEmail.equals(email);
		} catch (Exception e) {
			return false;
		}
	}
}
