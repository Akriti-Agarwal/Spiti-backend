package org.project.spiti_valley.auth.security;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.security.Key;
import java.util.Date;
import java.util.function.Function;

@Service
public class JwtService {
    @Value("${jwt.secret}")
    private String secretKey;

    @Value("${jwt.expiration}")
    private long jwtExpiration;
    private Key getSignInKey() {
        System.out.println(secretKey);
        return Keys.hmacShaKeyFor(
                secretKey.getBytes(StandardCharsets.UTF_8)
        );

    }
    public String generateToken(String email) {

        String token = Jwts.builder()
                .subject(email)
                .issuedAt(new Date())
                .expiration(new Date(System.currentTimeMillis() + jwtExpiration))
                .signWith(getSignInKey())
                .compact();

        System.out.println("Generated Token:");
        System.out.println(token);

        return token;
    }
    public String extractUsername(String token) {

        return extractClaim(token, Claims::getSubject);
    }
    public boolean isTokenExpired(String token) {
        return extractExpiration(token).before(new Date());
    }
    public Date extractExpiration(String token) {
        return extractClaim(token, Claims::getExpiration);
    }
    public <T> T extractClaim(String token,
                              Function<Claims,T> claimsResolver){

        Claims claims = extractAllClaims(token);

        return claimsResolver.apply(claims);

    }
    private Claims extractAllClaims(String token){

        return Jwts.parser()

                .verifyWith((SecretKey)getSignInKey())

                .build()

                .parseSignedClaims(token)

                .getPayload();

    }
    public boolean isTokenValid(String token,
                                UserDetails userDetails){

        String email = extractUsername(token);

        return email.equals(userDetails.getUsername())
                &&
                !isTokenExpired(token);

    }


}
